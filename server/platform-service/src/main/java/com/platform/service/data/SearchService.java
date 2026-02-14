package com.platform.service.data;

import com.platform.common.constants.StatusConstants;
import com.platform.common.context.TenantContext;
import com.platform.dbfirewall.cache.CacheNames;
import com.platform.model.dto.data.SearchResultItem;
import com.platform.model.dto.data.SearchResultPage;
import com.platform.model.entity.MetaEntityDefinition;
import com.platform.repository.data.AuxSearchIndexRepository;
import com.platform.repository.meta.MetaEntityDefinitionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
@Slf4j
public class SearchService {

    private final AuxSearchIndexRepository searchIndexRepository;
    private final MetaEntityDefinitionRepository entityDefRepository;

    private static final int MAX_SNIPPET_LENGTH = 200;
    private static final Pattern SANITIZE_PATTERN = Pattern.compile("[^a-zA-Z0-9\\s]");

    @Cacheable(value = CacheNames.SEARCH_RESULTS,
               key = "T(com.platform.common.context.TenantContext).getTenantIdOrDefault() + ':global:' + #query + ':' + #page + ':' + #size")
    public SearchResultPage searchGlobal(String query, int page, int size) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        String tsQuery = buildTsQuery(query);
        if (tsQuery.isEmpty()) {
            return SearchResultPage.builder().results(List.of()).total(0).page(page).size(size).build();
        }

        long total = searchIndexRepository.countGlobal(tenantId, tsQuery);
        List<Object[]> rows = searchIndexRepository.searchGlobal(tenantId, tsQuery, size, page * size);

        Map<Long, String> entityNameCache = new HashMap<>();
        List<SearchResultItem> results = new ArrayList<>();
        for (Object[] row : rows) {
            Long entityId = ((Number) row[0]).longValue();
            Long recordId = ((Number) row[1]).longValue();
            String rawText = (String) row[2];
            double rank = ((Number) row[3]).doubleValue();

            String entityName = entityNameCache.computeIfAbsent(entityId,
                    id -> resolveEntityName(tenantId, id));

            results.add(SearchResultItem.builder()
                    .entityId(entityId)
                    .entityName(entityName)
                    .recordId(recordId)
                    .snippet(truncate(rawText, MAX_SNIPPET_LENGTH))
                    .rank(rank)
                    .build());
        }

        return SearchResultPage.builder()
                .results(results)
                .total(total)
                .page(page)
                .size(size)
                .build();
    }

    @Cacheable(value = CacheNames.SEARCH_RESULTS,
               key = "T(com.platform.common.context.TenantContext).getTenantIdOrDefault() + ':entity:' + #entityId + ':' + #query + ':' + #page + ':' + #size")
    public SearchResultPage searchByEntity(Long entityId, String query, int page, int size) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        String tsQuery = buildTsQuery(query);
        if (tsQuery.isEmpty()) {
            return SearchResultPage.builder().results(List.of()).total(0).page(page).size(size).build();
        }

        long total = searchIndexRepository.countByEntity(tenantId, entityId, tsQuery);
        List<Object[]> rows = searchIndexRepository.searchByEntity(tenantId, entityId, tsQuery, size, page * size);

        String entityName = resolveEntityName(tenantId, entityId);
        List<SearchResultItem> results = new ArrayList<>();
        for (Object[] row : rows) {
            Long recordId = ((Number) row[0]).longValue();
            double rank = ((Number) row[1]).doubleValue();

            results.add(SearchResultItem.builder()
                    .entityId(entityId)
                    .entityName(entityName)
                    .recordId(recordId)
                    .rank(rank)
                    .build());
        }

        return SearchResultPage.builder()
                .results(results)
                .total(total)
                .page(page)
                .size(size)
                .build();
    }

    /**
     * Returns matching record IDs for entity-scoped search (used by RecordController).
     */
    public List<Long> searchRecordIds(Long entityId, String query, int limit) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        String tsQuery = buildTsQuery(query);
        if (tsQuery.isEmpty()) {
            return List.of();
        }

        List<Object[]> rows = searchIndexRepository.searchByEntity(tenantId, entityId, tsQuery, limit, 0);
        return rows.stream().map(row -> ((Number) row[0]).longValue()).toList();
    }

    /**
     * Converts user input into a PostgreSQL tsquery string.
     * "John Smith" → "John:* & Smith:*"
     */
    String buildTsQuery(String input) {
        if (input == null || input.isBlank()) {
            return "";
        }
        String sanitized = SANITIZE_PATTERN.matcher(input.trim()).replaceAll("");
        String[] words = sanitized.split("\\s+");
        List<String> terms = new ArrayList<>();
        for (String word : words) {
            if (!word.isEmpty()) {
                terms.add(word + ":*");
            }
        }
        if (terms.isEmpty()) {
            return "";
        }
        return String.join(" & ", terms);
    }

    private String resolveEntityName(Long tenantId, Long entityId) {
        return entityDefRepository.findByIdAndTenantIdAndStatusNot(entityId, tenantId, StatusConstants.DELETED)
                .map(MetaEntityDefinition::getLabel)
                .orElse("Entity " + entityId);
    }

    private String truncate(String text, int maxLength) {
        if (text == null) return "";
        return text.length() <= maxLength ? text : text.substring(0, maxLength) + "...";
    }
}

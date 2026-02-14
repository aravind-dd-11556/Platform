package com.platform.service.data;

import com.platform.common.constants.StatusConstants;
import com.platform.model.entity.AuxSearchIndex;
import com.platform.model.entity.DataEntity;
import com.platform.model.entity.MetaFieldDefinition;
import com.platform.repository.data.AuxSearchIndexRepository;
import com.platform.repository.data.DataEntityRepository;
import com.platform.repository.meta.MetaFieldDefinitionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanWrapper;
import org.springframework.beans.BeanWrapperImpl;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.StringJoiner;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class SearchIndexService {

    private final AuxSearchIndexRepository searchIndexRepository;
    private final DataEntityRepository dataEntityRepository;
    private final MetaFieldDefinitionRepository fieldDefRepository;

    private static final Set<String> TEXT_SEARCHABLE_TYPES = Set.of(
            "TEXT", "MULTI_LINE_TEXT", "RICH_TEXT", "EMAIL", "PHONE", "URL",
            "PICKLIST", "MULTI_SELECT_PICKLIST", "STATUS", "EXTERNAL_ID"
    );

    public void indexRecord(Long tenantId, Long entityId, Long recordId,
                             List<MetaFieldDefinition> fieldDefs, DataEntity dataEntity) {
        String rawText = buildRawText(fieldDefs, dataEntity);
        if (rawText == null || rawText.isBlank()) {
            removeIndex(tenantId, entityId, recordId);
            return;
        }

        AuxSearchIndex index = searchIndexRepository
                .findByTenantIdAndEntityIdAndRecordId(tenantId, entityId, recordId)
                .orElseGet(() -> AuxSearchIndex.builder()
                        .tenantId(tenantId)
                        .entityId(entityId)
                        .recordId(recordId)
                        .build());

        index.setRawText(rawText);
        AuxSearchIndex saved = searchIndexRepository.save(index);
        searchIndexRepository.updateSearchVector(saved.getId());

        log.debug("Indexed record: entityId={}, recordId={}", entityId, recordId);
    }

    public void removeIndex(Long tenantId, Long entityId, Long recordId) {
        searchIndexRepository.deleteByTenantIdAndEntityIdAndRecordId(tenantId, entityId, recordId);
        log.debug("Removed search index: entityId={}, recordId={}", entityId, recordId);
    }

    public int reindexEntity(Long tenantId, Long entityId) {
        List<MetaFieldDefinition> fieldDefs = fieldDefRepository
                .findAllByTenantIdAndBigint02AndStatusNot(tenantId, entityId, StatusConstants.DELETED);

        // Delete existing indexes for entity
        List<AuxSearchIndex> existing = searchIndexRepository.findAllByTenantIdAndEntityId(tenantId, entityId);
        searchIndexRepository.deleteAll(existing);

        // Re-index all active records
        List<DataEntity> records = dataEntityRepository.findByTenantIdAndEntityIdAndStatusNot(
                tenantId, entityId, StatusConstants.DELETED);

        int count = 0;
        for (DataEntity record : records) {
            indexRecord(tenantId, entityId, record.getId(), fieldDefs, record);
            count++;
        }

        log.info("Reindexed {} records for entityId={}", count, entityId);
        return count;
    }

    private String buildRawText(List<MetaFieldDefinition> fieldDefs, DataEntity dataEntity) {
        BeanWrapper wrapper = new BeanWrapperImpl(dataEntity);
        StringJoiner joiner = new StringJoiner(" ");

        for (MetaFieldDefinition fd : fieldDefs) {
            if (!isSearchableField(fd)) continue;
            if (fd.getColumnName() == null) continue;

            Object value = wrapper.getPropertyValue(fd.getColumnName());
            if (value != null) {
                String text = value.toString().trim();
                if (!text.isEmpty()) {
                    joiner.add(text);
                }
            }
        }

        String result = joiner.toString().trim();
        return result.isEmpty() ? null : result;
    }

    private boolean isSearchableField(MetaFieldDefinition fd) {
        if (fd.getIsSearchable() != null && fd.getIsSearchable()) {
            return true;
        }
        return TEXT_SEARCHABLE_TYPES.contains(fd.getFieldType());
    }
}

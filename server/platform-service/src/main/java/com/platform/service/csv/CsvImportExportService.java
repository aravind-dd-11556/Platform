package com.platform.service.csv;

import com.platform.common.context.TenantContext;
import com.platform.common.exception.EntityNotFoundException;
import com.platform.common.exception.PlatformException;
import com.platform.common.exception.ValidationException;
import com.platform.model.entity.ImportJob;
import com.platform.model.entity.MetaFieldDefinition;
import com.platform.repository.csv.ImportJobRepository;
import com.platform.security.SecurityUtils;
import com.platform.service.data.RecordService;
import com.platform.service.meta.MetaFieldDefinitionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;
import org.springframework.data.domain.Page;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class CsvImportExportService {

    private final RecordService recordService;
    private final MetaFieldDefinitionService fieldDefService;
    private final ImportJobRepository importJobRepository;

    private static final Set<String> COMPUTED_TYPES = Set.of("FORMULA", "ROLLUP_SUMMARY", "MIRROR", "AUTO_NUMBER");
    private static final Set<String> SYSTEM_FIELDS = Set.of("id", "createdAt", "updatedAt", "createdBy", "updatedBy", "status");

    /**
     * Export records as CSV bytes.
     */
    @Transactional(readOnly = true)
    public byte[] exportCsv(Long entityId) {
        List<MetaFieldDefinition> fieldDefs = fieldDefService.getCachedFieldDefinitions(entityId);
        List<MetaFieldDefinition> exportableFields = fieldDefs.stream()
                .filter(f -> !COMPUTED_TYPES.contains(f.getFieldType()))
                .toList();

        // Build headers: field names
        String[] headers = exportableFields.stream()
                .map(MetaFieldDefinition::getName)
                .toArray(String[]::new);

        // Fetch all records (paginated, up to 10000)
        Page<Map<String, Object>> page = recordService.findAll(entityId, 0, 10000, "id", "asc", null);

        try (StringWriter sw = new StringWriter();
             CSVPrinter printer = new CSVPrinter(sw, CSVFormat.DEFAULT.builder().setHeader(headers).build())) {

            for (Map<String, Object> record : page.getContent()) {
                List<Object> values = new ArrayList<>();
                for (MetaFieldDefinition fd : exportableFields) {
                    Object val = record.get(fd.getName());
                    values.add(val != null ? val.toString() : "");
                }
                printer.printRecord(values);
            }

            printer.flush();
            return sw.toString().getBytes(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new PlatformException("Failed to generate CSV export: " + e.getMessage());
        }
    }

    /**
     * Export an empty CSV template with headers only.
     */
    @Transactional(readOnly = true)
    public byte[] exportTemplate(Long entityId) {
        List<MetaFieldDefinition> fieldDefs = fieldDefService.getCachedFieldDefinitions(entityId);
        List<MetaFieldDefinition> writableFields = fieldDefs.stream()
                .filter(f -> !COMPUTED_TYPES.contains(f.getFieldType()))
                .toList();

        String[] headers = writableFields.stream()
                .map(MetaFieldDefinition::getName)
                .toArray(String[]::new);

        try (StringWriter sw = new StringWriter();
             CSVPrinter printer = new CSVPrinter(sw, CSVFormat.DEFAULT.builder().setHeader(headers).build())) {
            printer.flush();
            return sw.toString().getBytes(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new PlatformException("Failed to generate CSV template: " + e.getMessage());
        }
    }

    /**
     * Start a CSV import job. Returns the job ID for polling.
     */
    @Transactional
    public Long startImport(Long entityId, MultipartFile file) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        Long userId = SecurityUtils.getCurrentUserId();

        if (file.isEmpty()) {
            throw new ValidationException("CSV file is empty");
        }

        ImportJob job = ImportJob.builder()
                .tenantId(tenantId)
                .entityId(entityId)
                .fileName(file.getOriginalFilename())
                .status("PROCESSING")
                .createdBy(userId)
                .build();
        job = importJobRepository.save(job);

        // Process synchronously (for small files) — could be made @Async for large ones
        processImport(job.getId(), entityId, file, tenantId, userId);

        return job.getId();
    }

    private void processImport(Long jobId, Long entityId, MultipartFile file, Long tenantId, Long userId) {
        ImportJob job = importJobRepository.findById(jobId).orElseThrow();
        List<MetaFieldDefinition> fieldDefs = fieldDefService.getCachedFieldDefinitions(entityId);
        Set<String> validFieldNames = new HashSet<>();
        for (MetaFieldDefinition fd : fieldDefs) {
            if (!COMPUTED_TYPES.contains(fd.getFieldType())) {
                validFieldNames.add(fd.getName());
            }
        }

        List<Map<String, Object>> errors = new ArrayList<>();
        int totalRows = 0;
        int successRows = 0;
        int errorRows = 0;

        try (Reader reader = new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8);
             CSVParser parser = new CSVParser(reader, CSVFormat.DEFAULT.builder()
                     .setHeader()
                     .setSkipHeaderRecord(true)
                     .setTrim(true)
                     .build())) {

            // Validate headers
            Map<String, Integer> headerMap = parser.getHeaderMap();
            for (String header : headerMap.keySet()) {
                if (!validFieldNames.contains(header) && !SYSTEM_FIELDS.contains(header)) {
                    log.warn("CSV header '{}' does not match any field definition for entity {}", header, entityId);
                }
            }

            // Set system execution context for bulk import
            TenantContext.setTenantId(tenantId);
            TenantContext.setUserId(userId);

            for (CSVRecord csvRecord : parser) {
                totalRows++;
                try {
                    Map<String, Object> fields = new LinkedHashMap<>();
                    for (String header : headerMap.keySet()) {
                        if (validFieldNames.contains(header)) {
                            String value = csvRecord.get(header);
                            if (value != null && !value.isEmpty()) {
                                fields.put(header, value);
                            }
                        }
                    }

                    if (!fields.isEmpty()) {
                        recordService.create(entityId, fields);
                        successRows++;
                    } else {
                        errorRows++;
                        errors.add(Map.of("row", totalRows, "error", "No valid fields found"));
                    }
                } catch (Exception e) {
                    errorRows++;
                    errors.add(Map.of("row", totalRows, "error", e.getMessage() != null ? e.getMessage() : "Unknown error"));
                    log.warn("Import row {} failed: {}", totalRows, e.getMessage());
                }
            }

            job.setStatus("COMPLETED");
        } catch (IOException e) {
            job.setStatus("FAILED");
            errors.add(Map.of("row", 0, "error", "Failed to parse CSV: " + e.getMessage()));
            log.error("CSV import failed for job {}: {}", jobId, e.getMessage());
        }

        job.setTotalRows(totalRows);
        job.setProcessedRows(totalRows);
        job.setSuccessRows(successRows);
        job.setErrorRows(errorRows);
        if (!errors.isEmpty()) {
            job.setErrorDetails(errors);
        }
        job.setCompletedAt(Instant.now());
        importJobRepository.save(job);
        log.info("Import job {} completed: total={}, success={}, errors={}", jobId, totalRows, successRows, errorRows);
    }

    /**
     * Get the status of an import job.
     */
    @Transactional(readOnly = true)
    public Map<String, Object> getImportStatus(Long jobId) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        ImportJob job = importJobRepository.findByIdAndTenantId(jobId, tenantId)
                .orElseThrow(() -> new EntityNotFoundException("ImportJob", jobId));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", job.getId());
        result.put("entityId", job.getEntityId());
        result.put("fileName", job.getFileName());
        result.put("status", job.getStatus());
        result.put("totalRows", job.getTotalRows());
        result.put("processedRows", job.getProcessedRows());
        result.put("successRows", job.getSuccessRows());
        result.put("errorRows", job.getErrorRows());
        result.put("errorDetails", job.getErrorDetails());
        result.put("createdAt", job.getCreatedAt() != null ? job.getCreatedAt().toString() : null);
        result.put("completedAt", job.getCompletedAt() != null ? job.getCompletedAt().toString() : null);
        return result;
    }
}

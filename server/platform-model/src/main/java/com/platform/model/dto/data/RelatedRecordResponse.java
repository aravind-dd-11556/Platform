package com.platform.model.dto.data;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RelatedRecordResponse {

    private Long id;
    private Long sourceEntityId;
    private Long sourceRecordId;
    private Long targetEntityId;
    private Long targetRecordId;
    private String relationshipType;
    private String displayValue;
    private Map<String, Object> metadata;
    private String createdAt;
}

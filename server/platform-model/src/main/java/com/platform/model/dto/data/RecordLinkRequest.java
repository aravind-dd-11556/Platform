package com.platform.model.dto.data;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecordLinkRequest {

    @NotNull(message = "Target entity ID is required")
    private Long targetEntityId;

    @NotNull(message = "Target record ID is required")
    private Long targetRecordId;

    private String relationshipType;

    private Map<String, Object> metadata;
}

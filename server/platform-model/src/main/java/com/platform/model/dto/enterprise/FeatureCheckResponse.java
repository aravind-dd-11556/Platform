package com.platform.model.dto.enterprise;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FeatureCheckResponse {
    private String featureCode;
    private Boolean isEnabled;
    private Integer quota;
    private Long used;
    private Long remaining;
}

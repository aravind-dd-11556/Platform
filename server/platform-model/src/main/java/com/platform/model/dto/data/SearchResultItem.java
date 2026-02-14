package com.platform.model.dto.data;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SearchResultItem {
    private Long entityId;
    private String entityName;
    private Long recordId;
    private String snippet;
    private double rank;
}

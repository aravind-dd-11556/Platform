package com.platform.model.dto.oql;

import com.platform.model.dto.meta.FilterConfig;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OqlExplainResult {
    private Long entityId;
    private String entityName;
    private FilterConfig resolvedFilter;
    private String sortBy;
    private String sortDir;
    private List<String> selectedFields;
    private int page;
    private int size;
    private boolean aggregation;
    private List<String> groupByFields;
}

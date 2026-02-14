package com.platform.model.dto.oql;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OqlQueryResponse {
    private List<Map<String, Object>> data;
    private Long entityId;
    private String entityName;
    private int page;
    private int pageSize;
    private long total;
    private boolean hasMore;
    private boolean aggregation;
}

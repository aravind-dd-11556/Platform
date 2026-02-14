package com.platform.model.dto.data;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SearchResultPage {
    private List<SearchResultItem> results;
    private long total;
    private int page;
    private int size;
}

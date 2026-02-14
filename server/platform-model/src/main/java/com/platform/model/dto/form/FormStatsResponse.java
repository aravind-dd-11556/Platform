package com.platform.model.dto.form;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FormStatsResponse {
    private Long totalResponses;
    private Long todayResponses;
    private List<FieldStat> fieldStats;
}

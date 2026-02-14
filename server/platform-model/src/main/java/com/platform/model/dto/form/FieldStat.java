package com.platform.model.dto.form;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FieldStat {
    private String fieldName;
    private String label;
    private Long responseCount;
    private List<ValueCount> topValues;
}

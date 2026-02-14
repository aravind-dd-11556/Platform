package com.platform.model.dto.form;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ConditionalAction {
    private String type; // SHOW, HIDE, REQUIRE, UNREQUIRE
    private String targetField;
}

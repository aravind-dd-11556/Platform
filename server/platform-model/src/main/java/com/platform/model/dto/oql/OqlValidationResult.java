package com.platform.model.dto.oql;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OqlValidationResult {
    private boolean valid;
    private List<String> errors;
}

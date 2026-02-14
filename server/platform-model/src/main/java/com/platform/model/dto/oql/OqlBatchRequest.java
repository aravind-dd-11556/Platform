package com.platform.model.dto.oql;

import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class OqlBatchRequest {
    @NotEmpty
    private List<String> queries;
}

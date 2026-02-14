package com.platform.model.dto.analytics;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardRequest {
    @NotBlank
    private String name;
    private String description;
    private List<WidgetConfig> widgets;
    private Boolean isPublic;
    private String color;
}

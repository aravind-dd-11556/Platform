package com.platform.model.dto.analytics;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardResponse {
    private Long id;
    private String name;
    private String description;
    private List<WidgetConfig> widgets;
    private Boolean isPublic;
    private Boolean isDefault;
    private String color;
    private Long ownerUserId;
    private String createdAt;
    private String updatedAt;
    private String status;
}

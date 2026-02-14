package com.platform.model.mapper;

import com.platform.model.dto.analytics.DashboardRequest;
import com.platform.model.dto.analytics.DashboardResponse;
import com.platform.model.entity.MetaDashboard;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.ReportingPolicy;

import java.time.Instant;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface DashboardMapper {

    @Mapping(target = "widgets", ignore = true)
    DashboardResponse toResponse(MetaDashboard entity);

    @Mapping(target = "widgetsJson", ignore = true)
    MetaDashboard toEntity(DashboardRequest request);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "widgetsJson", ignore = true)
    void updateEntity(DashboardRequest request, @MappingTarget MetaDashboard entity);

    default String map(Instant instant) {
        return instant != null ? instant.toString() : null;
    }
}

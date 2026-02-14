package com.platform.model.mapper;

import com.platform.model.dto.analytics.ReportRequest;
import com.platform.model.dto.analytics.ReportResponse;
import com.platform.model.entity.MetaReport;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.ReportingPolicy;

import java.time.Instant;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface ReportMapper {

    @Mapping(target = "columns", ignore = true)
    @Mapping(target = "filter", ignore = true)
    @Mapping(target = "groupByFields", ignore = true)
    @Mapping(target = "sort", ignore = true)
    ReportResponse toResponse(MetaReport entity);

    @Mapping(target = "columnsJson", ignore = true)
    @Mapping(target = "filterJson", ignore = true)
    @Mapping(target = "groupByJson", ignore = true)
    @Mapping(target = "sortJson", ignore = true)
    MetaReport toEntity(ReportRequest request);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "columnsJson", ignore = true)
    @Mapping(target = "filterJson", ignore = true)
    @Mapping(target = "groupByJson", ignore = true)
    @Mapping(target = "sortJson", ignore = true)
    void updateEntity(ReportRequest request, @MappingTarget MetaReport entity);

    default String map(Instant instant) {
        return instant != null ? instant.toString() : null;
    }
}

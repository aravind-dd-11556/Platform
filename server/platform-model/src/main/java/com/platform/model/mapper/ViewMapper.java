package com.platform.model.mapper;

import com.platform.model.dto.meta.ViewCreateRequest;
import com.platform.model.dto.meta.ViewResponse;
import com.platform.model.dto.meta.ViewUpdateRequest;
import com.platform.model.entity.MetaView;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.ReportingPolicy;

import java.time.Instant;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface ViewMapper {

    @Mapping(target = "columns", ignore = true)
    @Mapping(target = "filter", ignore = true)
    @Mapping(target = "sort", ignore = true)
    @Mapping(target = "config", ignore = true)
    ViewResponse toResponse(MetaView entity);

    @Mapping(target = "columnsJson", ignore = true)
    @Mapping(target = "filterJson", ignore = true)
    @Mapping(target = "sortJson", ignore = true)
    @Mapping(target = "configJson", ignore = true)
    MetaView toEntity(ViewCreateRequest request);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "columnsJson", ignore = true)
    @Mapping(target = "filterJson", ignore = true)
    @Mapping(target = "sortJson", ignore = true)
    @Mapping(target = "configJson", ignore = true)
    void updateEntity(ViewUpdateRequest request, @MappingTarget MetaView entity);

    default String map(Instant instant) {
        return instant != null ? instant.toString() : null;
    }
}

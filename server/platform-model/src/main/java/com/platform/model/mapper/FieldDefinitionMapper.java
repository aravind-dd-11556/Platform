package com.platform.model.mapper;

import com.platform.model.dto.meta.FieldDefinitionCreateRequest;
import com.platform.model.dto.meta.FieldDefinitionResponse;
import com.platform.model.dto.meta.FieldDefinitionUpdateRequest;
import com.platform.model.entity.MetaFieldDefinition;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.ReportingPolicy;

import java.time.Instant;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface FieldDefinitionMapper {

    FieldDefinitionResponse toResponse(MetaFieldDefinition entity);

    MetaFieldDefinition toEntity(FieldDefinitionCreateRequest request);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void updateEntity(FieldDefinitionUpdateRequest request, @MappingTarget MetaFieldDefinition entity);

    default String map(Instant instant) {
        return instant != null ? instant.toString() : null;
    }
}

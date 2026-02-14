package com.platform.model.mapper;

import com.platform.model.dto.meta.EntityDefinitionCreateRequest;
import com.platform.model.dto.meta.EntityDefinitionResponse;
import com.platform.model.dto.meta.EntityDefinitionUpdateRequest;
import com.platform.model.entity.MetaEntityDefinition;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.ReportingPolicy;

import java.time.Instant;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface EntityDefinitionMapper {

    EntityDefinitionResponse toResponse(MetaEntityDefinition entity);

    MetaEntityDefinition toEntity(EntityDefinitionCreateRequest request);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void updateEntity(EntityDefinitionUpdateRequest request, @MappingTarget MetaEntityDefinition entity);

    default String map(Instant instant) {
        return instant != null ? instant.toString() : null;
    }
}

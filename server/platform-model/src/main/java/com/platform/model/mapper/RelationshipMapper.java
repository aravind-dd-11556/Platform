package com.platform.model.mapper;

import com.platform.model.dto.meta.RelationshipCreateRequest;
import com.platform.model.dto.meta.RelationshipResponse;
import com.platform.model.dto.meta.RelationshipUpdateRequest;
import com.platform.model.entity.MetaRelationship;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.ReportingPolicy;

import java.time.Instant;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface RelationshipMapper {

    RelationshipResponse toResponse(MetaRelationship entity);

    MetaRelationship toEntity(RelationshipCreateRequest request);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void updateEntity(RelationshipUpdateRequest request, @MappingTarget MetaRelationship entity);

    default String map(Instant instant) {
        return instant != null ? instant.toString() : null;
    }
}

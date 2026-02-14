package com.platform.model.mapper;

import com.platform.model.dto.meta.ValidationRuleCreateRequest;
import com.platform.model.dto.meta.ValidationRuleResponse;
import com.platform.model.dto.meta.ValidationRuleUpdateRequest;
import com.platform.model.entity.MetaValidationRule;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.ReportingPolicy;

import java.time.Instant;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface ValidationRuleMapper {

    ValidationRuleResponse toResponse(MetaValidationRule entity);

    MetaValidationRule toEntity(ValidationRuleCreateRequest request);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void updateEntity(ValidationRuleUpdateRequest request, @MappingTarget MetaValidationRule entity);

    default String map(Instant instant) {
        return instant != null ? instant.toString() : null;
    }
}

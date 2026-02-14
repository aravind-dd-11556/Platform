package com.platform.model.mapper;

import com.platform.model.dto.document.DocumentTemplateRequest;
import com.platform.model.dto.document.DocumentTemplateResponse;
import com.platform.model.entity.DocumentTemplate;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.ReportingPolicy;

import java.time.Instant;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface DocumentTemplateMapper {

    @Mapping(target = "placeholders", ignore = true)
    DocumentTemplateResponse toResponse(DocumentTemplate entity);

    @Mapping(target = "placeholders", ignore = true)
    DocumentTemplate toEntity(DocumentTemplateRequest request);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "placeholders", ignore = true)
    void updateEntity(DocumentTemplateRequest request, @MappingTarget DocumentTemplate entity);

    default String map(Instant instant) {
        return instant != null ? instant.toString() : null;
    }
}

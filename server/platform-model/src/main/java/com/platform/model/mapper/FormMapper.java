package com.platform.model.mapper;

import com.platform.model.dto.form.FormRequest;
import com.platform.model.dto.form.FormResponse;
import com.platform.model.entity.MetaForm;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.ReportingPolicy;

import java.time.Instant;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface FormMapper {

    @Mapping(target = "fields", ignore = true)
    @Mapping(target = "pages", ignore = true)
    @Mapping(target = "conditionalRules", ignore = true)
    @Mapping(target = "settings", ignore = true)
    FormResponse toResponse(MetaForm entity);

    default String map(Instant instant) {
        return instant != null ? instant.toString() : null;
    }

    @Mapping(target = "fieldsJson", ignore = true)
    @Mapping(target = "pagesJson", ignore = true)
    @Mapping(target = "conditionalLogicJson", ignore = true)
    @Mapping(target = "settingsJson", ignore = true)
    MetaForm toEntity(FormRequest request);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "fieldsJson", ignore = true)
    @Mapping(target = "pagesJson", ignore = true)
    @Mapping(target = "conditionalLogicJson", ignore = true)
    @Mapping(target = "settingsJson", ignore = true)
    void updateEntity(FormRequest request, @MappingTarget MetaForm entity);
}

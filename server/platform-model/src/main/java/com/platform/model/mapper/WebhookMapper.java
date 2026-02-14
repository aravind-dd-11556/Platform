package com.platform.model.mapper;

import com.platform.model.dto.webhook.WebhookDeliveryResponse;
import com.platform.model.dto.webhook.WebhookEndpointRequest;
import com.platform.model.dto.webhook.WebhookEndpointResponse;
import com.platform.model.entity.webhook.WebhookDelivery;
import com.platform.model.entity.webhook.WebhookEndpoint;
import org.mapstruct.*;

import java.util.Arrays;
import java.util.List;

@Mapper(
    componentModel = "spring",
    unmappedTargetPolicy = ReportingPolicy.IGNORE,
    nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE
)
public interface WebhookMapper {

    /**
     * Convert request to entity (for create)
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "tenantId", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "events", source = "events")
    WebhookEndpoint toEntity(WebhookEndpointRequest request);

    /**
     * Update existing entity from request
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "tenantId", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "events", source = "events")
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void updateEntity(WebhookEndpointRequest request, @MappingTarget WebhookEndpoint entity);

    /**
     * Convert entity to response
     */
    @Mapping(target = "secretPreview", expression = "java(maskSecret(entity.getSecret()))")
    @Mapping(target = "events", source = "events")
    @Mapping(target = "entityName", ignore = true) // Set separately in service
    @Mapping(target = "totalDeliveries", ignore = true) // Set separately in service
    @Mapping(target = "successfulDeliveries", ignore = true)
    @Mapping(target = "failedDeliveries", ignore = true)
    @Mapping(target = "lastDeliveryAt", ignore = true)
    WebhookEndpointResponse toResponse(WebhookEndpoint entity);

    /**
     * Convert delivery entity to response
     */
    @Mapping(target = "webhookName", ignore = true) // Set separately in service
    @Mapping(target = "deliveryStatus", expression = "java(entity.getDeliveryStatus().name())")
    WebhookDeliveryResponse toDeliveryResponse(WebhookDelivery entity);

    /**
     * Convert List<String> to String[] for events
     */
    default String[] listToArray(List<String> list) {
        return list != null ? list.toArray(new String[0]) : null;
    }

    /**
     * Convert String[] to List<String> for events
     */
    default List<String> arrayToList(String[] array) {
        return array != null ? Arrays.asList(array) : null;
    }

    /**
     * Mask secret for security (show only first 8 characters)
     */
    default String maskSecret(String secret) {
        if (secret == null || secret.length() <= 8) {
            return secret != null ? "********" : null;
        }
        return secret.substring(0, 8) + "..." + secret.substring(secret.length() - 4);
    }
}

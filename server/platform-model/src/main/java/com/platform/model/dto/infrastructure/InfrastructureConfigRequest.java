package com.platform.model.dto.infrastructure;

import com.platform.model.entity.infrastructure.InfrastructureLayer;
import com.platform.model.entity.infrastructure.ProviderType;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * Request DTO for creating/updating infrastructure configuration
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class InfrastructureConfigRequest {

    @NotNull(message = "Infrastructure layer is required")
    private InfrastructureLayer infrastructureLayer;

    @NotNull(message = "Provider type is required")
    private ProviderType providerType;

    /**
     * Provider-specific configuration
     *
     * AWS S3 Example:
     * {
     *   "region": "us-east-1",
     *   "bucket": "my-tenant-files",
     *   "accessKeyId": "AKIAIOSFODNN7EXAMPLE",
     *   "secretAccessKey": "wJalrXUtnFEMI/K7MDENG/bPxRfiCYEXAMPLEKEY"
     * }
     *
     * GCP Cloud Storage Example:
     * {
     *   "region": "us-central1",
     *   "bucket": "my-tenant-files",
     *   "serviceAccountJson": "{...json key...}"
     * }
     *
     * Azure Blob Example:
     * {
     *   "region": "eastus",
     *   "storageAccount": "myaccount",
     *   "container": "my-tenant-files",
     *   "accessKey": "account-access-key"
     * }
     *
     * On-Premise Example:
     * {
     *   "basePath": "./data/files"
     * }
     */
    @NotNull(message = "Provider configuration is required")
    private Map<String, Object> providerConfig;

    /**
     * Whether this configuration is active
     */
    private Boolean isActive = true;

    /**
     * Whether this is the default provider for the tenant and layer
     * If true, any previous default will be unset
     */
    private Boolean isDefault = false;
}

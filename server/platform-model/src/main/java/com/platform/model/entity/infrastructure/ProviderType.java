package com.platform.model.entity.infrastructure;

/**
 * Cloud provider types supported by the platform
 */
public enum ProviderType {
    /**
     * Amazon Web Services (S3, DynamoDB, SQS/SNS, ElastiCache)
     */
    AWS,

    /**
     * Google Cloud Platform (Cloud Storage, Firestore, Pub/Sub, Memorystore)
     */
    GCP,

    /**
     * Microsoft Azure (Blob Storage, CosmosDB, Event Hubs, Azure Cache)
     */
    AZURE,

    /**
     * On-premise infrastructure (Local filesystem, PostgreSQL, Kafka, Redis)
     */
    ON_PREMISE
}

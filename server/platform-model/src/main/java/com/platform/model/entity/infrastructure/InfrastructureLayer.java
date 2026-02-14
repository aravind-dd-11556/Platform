package com.platform.model.entity.infrastructure;

/**
 * Infrastructure layers that can be abstracted across cloud providers
 */
public enum InfrastructureLayer {
    /**
     * File storage layer (S3, Cloud Storage, Blob Storage, Local Filesystem)
     */
    STORAGE,

    /**
     * Database layer (DynamoDB, Firestore, CosmosDB, PostgreSQL)
     */
    DATABASE,

    /**
     * Messaging/Event layer (SQS/SNS, Pub/Sub, Event Hubs, Kafka)
     */
    MESSAGING,

    /**
     * Caching layer (ElastiCache, Memorystore, Azure Cache, Redis)
     */
    CACHING,

    /**
     * Email delivery layer (SMTP, Amazon SES, Azure Communication Services)
     */
    EMAIL,

    /**
     * SMS delivery layer (Twilio, Amazon SNS, Azure Communication Services)
     */
    SMS
}

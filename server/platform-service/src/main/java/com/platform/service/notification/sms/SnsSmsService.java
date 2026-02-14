package com.platform.service.notification.sms;

import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sns.model.PublishRequest;
import software.amazon.awssdk.services.sns.model.PublishResponse;

import java.util.Map;

@Slf4j
public class SnsSmsService implements SmsService {

    private final SnsClient snsClient;

    public SnsSmsService(Map<String, Object> config) {
        String region = (String) config.getOrDefault("region", "us-east-1");
        String accessKeyId = (String) config.get("accessKeyId");
        String secretAccessKey = (String) config.get("secretAccessKey");

        this.snsClient = SnsClient.builder()
                .region(Region.of(region))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(accessKeyId, secretAccessKey)))
                .build();
    }

    @Override
    public void sendSms(String toNumber, String message) {
        PublishRequest request = PublishRequest.builder()
                .phoneNumber(toNumber)
                .message(message)
                .build();

        PublishResponse response = snsClient.publish(request);
        log.info("SNS SMS sent to {} messageId={}", toNumber, response.messageId());
    }

    @Override
    public String getProviderType() {
        return "AWS_SNS";
    }
}

package com.platform.service.notification.sms;

import com.azure.communication.sms.SmsClient;
import com.azure.communication.sms.SmsClientBuilder;
import com.azure.communication.sms.models.SmsSendResult;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;

@Slf4j
public class AzureSmsService implements SmsService {

    private final SmsClient smsClient;
    private final String fromNumber;

    public AzureSmsService(Map<String, Object> config) {
        String connectionString = (String) config.get("connectionString");
        this.smsClient = new SmsClientBuilder()
                .connectionString(connectionString)
                .buildClient();
        this.fromNumber = (String) config.get("fromNumber");
    }

    @Override
    public void sendSms(String toNumber, String message) {
        SmsSendResult result = smsClient.send(fromNumber, toNumber, message);
        if (result.isSuccessful()) {
            log.info("Azure SMS sent to {} messageId={}", toNumber, result.getMessageId());
        } else {
            throw new RuntimeException("Azure SMS failed: " + result.getErrorMessage());
        }
    }

    @Override
    public String getProviderType() {
        return "AZURE_CS";
    }
}

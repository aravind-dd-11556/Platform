package com.platform.service.notification.sms;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class LogSmsService implements SmsService {

    @Override
    public void sendSms(String toNumber, String message) {
        log.info("=== LOG SMS ===");
        log.info("To: {}", toNumber);
        log.info("Message: {}", message);
        log.info("===============");
    }

    @Override
    public String getProviderType() {
        return "LOG";
    }
}

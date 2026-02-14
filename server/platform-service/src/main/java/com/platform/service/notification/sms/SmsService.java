package com.platform.service.notification.sms;

public interface SmsService {

    void sendSms(String toNumber, String message);

    String getProviderType();
}

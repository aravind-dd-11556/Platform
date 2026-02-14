package com.platform.service.notification.sms;

import lombok.extern.slf4j.Slf4j;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;

@Slf4j
public class TwilioSmsService implements SmsService {

    private final String accountSid;
    private final String authToken;
    private final String fromNumber;
    private final HttpClient httpClient;

    public TwilioSmsService(Map<String, Object> config) {
        this.accountSid = (String) config.get("accountSid");
        this.authToken = (String) config.get("authToken");
        this.fromNumber = (String) config.get("fromNumber");
        this.httpClient = HttpClient.newHttpClient();
    }

    @Override
    public void sendSms(String toNumber, String message) {
        try {
            String url = "https://api.twilio.com/2010-04-01/Accounts/" + accountSid + "/Messages.json";
            String body = "From=" + URLEncoder.encode(fromNumber, StandardCharsets.UTF_8)
                    + "&To=" + URLEncoder.encode(toNumber, StandardCharsets.UTF_8)
                    + "&Body=" + URLEncoder.encode(message, StandardCharsets.UTF_8);

            String auth = Base64.getEncoder().encodeToString((accountSid + ":" + authToken).getBytes(StandardCharsets.UTF_8));

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Authorization", "Basic " + auth)
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                log.info("Twilio SMS sent to {}", toNumber);
            } else {
                throw new RuntimeException("Twilio API returned " + response.statusCode() + ": " + response.body());
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to send Twilio SMS to " + toNumber, e);
        }
    }

    @Override
    public String getProviderType() {
        return "TWILIO";
    }
}

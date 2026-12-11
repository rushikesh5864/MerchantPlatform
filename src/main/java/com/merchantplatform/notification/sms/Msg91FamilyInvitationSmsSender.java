package com.merchantplatform.notification.sms;

import java.net.URI;
import java.util.List;
import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Service
@ConditionalOnProperty(prefix = "app.sms", name = "provider", havingValue = "MSG91")
public class Msg91FamilyInvitationSmsSender implements FamilyInvitationSmsSender {

    private final RestClient restClient;
    private final Msg91Properties properties;

    public Msg91FamilyInvitationSmsSender(RestClient.Builder restClientBuilder, Msg91Properties properties) {
        this.restClient = restClientBuilder.build();
        this.properties = properties;
    }

    @Override
    public void send(String mobileNumber, String inviterName) {
        validateConfiguration();

        Map<String, Object> payload = Map.of(
                "template_id", properties.templateId(),
                "recipients", List.of(Map.of(
                        "mobiles", mobileNumber.substring(1),
                        "VAR1", inviterName,
                        "VAR2", properties.applicationName(),
                        "VAR3", properties.customerLoginUrl())));
        Msg91Response response;
        try {
            response = restClient.post()
                    .uri(properties.apiUrl())
                    .header("authkey", properties.authKey())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .body(Msg91Response.class);
        } catch (RestClientException exception) {
            throw new SmsDeliveryException("MSG91 did not accept the family invitation SMS", exception);
        }

        if (response == null || !"success".equalsIgnoreCase(response.type())) {
            throw new SmsDeliveryException("MSG91 did not accept the family invitation SMS");
        }
    }

    private void validateConfiguration() {
        if (isBlank(properties.authKey()) || isBlank(properties.templateId())
                || isBlank(properties.applicationName()) || isBlank(properties.customerLoginUrl())
                || isBlank(properties.apiUrl())) {
            throw new SmsDeliveryException("Family invitation SMS delivery is not configured");
        }
        try {
            URI loginUri = URI.create(properties.customerLoginUrl());
            URI apiUri = URI.create(properties.apiUrl());
            if (!isHttpUri(loginUri) || !isHttpsUri(apiUri)) {
                throw new IllegalArgumentException();
            }
        } catch (IllegalArgumentException exception) {
            throw new SmsDeliveryException("Family invitation SMS URL configuration is invalid");
        }
    }

    private static boolean isHttpUri(URI uri) {
        return uri.isAbsolute() && ("https".equalsIgnoreCase(uri.getScheme())
                || "http".equalsIgnoreCase(uri.getScheme())) && uri.getHost() != null;
    }

    private static boolean isHttpsUri(URI uri) {
        return uri.isAbsolute() && "https".equalsIgnoreCase(uri.getScheme()) && uri.getHost() != null;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private record Msg91Response(String type, String message) {}
}

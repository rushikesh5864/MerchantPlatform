package com.merchantplatform.notification.sms;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class Msg91FamilyInvitationSmsSenderTest {

    @Test
    void sendsTemplateVariablesAndE164MobileToMsg91() {
        RestClient.Builder restClientBuilder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restClientBuilder).build();
        Msg91FamilyInvitationSmsSender sender = new Msg91FamilyInvitationSmsSender(
                restClientBuilder,
                new Msg91Properties(
                        "test-auth-key",
                        "template-123",
                        "Merchant Wallet",
                        "https://customer.example.com/login",
                        "https://control.msg91.com/api/v5/flow/"));

        server.expect(requestTo("https://control.msg91.com/api/v5/flow/"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("authkey", "test-auth-key"))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(content().json("""
                        {
                          "template_id": "template-123",
                          "recipients": [{
                            "mobiles": "919876543210",
                            "VAR1": "Rushi Singh",
                            "VAR2": "Merchant Wallet",
                            "VAR3": "https://customer.example.com/login"
                          }]
                        }
                        """))
                .andRespond(withSuccess("{\"type\":\"success\",\"message\":\"SMS queued\"}",
                        MediaType.APPLICATION_JSON));

        sender.send("+919876543210", "Rushi Singh");

        server.verify();
    }

    @Test
    void failsClearlyWhenSmsDeliveryIsNotConfigured() {
        Msg91FamilyInvitationSmsSender sender = new Msg91FamilyInvitationSmsSender(
                RestClient.builder(),
                new Msg91Properties("", "", "Merchant Wallet", "https://customer.example.com/login",
                        "https://control.msg91.com/api/v5/flow/"));

        assertThrows(SmsDeliveryException.class, () -> sender.send("+919876543210", "Rushi Singh"));
    }

    @Test
    void rejectsNonSuccessfulGatewayResponse() {
        RestClient.Builder restClientBuilder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restClientBuilder).build();
        Msg91FamilyInvitationSmsSender sender = new Msg91FamilyInvitationSmsSender(
                restClientBuilder,
                new Msg91Properties(
                        "test-auth-key",
                        "template-123",
                        "Merchant Wallet",
                        "https://customer.example.com/login",
                        "https://control.msg91.com/api/v5/flow/"));
        server.expect(requestTo("https://control.msg91.com/api/v5/flow/"))
                .andRespond(withSuccess("{\"type\":\"error\",\"message\":\"invalid template\"}",
                        MediaType.APPLICATION_JSON));

        assertThrows(SmsDeliveryException.class, () -> sender.send("+919876543210", "Rushi Singh"));

        server.verify();
    }
}

package com.merchantplatform.notification.sms;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

import org.junit.jupiter.api.Test;

class MockFamilyInvitationSmsSenderTest {

    @Test
    void acceptsInvitationWithoutProviderCredentialsOrNetworkDelivery() {
        FamilyInvitationSmsSender sender = new MockFamilyInvitationSmsSender();

        assertDoesNotThrow(() -> sender.send("+919876543210", "Rushi Singh"));
    }
}

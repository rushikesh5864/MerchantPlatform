package com.merchantplatform.notification.sms;

public interface FamilyInvitationSmsSender {

    void send(String mobileNumber, String inviterName);
}

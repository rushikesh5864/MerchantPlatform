package com.merchantplatform.notification.sms;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import com.merchantplatform.common.util.LogMasking;

@Service
@ConditionalOnProperty(prefix = "app.sms", name = "provider", havingValue = "MOCK", matchIfMissing = true)
public class MockFamilyInvitationSmsSender implements FamilyInvitationSmsSender {

    private static final Logger log = LoggerFactory.getLogger(MockFamilyInvitationSmsSender.class);

    @Override
    public void send(String mobileNumber, String inviterName) {
        log.info("Mock family invitation SMS accepted for {} from {}; no SMS was sent",
                LogMasking.maskMobile(mobileNumber), inviterName);
    }
}

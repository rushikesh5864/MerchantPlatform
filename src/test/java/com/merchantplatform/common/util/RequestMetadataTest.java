package com.merchantplatform.common.util;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RequestMetadataTest {

    @Test
    void keepsPlainIpAddresses() {
        assertThat(RequestMetadata.sanitizeIp("203.0.113.7")).isEqualTo("203.0.113.7");
        assertThat(RequestMetadata.sanitizeIp("0:0:0:0:0:0:0:1")).isEqualTo("0:0:0:0:0:0:0:1");
    }

    @Test
    void dropsIpv6ZoneAndRejectsAnythingElse() {
        assertThat(RequestMetadata.sanitizeIp("fe80::1%eth0")).isEqualTo("fe80::1");
        assertThat(RequestMetadata.sanitizeIp("unix-socket")).isNull();
        assertThat(RequestMetadata.sanitizeIp(null)).isNull();
    }

    @Test
    void outsideARequestBothValuesAreNull() {
        RequestMetadata metadata = RequestMetadata.current();

        assertThat(metadata.ipAddress()).isNull();
        assertThat(metadata.userAgent()).isNull();
    }
}

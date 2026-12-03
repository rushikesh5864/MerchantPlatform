package com.merchantplatform.merchant.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.RepeatedTest;

class MerchantCodeGeneratorTest {

    private final MerchantCodeGenerator generator = new MerchantCodeGenerator();

    @RepeatedTest(50)
    void codeFitsTheColumnAndAvoidsLookAlikes() {
        assertThat(generator.next()).hasSize(10).matches("MR[ABCDEFGHJKMNPQRSTUVWXYZ2-9]{8}");
    }
}

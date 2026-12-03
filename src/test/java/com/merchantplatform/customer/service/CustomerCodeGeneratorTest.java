package com.merchantplatform.customer.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

class CustomerCodeGeneratorTest {

    private final CustomerCodeGenerator generator = new CustomerCodeGenerator();

    @Test
    void codesFitTheColumnAndAvoidLookAlikes() {
        Set<String> codes = new HashSet<>();
        for (int i = 0; i < 1_000; i++) {
            String code = generator.next();
            assertThat(code).hasSize(10).matches("CU[ABCDEFGHJKMNPQRSTUVWXYZ2-9]{8}");
            codes.add(code);
        }
        assertThat(codes).hasSizeGreaterThan(990);
    }
}

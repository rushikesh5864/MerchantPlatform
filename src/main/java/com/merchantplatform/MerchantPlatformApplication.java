package com.merchantplatform;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class MerchantPlatformApplication {

    public static void main(String[] args) {
        SpringApplication.run(MerchantPlatformApplication.class, args);
    }
}

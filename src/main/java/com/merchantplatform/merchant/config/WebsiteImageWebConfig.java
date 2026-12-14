package com.merchantplatform.merchant.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.*;

@Configuration
public class WebsiteImageWebConfig implements WebMvcConfigurer {

    @Value("${app.upload.website-directory}")
    private String uploadDirectory;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {

        registry.addResourceHandler(
                        "/uploads/merchant-websites/**")
                .addResourceLocations(
                        "file:" + uploadDirectory + "/");
    }
}

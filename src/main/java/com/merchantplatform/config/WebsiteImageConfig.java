package com.merchantplatform.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;

@Configuration
public class WebsiteImageConfig implements WebMvcConfigurer {

    @Value("${app.upload.website-directory}")
    private String websiteDirectory;

    @Value("${app.upload.website-public-url}")
    private String websitePublicUrl;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {

        String resourceLocation = Path.of(websiteDirectory)
                .toAbsolutePath()
                .normalize()
                .toUri()
                .toString();

        if (!resourceLocation.endsWith("/")) {
            resourceLocation += "/";
        }

        registry.addResourceHandler(websitePublicUrl + "/**")
                .addResourceLocations(resourceLocation);
    }
}

package com.insurance.application.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Where claim documents are stored (prefix app.upload). Keep this folder outside the web root. */
@ConfigurationProperties(prefix = "app.upload")
public record UploadProperties(String dir, long maxBytes) {

    public UploadProperties {
        if (dir == null || dir.isBlank()) {
            dir = "./uploads";
        }
        if (maxBytes <= 0) {
            maxBytes = 5L * 1024 * 1024;
        }
    }
}

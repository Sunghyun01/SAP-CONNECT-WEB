package com.sapconsole.app.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "sap.odata")
public record SapODataProperties(
        String baseUrl,
        String servicePath,
        String client,
        String username,
        String password,
        String actionNamespace
) {
    public SapODataProperties {
        if (actionNamespace == null || actionNamespace.isBlank()) {
            actionNamespace = "SAP__self";
        }
    }
}

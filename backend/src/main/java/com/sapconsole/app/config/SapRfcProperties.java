package com.sapconsole.app.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "sap.rfc")
public record SapRfcProperties(
        String destinationName,
        String ashost,
        String sysnr,
        String client,
        String user,
        String passwd,
        String lang,
        String poolCapacity,
        String peakLimit
) {
}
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
    public SapRfcProperties {
        if (destinationName == null || destinationName.isBlank()) {
            destinationName = "A4H_LOCAL";
        }
        if (lang == null || lang.isBlank()) {
            lang = "EN";
        }
        if (poolCapacity == null || poolCapacity.isBlank()) {
            poolCapacity = "3";
        }
        if (peakLimit == null || peakLimit.isBlank()) {
            peakLimit = "10";
        }
    }
}

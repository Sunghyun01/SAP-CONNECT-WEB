package com.sapconsole.app.dto;

import java.util.Map;

public record RfcCallRequest(
        String functionName,
        Map<String, Object> importParams
) {
}

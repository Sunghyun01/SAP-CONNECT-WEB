package com.sapconsole.app.dto;

import java.util.List;
import java.util.Map;

public record RfcCallRequest(
        String functionName,
        Map<String, Object> importParams,
        List<String> outputTableNames
) {
}
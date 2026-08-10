package com.sapconsole.app.dto;

import java.util.Map;

public record ODataActionRequest(
        String entitySet,
        String keyName,
        String keyValue,
        String actionName
) {
}

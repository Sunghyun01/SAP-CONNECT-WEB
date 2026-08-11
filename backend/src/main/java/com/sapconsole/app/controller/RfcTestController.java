package com.sapconsole.app.controller;

import com.sapconsole.app.dto.ApiResponse;
import com.sapconsole.app.dto.RfcCallRequest;
import com.sapconsole.app.service.RfcTestService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/rfc")
public class RfcTestController {

    private final RfcTestService rfcTestService;

    public RfcTestController(RfcTestService rfcTestService) {
        this.rfcTestService = rfcTestService;
    }

    @PostMapping("/call")
    public ApiResponse<Map<String, Object>> call(@RequestBody RfcCallRequest request) {
        return ApiResponse.ok(rfcTestService.call(request));
    }

    @GetMapping("/metadata/{functionName}")
    public ApiResponse<Map<String, Object>> getMetadata(@PathVariable String functionName) {
        return ApiResponse.ok(rfcTestService.getMetadata(functionName));
    }
}

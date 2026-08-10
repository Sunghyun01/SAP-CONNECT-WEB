package com.sapconsole.app.controller;

import com.sapconsole.app.dto.ApiResponse;
import com.sapconsole.app.dto.ODataActionRequest;
import com.sapconsole.app.dto.RawResult;
import com.sapconsole.app.service.ODataTestService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/odata")
public class ODataTestController {

    private final ODataTestService odataTestService;

    public ODataTestController(ODataTestService odataTestService) {
        this.odataTestService = odataTestService;
    }

    @GetMapping("/service-root")
    public ApiResponse<RawResult> serviceRoot() {
        return ApiResponse.ok(odataTestService.serviceRoot());
    }

    @GetMapping("/metadata")
    public ApiResponse<RawResult> metadata() {
        return ApiResponse.ok(odataTestService.metadata());
    }

    @GetMapping("/entity")
    public ApiResponse<RawResult> getEntitySet(
            @RequestParam String entitySet,
            @RequestParam(required = false) String query
    ) {
        return ApiResponse.ok(odataTestService.getEntitySet(entitySet, query));
    }

    @GetMapping("/entity/{entitySet}/{keyName}/{keyValue}")
    public ApiResponse<RawResult> getEntityByKey(
            @PathVariable String entitySet,
            @PathVariable String keyName,
            @PathVariable String keyValue
    ) {
        return ApiResponse.ok(odataTestService.getEntityByKey(entitySet, keyName, keyValue));
    }

    @PostMapping("/action")
    public ApiResponse<String> executeAction(@RequestBody ODataActionRequest request) {
        return ApiResponse.ok(odataTestService.executeBoundAction(request));
    }
}

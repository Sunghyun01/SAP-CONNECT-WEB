package com.sapconsole.app.service;

import com.sapconsole.app.client.SapRfcClient;
import com.sapconsole.app.dto.RfcCallRequest;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class RfcTestService {

    private final SapRfcClient sapRfcClient;

    public RfcTestService(SapRfcClient sapRfcClient) {
        this.sapRfcClient = sapRfcClient;
    }

    public Map<String, Object> call(RfcCallRequest request) {
        return sapRfcClient.callFunction(
                request.functionName(),
                request.importParams(),
                request.outputTableNames()
        );
    }

    public Map<String, Object> getMetadata(String functionName) {
        return sapRfcClient.getFunctionMetadata(functionName);
    }
}

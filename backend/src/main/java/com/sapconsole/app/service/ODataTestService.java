package com.sapconsole.app.service;

import com.sapconsole.app.client.SapODataClient;
import com.sapconsole.app.dto.ODataActionRequest;
import com.sapconsole.app.dto.RawResult;
import org.springframework.stereotype.Service;

@Service
public class ODataTestService {

    private final SapODataClient sapODataClient;

    public ODataTestService(SapODataClient sapODataClient) {
        this.sapODataClient = sapODataClient;
    }

    public RawResult serviceRoot() {
        return sapODataClient.serviceRoot();
    }

    public RawResult metadata() {
        return sapODataClient.metadata();
    }

    public RawResult getEntitySet(String entitySet, String query) {
        return sapODataClient.getEntitySet(entitySet, query);
    }

    public RawResult getEntityByKey(String entitySet, String keyName, String keyValue) {
        return sapODataClient.getEntityByKey(entitySet, keyName, keyValue);
    }

    public String executeBoundAction(ODataActionRequest request) {
        return sapODataClient.executeBoundAction(
                request.entitySet(),
                request.keyName(),
                request.keyValue(),
                request.actionName()
        );
    }
}

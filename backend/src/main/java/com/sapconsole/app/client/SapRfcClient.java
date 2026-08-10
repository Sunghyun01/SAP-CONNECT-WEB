package com.sapconsole.app.client;

import com.sap.conn.jco.JCoDestination;
import com.sap.conn.jco.JCoDestinationManager;
import com.sap.conn.jco.JCoException;
import com.sap.conn.jco.JCoField;
import com.sap.conn.jco.JCoFunction;
import com.sap.conn.jco.JCoParameterList;
import com.sap.conn.jco.JCoRecord;
import com.sap.conn.jco.JCoTable;
import com.sap.conn.jco.ext.DestinationDataEventListener;
import com.sap.conn.jco.ext.DestinationDataProvider;
import com.sap.conn.jco.ext.Environment;
import com.sapconsole.app.config.SapRfcProperties;
import com.sapconsole.app.dto.RfcCallRequest;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicBoolean;

@Component
public class SapRfcClient {

    private final SapRfcProperties properties;
    private final AtomicBoolean registered = new AtomicBoolean(false);

    public SapRfcClient(SapRfcProperties properties) {
        this.properties = properties;
    }

    public Map<String, Object> call(RfcCallRequest request) {
        try {
            registerDestinationIfNeeded();

            JCoDestination destination = JCoDestinationManager.getDestination(properties.destinationName());
            JCoFunction function = destination.getRepository().getFunction(request.functionName());

            if (function == null) {
                throw new RuntimeException("RFC function not found: " + request.functionName());
            }

            setImportParameters(function, request.importParams());

            function.execute(destination);

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("functionName", request.functionName());
            result.put("exports", parameterListToMap(function.getExportParameterList()));
            result.put("changing", parameterListToMap(function.getChangingParameterList()));
            result.put("tables", tableParameterListToMap(function.getTableParameterList()));

            return result;
        } catch (JCoException e) {
            throw new RuntimeException("SAP JCo RFC failed: " + e.getMessage(), e);
        }
    }

    private void registerDestinationIfNeeded() {
        if (registered.compareAndSet(false, true)) {
            Environment.registerDestinationDataProvider(new SingleDestinationDataProvider(properties));
        }
    }

    private void setImportParameters(JCoFunction function, Map<String, Object> importParams) {
        if (importParams == null || importParams.isEmpty()) {
            return;
        }

        JCoParameterList imports = function.getImportParameterList();

        if (imports == null) {
            return;
        }

        importParams.forEach((name, value) -> imports.setValue(name, value));
    }

    private Map<String, Object> parameterListToMap(JCoParameterList parameterList) {
        Map<String, Object> map = new LinkedHashMap<>();

        if (parameterList == null) {
            return map;
        }

        for (JCoField field : parameterList) {
            map.put(field.getName(), normalizeValue(field.getValue()));
        }

        return map;
    }

    private Map<String, Object> tableParameterListToMap(JCoParameterList tableParameterList) {
        Map<String, Object> map = new LinkedHashMap<>();

        if (tableParameterList == null) {
            return map;
        }

        for (JCoField field : tableParameterList) {
            Object value = field.getValue();

            if (value instanceof JCoTable table) {
                map.put(field.getName(), tableToList(table));
            } else {
                map.put(field.getName(), normalizeValue(value));
            }
        }

        return map;
    }

    private List<Map<String, Object>> tableToList(JCoTable table) {
        List<Map<String, Object>> rows = new ArrayList<>();

        for (int rowIndex = 0; rowIndex < table.getNumRows(); rowIndex++) {
            table.setRow(rowIndex);
            rows.add(recordToMap(table));
        }

        return rows;
    }

    private Map<String, Object> recordToMap(JCoRecord record) {
        Map<String, Object> map = new LinkedHashMap<>();

        for (JCoField field : record) {
            map.put(field.getName(), normalizeValue(field.getValue()));
        }

        return map;
    }

    private Object normalizeValue(Object value) {
        if (value == null) {
            return null;
        }

        if (value instanceof byte[] bytes) {
            return java.util.Base64.getEncoder().encodeToString(bytes);
        }

        return value.toString();
    }

    private static class SingleDestinationDataProvider implements DestinationDataProvider {

        private final SapRfcProperties rfcProperties;
        private final Properties destinationProperties;

        private SingleDestinationDataProvider(SapRfcProperties rfcProperties) {
            this.rfcProperties = rfcProperties;
            this.destinationProperties = createDestinationProperties(rfcProperties);
        }

        @Override
        public Properties getDestinationProperties(String destinationName) {
            if (rfcProperties.destinationName().equals(destinationName)) {
                return destinationProperties;
            }
            return null;
        }

        @Override
        public void setDestinationDataEventListener(DestinationDataEventListener eventListener) {
        }

        @Override
        public boolean supportsEvents() {
            return false;
        }

        private Properties createDestinationProperties(SapRfcProperties rfc) {
            Properties properties = new Properties();
            properties.setProperty(DestinationDataProvider.JCO_ASHOST, rfc.ashost());
            properties.setProperty(DestinationDataProvider.JCO_SYSNR, rfc.sysnr());
            properties.setProperty(DestinationDataProvider.JCO_CLIENT, rfc.client());
            properties.setProperty(DestinationDataProvider.JCO_USER, rfc.user());
            properties.setProperty(DestinationDataProvider.JCO_PASSWD, rfc.passwd());
            properties.setProperty(DestinationDataProvider.JCO_LANG, rfc.lang());
            properties.setProperty(DestinationDataProvider.JCO_POOL_CAPACITY, rfc.poolCapacity());
            properties.setProperty(DestinationDataProvider.JCO_PEAK_LIMIT, rfc.peakLimit());
            return properties;
        }
    }
}

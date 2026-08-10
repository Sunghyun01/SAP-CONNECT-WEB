package com.sapconsole.app.client;

import com.sap.conn.jco.JCoDestination;
import com.sap.conn.jco.JCoDestinationManager;
import com.sap.conn.jco.JCoField;
import com.sap.conn.jco.JCoFunction;
import com.sap.conn.jco.JCoParameterList;
import com.sap.conn.jco.JCoTable;
import com.sap.conn.jco.ext.DestinationDataEventListener;
import com.sap.conn.jco.ext.DestinationDataProvider;
import com.sap.conn.jco.ext.Environment;
import com.sapconsole.app.config.SapRfcProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

@Component
public class SapRfcClient {

    private static final MemoryDestinationDataProvider DESTINATION_PROVIDER =
            new MemoryDestinationDataProvider();

    private static final AtomicBoolean PROVIDER_REGISTERED =
            new AtomicBoolean(false);

    private final SapRfcProperties rfcProperties;

    public SapRfcClient(SapRfcProperties rfcProperties) {
        this.rfcProperties = rfcProperties;
        registerDestination();
    }

    private void registerDestination() {
        if (PROVIDER_REGISTERED.compareAndSet(false, true)) {
            if (!Environment.isDestinationDataProviderRegistered()) {
                Environment.registerDestinationDataProvider(DESTINATION_PROVIDER);
            }
        }

        Properties connectProperties = new Properties();

        connectProperties.setProperty(DestinationDataProvider.JCO_ASHOST, rfcProperties.ashost());
        connectProperties.setProperty(DestinationDataProvider.JCO_SYSNR, rfcProperties.sysnr());
        connectProperties.setProperty(DestinationDataProvider.JCO_CLIENT, rfcProperties.client());
        connectProperties.setProperty(DestinationDataProvider.JCO_USER, rfcProperties.user());
        connectProperties.setProperty(DestinationDataProvider.JCO_PASSWD, rfcProperties.passwd());
        connectProperties.setProperty(DestinationDataProvider.JCO_LANG, valueOrDefault(rfcProperties.lang(), "EN"));
        connectProperties.setProperty(DestinationDataProvider.JCO_POOL_CAPACITY, valueOrDefault(rfcProperties.poolCapacity(), "3"));
        connectProperties.setProperty(DestinationDataProvider.JCO_PEAK_LIMIT, valueOrDefault(rfcProperties.peakLimit(), "10"));

        DESTINATION_PROVIDER.addDestination(
                rfcProperties.destinationName(),
                connectProperties
        );
    }

    public Map<String, Object> callFunction(
            String functionName,
            Map<String, Object> importParams,
            List<String> outputTableNames
    ) {
        try {
            JCoDestination destination = JCoDestinationManager.getDestination(
                    rfcProperties.destinationName()
            );

            JCoFunction function = destination
                    .getRepository()
                    .getFunction(functionName);

            if (function == null) {
                throw new RuntimeException("RFC Function not found: " + functionName);
            }

            setImportParameters(function, importParams);

            function.execute(destination);

            Map<String, Object> result = new LinkedHashMap<>();

            result.put("functionName", functionName);
            result.put("destinationName", rfcProperties.destinationName());
            result.put("exports", readExportParameters(function));
            result.put("tables", readTableParameters(function, outputTableNames));

            return result;

        } catch (Exception e) {
            throw new RuntimeException("SAP RFC call failed: " + e.getMessage(), e);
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

        importParams.forEach((name, value) -> {
            if (name == null || name.isBlank()) {
                return;
            }

            imports.setValue(name.trim().toUpperCase(), value);
        });
    }

    private Map<String, Object> readExportParameters(JCoFunction function) {
        Map<String, Object> exports = new LinkedHashMap<>();

        JCoParameterList exportParameterList = function.getExportParameterList();

        if (exportParameterList == null) {
            return exports;
        }

        for (JCoField field : exportParameterList) {
            exports.put(field.getName(), field.getString());
        }

        return exports;
    }

    private Map<String, Object> readTableParameters(
            JCoFunction function,
            List<String> outputTableNames
    ) {
        Map<String, Object> tables = new LinkedHashMap<>();

        JCoParameterList tableParameterList = function.getTableParameterList();

        if (tableParameterList == null) {
            return tables;
        }

        boolean readAllTables = outputTableNames == null || outputTableNames.isEmpty();

        if (readAllTables) {
            for (JCoField tableField : tableParameterList) {
                String tableName = tableField.getName();

                try {
                    JCoTable table = tableParameterList.getTable(tableName);
                    tables.put(tableName, convertTableToList(table));
                } catch (Exception e) {
                    tables.put(tableName, "TABLE READ FAILED: " + e.getMessage());
                }
            }

            return tables;
        }

        for (String tableName : outputTableNames) {
            if (tableName == null || tableName.isBlank()) {
                continue;
            }

            String normalizedTableName = tableName.trim().toUpperCase();

            try {
                JCoTable table = tableParameterList.getTable(normalizedTableName);
                tables.put(normalizedTableName, convertTableToList(table));
            } catch (Exception e) {
                tables.put(
                        normalizedTableName,
                        "TABLE PARAMETER NOT FOUND OR READ FAILED: " + e.getMessage()
                );
            }
        }

        return tables;
    }

    private List<Map<String, Object>> convertTableToList(JCoTable table) {
        List<Map<String, Object>> rows = new ArrayList<>();

        if (table == null) {
            return rows;
        }

        for (int i = 0; i < table.getNumRows(); i++) {
            table.setRow(i);

            Map<String, Object> row = new LinkedHashMap<>();

            for (JCoField field : table) {
                row.put(field.getName(), field.getString());
            }

            rows.add(row);
        }

        return rows;
    }

    private String valueOrDefault(String value, String defaultValue) {
        if (value == null || value.isBlank()) {
            return defaultValue;
        }

        return value;
    }

    private static class MemoryDestinationDataProvider implements DestinationDataProvider {

        private final ConcurrentHashMap<String, Properties> destinations =
                new ConcurrentHashMap<>();

        public void addDestination(String destinationName, Properties properties) {
            destinations.put(destinationName, properties);
        }

        @Override
        public Properties getDestinationProperties(String destinationName) {
            return destinations.get(destinationName);
        }

        @Override
        public void setDestinationDataEventListener(DestinationDataEventListener eventListener) {
        }

        @Override
        public boolean supportsEvents() {
            return false;
        }
    }
}
package com.sapconsole.app.client;

import com.sapconsole.app.config.SapODataProperties;
import com.sapconsole.app.dto.ODataActionRequest;
import com.sapconsole.app.dto.RawResult;
import org.springframework.stereotype.Component;

import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class SapODataClient {

    private final SapODataProperties properties;
    private final HttpClient httpClient;

    public SapODataClient(SapODataProperties properties) throws Exception {
        this.properties = properties;
        this.httpClient = createTrustAllHttpClient();
    }

    public RawResult serviceRoot() {
        String uri = properties.servicePath() + "/?sap-client=" + properties.client();
        return get(uri, "application/json");
    }

    public RawResult metadata() {
        String uri = properties.servicePath() + "/$metadata?sap-client=" + properties.client();
        return get(uri, "application/xml");
    }

    public RawResult getEntitySet(String entitySet, String query) {
        StringBuilder uri = new StringBuilder();
        uri.append(properties.servicePath())
                .append("/")
                .append(entitySet)
                .append("?sap-client=")
                .append(properties.client());

        if (query != null && !query.isBlank()) {
            String normalizedQuery = query.startsWith("?") ? query.substring(1) : query;
            uri.append("&").append(normalizedQuery);
        }

        return get(uri.toString(), "application/json");
    }

    public RawResult getEntityByKey(String entitySet, String keyName, String keyValue) {
        String uri = properties.servicePath()
                + "/"
                + entitySet
                + "("
                + keyName
                + "='"
                + escapeODataString(keyValue)
                + "')?sap-client="
                + properties.client();

        return get(uri, "application/json");
    }

    public String executeBoundAction(String entitySet, String keyName, String keyValue, String actionName) {
        CsrfTokenResult csrf = fetchCsrfToken();

        String uri = properties.servicePath()
                + "/"
                + entitySet
                + "("
                + keyName
                + "='"
                + keyValue
                + "')/SAP__self."
                + actionName
                + "?sap-client="
                + properties.client();

        HttpRequest request = baseRequest(uri)
                .header("Content-Type", "application/json")
                .header("X-CSRF-Token", csrf.token())
                .header("Cookie", csrf.cookieHeader())
                .POST(HttpRequest.BodyPublishers.ofString("{}"))
                .build();

        HttpResponse<String> response = sendRaw(request);

        if (response.statusCode() >= 400) {
            throw new RuntimeException(
                    "HTTP "
                            + response.statusCode()
                            + " / HEADERS: "
                            + response.headers().map()
                            + " / BODY: "
                            + response.body()
            );
        }

        return response.body();
    }

    private RawResult get(String uri, String accept) {
        HttpRequest request = baseRequest(uri)
                .header("Accept", accept)
                .GET()
                .build();

        return send(request);
    }

    private CsrfTokenResult fetchCsrfToken() {
        String uri = properties.servicePath()
                + "/$metadata?sap-client="
                + properties.client();

        HttpRequest request = baseRequest(uri)
                .header("Accept", "application/xml")
                .header("X-CSRF-Token", "Fetch")
                .GET()
                .build();

        HttpResponse<String> response = sendRaw(request);

        String token = firstHeader(response, "x-csrf-token");

        if (token == null || token.isBlank()) {
            throw new RuntimeException(
                    "CSRF token is empty. HTTP "
                            + response.statusCode()
                            + " / HEADERS: "
                            + response.headers().map()
                            + " / BODY: "
                            + response.body()
            );
        }

        List<String> setCookieHeaders = response.headers().allValues("set-cookie");

        String cookieHeader = setCookieHeaders.stream()
                .map(cookie -> cookie.split(";", 2)[0])
                .collect(Collectors.joining("; "));

        return new CsrfTokenResult(token, cookieHeader);
    }

    private RawResult send(HttpRequest request) {
        HttpResponse<String> response = sendRaw(request);
        RawResult result = new RawResult(response.statusCode(), response.body());

        if (response.statusCode() >= 400) {
            throw new RuntimeException("HTTP " + response.statusCode() + " / BODY: " + response.body());
        }

        return result;
    }

    private HttpResponse<String> sendRaw(HttpRequest request) {
        try {
            return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (Exception e) {
            throw new RuntimeException("SAP OData request failed: " + e.getMessage(), e);
        }
    }

    private HttpRequest.Builder baseRequest(String uri) {
        String fullUrl = properties.baseUrl() + uri;

        System.out.println("[SAP ODATA REQUEST] " + fullUrl);
        System.out.println("[SAP ODATA USER] " + properties.username());

        return HttpRequest.newBuilder()
                .uri(URI.create(fullUrl))
                .version(HttpClient.Version.HTTP_1_1)
                .header("Authorization", basicAuth())
                .header("Accept", "application/json");
    }

    private String basicAuth() {
        String plain = properties.username() + ":" + properties.password();

        String encoded = Base64.getEncoder()
                .encodeToString(plain.getBytes(StandardCharsets.UTF_8));

        return "Basic " + encoded;
    }

    private String escapeODataString(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("'", "''");
    }

    private String firstHeader(HttpResponse<String> response, String headerName) {
        return response.headers()
                .map()
                .entrySet()
                .stream()
                .filter(entry -> entry.getKey().equalsIgnoreCase(headerName))
                .flatMap(entry -> entry.getValue().stream())
                .findFirst()
                .orElse(null);
    }

    private HttpClient createTrustAllHttpClient() throws Exception {
        TrustManager[] trustAllCerts = new TrustManager[]{
                new X509TrustManager() {
                    @Override
                    public void checkClientTrusted(X509Certificate[] chain, String authType) {
                    }

                    @Override
                    public void checkServerTrusted(X509Certificate[] chain, String authType) {
                    }

                    @Override
                    public X509Certificate[] getAcceptedIssuers() {
                        return new X509Certificate[0];
                    }
                }
        };

        SSLContext sslContext = SSLContext.getInstance("TLS");
        sslContext.init(null, trustAllCerts, new SecureRandom());

        return HttpClient.newBuilder()
                .sslContext(sslContext)
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    private record CsrfTokenResult(
            String token,
            String cookieHeader
    ) {
    }
}

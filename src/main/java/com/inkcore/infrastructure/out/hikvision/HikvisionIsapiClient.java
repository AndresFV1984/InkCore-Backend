package com.inkcore.infrastructure.out.hikvision;

import com.inkcore.domain.accessdevice.exception.DeviceConnectionException;
import com.inkcore.domain.accessdevice.model.DeviceConnectionParams;
import com.inkcore.infrastructure.config.DeviceProperties;
import org.apache.hc.client5.http.auth.AuthScope;
import org.apache.hc.client5.http.auth.UsernamePasswordCredentials;
import org.apache.hc.client5.http.classic.methods.HttpGet;
import org.apache.hc.client5.http.classic.methods.HttpPost;
import org.apache.hc.client5.http.classic.methods.HttpPut;
import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.client5.http.impl.auth.BasicCredentialsProvider;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder;
import org.apache.hc.client5.http.ssl.NoopHostnameVerifier;
import org.apache.hc.client5.http.ssl.SSLConnectionSocketFactoryBuilder;
import org.apache.hc.core5.http.ClassicHttpResponse;
import org.apache.hc.core5.http.ContentType;
import org.apache.hc.core5.http.io.entity.EntityUtils;
import org.apache.hc.core5.http.io.entity.StringEntity;
import org.apache.hc.core5.ssl.SSLContexts;
import org.apache.hc.core5.util.Timeout;
import org.springframework.stereotype.Component;

import javax.net.ssl.SSLContext;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

@Component
public class HikvisionIsapiClient {

    private final DeviceProperties properties;

    public HikvisionIsapiClient(DeviceProperties properties) {
        this.properties = properties;
    }

    public String get(DeviceConnectionParams params, String path) {
        return execute(params, new HttpGet(params.baseUrl() + path));
    }

    public String put(DeviceConnectionParams params, String path, String body, ContentType contentType) {
        HttpPut put = new HttpPut(params.baseUrl() + path);
        if (body != null) {
            put.setEntity(new StringEntity(body, contentType));
        }
        return execute(params, put);
    }

    public String post(DeviceConnectionParams params, String path, String body, ContentType contentType) {
        HttpPost post = new HttpPost(params.baseUrl() + path);
        if (body != null) {
            post.setEntity(new StringEntity(body, contentType));
        }
        return execute(params, post);
    }

    private String execute(DeviceConnectionParams params, org.apache.hc.core5.http.ClassicHttpRequest request) {
        RequestConfig requestConfig = RequestConfig.custom()
                .setConnectionRequestTimeout(Timeout.of(Duration.ofMillis(properties.getConnectTimeoutMs())))
                .setResponseTimeout(Timeout.of(Duration.ofMillis(properties.getReadTimeoutMs())))
                .build();

        BasicCredentialsProvider credentialsProvider = new BasicCredentialsProvider();
        credentialsProvider.setCredentials(
                new AuthScope(params.ipAddress(), params.port()),
                new UsernamePasswordCredentials(params.username(), params.password().toCharArray())
        );

        try (CloseableHttpClient client = HttpClients.custom()
                .setDefaultCredentialsProvider(credentialsProvider)
                .setDefaultRequestConfig(requestConfig)
                .setConnectionManager(PoolingHttpClientConnectionManagerBuilder.create()
                        .setSSLSocketFactory(SSLConnectionSocketFactoryBuilder.create()
                                .setSslContext(sslContext(params.verifyTls()))
                                .setHostnameVerifier(params.verifyTls() ? null : NoopHostnameVerifier.INSTANCE)
                                .build())
                        .build())
                .build()) {

            return client.execute(request, response -> {
                try {
                    return readResponse(response);
                } catch (Exception ex) {
                    throw new DeviceConnectionException("Error leyendo respuesta ISAPI: " + ex.getMessage(), ex);
                }
            });
        } catch (DeviceConnectionException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new DeviceConnectionException("No se pudo conectar al dispositivo: " + ex.getMessage(), ex);
        }
    }

    private static String readResponse(ClassicHttpResponse response) throws java.io.IOException, org.apache.hc.core5.http.ParseException {
        int status = response.getCode();
        String body = response.getEntity() != null
                ? EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8)
                : "";
        if (status >= 200 && status < 300) {
            return body;
        }
        throw new DeviceConnectionException(
                "ISAPI respondió HTTP " + status + (body.isBlank() ? "" : ": " + truncate(body))
        );
    }

    private static SSLContext sslContext(boolean verifyTls) {
        try {
            if (verifyTls) {
                return SSLContexts.createSystemDefault();
            }
            return SSLContexts.custom().loadTrustMaterial(null, (chain, authType) -> true).build();
        } catch (Exception ex) {
            throw new IllegalStateException("No se pudo inicializar SSL para ISAPI", ex);
        }
    }

    private static String truncate(String body) {
        if (body.length() <= 200) {
            return body;
        }
        return body.substring(0, 200) + "...";
    }
}
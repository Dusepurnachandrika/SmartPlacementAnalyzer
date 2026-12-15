package com.smartplacement.coding;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Arrays;
import java.util.Enumeration;
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.TrustManagerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(CodeExecutionProperties.class)
public class CodeExecutionConfiguration {

    @Bean
    @ConditionalOnProperty(
            prefix = "app.coding.execution",
            name = "enabled",
            havingValue = "true",
            matchIfMissing = true)
    public RestClient pistonHttpRestClient(
            CodeExecutionProperties properties) {
        URI baseUri = URI.create(properties.getPistonBaseUrl());
        boolean usesHttps = "https".equalsIgnoreCase(baseUri.getScheme());
        if (!(usesHttps || "http".equalsIgnoreCase(baseUri.getScheme()))
                || baseUri.getHost() == null
                || baseUri.getUserInfo() != null
                || baseUri.getQuery() != null
                || baseUri.getFragment() != null) {
            throw new IllegalStateException("app.coding.execution.piston-base-url must be an HTTP(S) origin or base path");
        }

        boolean hasMtlsSettings = hasMtlsSettings(properties);
        if (properties.isPistonMtlsRequired() && !usesHttps) {
            throw new IllegalStateException("Piston mTLS requires an HTTPS base URL");
        }
        if (hasMtlsSettings && !usesHttps) {
            throw new IllegalStateException("Piston mTLS settings cannot be used with an HTTP base URL");
        }

        HttpClient.Builder httpClientBuilder = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(properties.getConnectTimeoutMs()))
                .version(HttpClient.Version.HTTP_1_1);
        if (usesHttps) {
            SSLParameters sslParameters = new SSLParameters();
            sslParameters.setEndpointIdentificationAlgorithm("HTTPS");
            httpClientBuilder.sslParameters(sslParameters);
        }
        if (properties.isPistonMtlsRequired() || hasMtlsSettings) {
            httpClientBuilder.sslContext(createPistonSslContext(properties));
        }

        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClientBuilder.build());
        requestFactory.setReadTimeout(Duration.ofMillis(properties.getResponseTimeoutMs()));
        return RestClient.builder()
                .baseUrl(properties.getPistonBaseUrl())
                .requestFactory(requestFactory)
                .build();
    }

    private boolean hasMtlsSettings(CodeExecutionProperties properties) {
        return hasText(properties.getPistonTrustStorePath())
                || hasText(properties.getPistonTrustStorePassword())
                || hasText(properties.getPistonKeyStorePath())
                || hasText(properties.getPistonKeyStorePassword())
                || hasText(properties.getPistonKeyPassword());
    }

    private SSLContext createPistonSslContext(CodeExecutionProperties properties) {
        requireSetting(properties.getPistonTrustStorePath(), "truststore path");
        requireSetting(properties.getPistonTrustStorePassword(), "truststore password");
        requireSetting(properties.getPistonKeyStorePath(), "client keystore path");
        requireSetting(properties.getPistonKeyStorePassword(), "client keystore password");
        requireSetting(properties.getPistonTrustStoreType(), "truststore type");
        requireSetting(properties.getPistonKeyStoreType(), "client keystore type");

        Path trustStorePath = Path.of(properties.getPistonTrustStorePath());
        Path keyStorePath = Path.of(properties.getPistonKeyStorePath());
        requireReadableFile(trustStorePath, "truststore");
        requireReadableFile(keyStorePath, "client keystore");

        char[] trustStorePassword = properties.getPistonTrustStorePassword().toCharArray();
        char[] keyStorePassword = properties.getPistonKeyStorePassword().toCharArray();
        String configuredKeyPassword = hasText(properties.getPistonKeyPassword())
                ? properties.getPistonKeyPassword()
                : properties.getPistonKeyStorePassword();
        char[] keyPassword = configuredKeyPassword.toCharArray();
        try {
            KeyStore trustStore = loadKeyStore(
                    trustStorePath, trustStorePassword, properties.getPistonTrustStoreType());
            if (!hasCertificates(trustStore)) {
                throw new IllegalStateException("Configured Piston truststore contains no certificates");
            }

            KeyStore keyStore = loadKeyStore(
                    keyStorePath, keyStorePassword, properties.getPistonKeyStoreType());
            if (!hasClientCertificate(keyStore)) {
                throw new IllegalStateException("Configured Piston keystore contains no client certificate");
            }

            TrustManagerFactory trustManagerFactory =
                    TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
            trustManagerFactory.init(trustStore);

            KeyManagerFactory keyManagerFactory =
                    KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
            keyManagerFactory.init(keyStore, keyPassword);

            SSLContext sslContext = SSLContext.getInstance("TLS");
            sslContext.init(
                    keyManagerFactory.getKeyManagers(),
                    trustManagerFactory.getTrustManagers(),
                    new SecureRandom());
            return sslContext;
        } catch (GeneralSecurityException | IOException exception) {
            throw new IllegalStateException("Unable to initialize Piston mTLS from configured key/trust stores", exception);
        } finally {
            Arrays.fill(trustStorePassword, '\0');
            Arrays.fill(keyStorePassword, '\0');
            Arrays.fill(keyPassword, '\0');
        }
    }

    private KeyStore loadKeyStore(Path path, char[] password, String type)
            throws GeneralSecurityException, IOException {
        KeyStore keyStore = KeyStore.getInstance(type);
        try (var inputStream = Files.newInputStream(path)) {
            keyStore.load(inputStream, password);
        }
        return keyStore;
    }

    private boolean hasCertificates(KeyStore keyStore) throws GeneralSecurityException {
        Enumeration<String> aliases = keyStore.aliases();
        while (aliases.hasMoreElements()) {
            if (keyStore.getCertificate(aliases.nextElement()) != null) {
                return true;
            }
        }
        return false;
    }

    private boolean hasClientCertificate(KeyStore keyStore) throws GeneralSecurityException {
        Enumeration<String> aliases = keyStore.aliases();
        while (aliases.hasMoreElements()) {
            String alias = aliases.nextElement();
            if (keyStore.isKeyEntry(alias)
                    && keyStore.getCertificate(alias) != null
                    && keyStore.getCertificateChain(alias) != null) {
                return true;
            }
        }
        return false;
    }

    private void requireReadableFile(Path path, String description) {
        if (!Files.isRegularFile(path) || !Files.isReadable(path)) {
            throw new IllegalStateException("Configured Piston " + description + " is not a readable file");
        }
    }

    private void requireSetting(String value, String description) {
        if (!hasText(value)) {
            throw new IllegalStateException("Piston mTLS requires a configured " + description);
        }
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}

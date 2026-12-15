package com.smartplacement.coding;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpsConfigurator;
import com.sun.net.httpserver.HttpsParameters;
import com.sun.net.httpserver.HttpsServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

class CodeExecutionConfigurationTest {

    private static final String PISTON_RESPONSE = """
            {
              "language": "javascript",
              "version": "20.11.1",
              "run": {
                "stdout": "verified",
                "stderr": "",
                "code": 0,
                "signal": null,
                "cpu_time": 1.0,
                "wall_time": 1.0,
                "time": 0.001,
                "memory": 1024
              }
            }
            """;

    @TempDir
    private static Path tempDirectory;

    private static String testStorePassword;
    private static Path serverKeyStore;
    private static Path hostnameMismatchServerKeyStore;
    private static Path clientKeyStore;
    private static Path trustedGatewayStore;
    private static Path trustedHostnameMismatchGatewayStore;
    private static Path clientCertificateTrustStore;

    @BeforeAll
    static void createEphemeralTlsFixtures() throws Exception {
        byte[] randomPassword = new byte[24];
        new SecureRandom().nextBytes(randomPassword);
        testStorePassword = Base64.getUrlEncoder().withoutPadding().encodeToString(randomPassword);

        serverKeyStore = tempDirectory.resolve("gateway.p12");
        hostnameMismatchServerKeyStore = tempDirectory.resolve("hostname-mismatch-gateway.p12");
        clientKeyStore = tempDirectory.resolve("backend-client.p12");
        Path serverCertificate = tempDirectory.resolve("gateway.crt");
        Path hostnameMismatchCertificate = tempDirectory.resolve("hostname-mismatch-gateway.crt");
        Path clientCertificate = tempDirectory.resolve("backend-client.crt");
        trustedGatewayStore = tempDirectory.resolve("trusted-gateway.p12");
        trustedHostnameMismatchGatewayStore = tempDirectory.resolve("trusted-hostname-mismatch-gateway.p12");
        clientCertificateTrustStore = tempDirectory.resolve("trusted-client.p12");

        generateKeyPair("gateway", serverKeyStore, "ip:127.0.0.1,dns:localhost");
        generateKeyPair("hostname-mismatch-gateway", hostnameMismatchServerKeyStore, "dns:wrong-host.invalid");
        generateKeyPair("backend-client", clientKeyStore, null);
        exportCertificate("gateway", serverKeyStore, serverCertificate);
        exportCertificate("hostname-mismatch-gateway", hostnameMismatchServerKeyStore, hostnameMismatchCertificate);
        exportCertificate("backend-client", clientKeyStore, clientCertificate);
        importCertificate("gateway", serverCertificate, trustedGatewayStore);
        importCertificate(
                "hostname-mismatch-gateway", hostnameMismatchCertificate, trustedHostnameMismatchGatewayStore);
        importCertificate("backend-client", clientCertificate, clientCertificateTrustStore);
    }

    @Test
    void keepsLocalDevelopmentHttpModeWithoutTlsStores() throws Exception {
        HttpServer server = HttpServer.create(loopbackAddress(), 0);
        server.createContext("/api/v2/execute", this::respondWithPistonResult);
        server.start();
        try {
            CodeExecutionProperties properties = new CodeExecutionProperties();
            properties.setPistonBaseUrl("http://127.0.0.1:" + server.getAddress().getPort());

            PistonExecutionResult result = pistonClient(properties).execute(request());

            assertEquals("verified", result.run().stdout());
        } finally {
            server.stop(0);
        }
    }

    @Test
    void configuresMutualTlsAndVerifiesTheGatewayCertificate() throws Exception {
        AtomicInteger requests = new AtomicInteger();
        HttpsServer server = startMutualTlsServer(requests);
        try {
            CodeExecutionProperties properties = mtlsProperties(server.getAddress().getPort(), trustedGatewayStore);

            PistonExecutionResult result = pistonClient(properties).execute(request());

            assertEquals("verified", result.run().stdout());
            assertEquals(1, requests.get());
        } finally {
            server.stop(0);
        }
    }

    @Test
    void rejectsMissingTrustStoreWhenMtlsIsRequired() {
        CodeExecutionProperties properties = new CodeExecutionProperties();
        properties.setPistonBaseUrl("https://127.0.0.1:8443");
        properties.setPistonMtlsRequired(true);

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> new CodeExecutionConfiguration().pistonHttpRestClient(properties));

        assertTrue(exception.getMessage().contains("truststore path"));
    }

    @Test
    void disabledExecutionDoesNotCreateOrRequirePistonClient() {
        new ApplicationContextRunner()
                .withUserConfiguration(
                        CodeExecutionConfiguration.class,
                        CodeExecutionService.class,
                        PistonRestClient.class)
                .withPropertyValues(
                        "app.coding.execution.enabled=false",
                        "app.coding.execution.piston-base-url=")
                .run(context -> {
                    assertNull(context.getStartupFailure());
                    assertNotNull(context.getBean(CodeExecutionService.class));
                    assertFalse(context.containsBean("pistonHttpRestClient"));
                    assertFalse(context.containsBean("pistonRestClient"));
                    assertThrows(
                            CodeExecutionDisabledException.class,
                            () -> context.getBean(CodeExecutionService.class).execute(
                                    new CodeExecutionRequest("JAVA", "class Main {}", ""))
                    );
                });
    }

    @Test
    void rejectsHttpWhenMtlsIsRequired() {
        CodeExecutionProperties properties = new CodeExecutionProperties();
        properties.setPistonMtlsRequired(true);

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> new CodeExecutionConfiguration().pistonHttpRestClient(properties));

        assertTrue(exception.getMessage().contains("HTTPS base URL"));
    }

    @Test
    void rejectsMissingClientCertificate() {
        CodeExecutionProperties properties = new CodeExecutionProperties();
        properties.setPistonBaseUrl("https://127.0.0.1:8443");
        properties.setPistonMtlsRequired(true);
        properties.setPistonTrustStorePath(trustedGatewayStore.toString());
        properties.setPistonTrustStorePassword(testStorePassword);
        properties.setPistonKeyStorePath(clientCertificateTrustStore.toString());
        properties.setPistonKeyStorePassword(testStorePassword);

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> new CodeExecutionConfiguration().pistonHttpRestClient(properties));

        assertTrue(exception.getMessage().contains("no client certificate"));
    }

    @Test
    void rejectsInvalidCertificateStoreConfiguration() throws Exception {
        Path invalidStore = tempDirectory.resolve("invalid-store.p12");
        Files.writeString(invalidStore, "not a certificate store", StandardCharsets.UTF_8);
        CodeExecutionProperties properties = new CodeExecutionProperties();
        properties.setPistonBaseUrl("https://127.0.0.1:8443");
        properties.setPistonMtlsRequired(true);
        properties.setPistonTrustStorePath(invalidStore.toString());
        properties.setPistonTrustStorePassword(testStorePassword);
        properties.setPistonKeyStorePath(clientKeyStore.toString());
        properties.setPistonKeyStorePassword(testStorePassword);

        assertThrows(
                IllegalStateException.class,
                () -> new CodeExecutionConfiguration().pistonHttpRestClient(properties));
    }

    @Test
    void failsProductionStartupWhenMtlsStoresAreMissing() {
        new ApplicationContextRunner()
                .withInitializer(new ConfigDataApplicationContextInitializer())
                .withUserConfiguration(CodeExecutionConfiguration.class)
                .withPropertyValues(
                        "spring.profiles.active=prod",
                        "app.coding.execution.enabled=true",
                        "PISTON_BASE_URL=https://piston.internal:8443")
                .run(context -> {
                    assertNotNull(context.getStartupFailure());
                    assertTrue(rootCauseMessage(context.getStartupFailure()).contains("truststore path"));
                });
    }

    @Test
    void loadsMtlsStoresFromProductionEnvironmentSettings() {
        new ApplicationContextRunner()
                .withInitializer(new ConfigDataApplicationContextInitializer())
                .withUserConfiguration(CodeExecutionConfiguration.class)
                .withPropertyValues(
                        "spring.profiles.active=prod",
                        "app.coding.execution.enabled=true",
                        "PISTON_BASE_URL=https://piston.internal:8443",
                        "PISTON_TLS_TRUSTSTORE_PATH=" + trustedGatewayStore,
                        "PISTON_TLS_TRUSTSTORE_PASSWORD=" + testStorePassword,
                        "PISTON_TLS_KEYSTORE_PATH=" + clientKeyStore,
                        "PISTON_TLS_KEYSTORE_PASSWORD=" + testStorePassword)
                .run(context -> {
                    assertNull(context.getStartupFailure());
                    assertNotNull(context.getBean(RestClient.class));
                });
    }

    @Test
    void doesNotFallBackWhenGatewayCertificateVerificationFails() throws Exception {
        AtomicInteger requests = new AtomicInteger();
        HttpsServer server = startMutualTlsServer(requests);
        try {
            CodeExecutionProperties properties =
                    mtlsProperties(server.getAddress().getPort(), clientCertificateTrustStore);

            assertThrows(PistonUnavailableException.class, () -> pistonClient(properties).execute(request()));
            assertEquals(0, requests.get());
        } finally {
            server.stop(0);
        }
    }

    @Test
    void rejectsTrustedGatewayCertificateWithMismatchedHostname() throws Exception {
        AtomicInteger requests = new AtomicInteger();
        HttpsServer server = startMutualTlsServer(requests, hostnameMismatchServerKeyStore);
        try {
            CodeExecutionProperties properties =
                    mtlsProperties(server.getAddress().getPort(), trustedHostnameMismatchGatewayStore);

            assertThrows(PistonUnavailableException.class, () -> pistonClient(properties).execute(request()));
            assertEquals(0, requests.get());
        } finally {
            server.stop(0);
        }
    }

    private PistonRestClient pistonClient(CodeExecutionProperties properties) {
        RestClient restClient = new CodeExecutionConfiguration().pistonHttpRestClient(properties);
        return new PistonRestClient(restClient, JsonMapper.builder().build());
    }

    private CodeExecutionProperties mtlsProperties(int port, Path trustStore) {
        CodeExecutionProperties properties = new CodeExecutionProperties();
        properties.setPistonBaseUrl("https://127.0.0.1:" + port);
        properties.setPistonMtlsRequired(true);
        properties.setPistonTrustStorePath(trustStore.toString());
        properties.setPistonTrustStorePassword(testStorePassword);
        properties.setPistonKeyStorePath(clientKeyStore.toString());
        properties.setPistonKeyStorePassword(testStorePassword);
        properties.setConnectTimeoutMs(10_000);
        return properties;
    }

    private HttpsServer startMutualTlsServer(AtomicInteger requests) throws Exception {
        return startMutualTlsServer(requests, serverKeyStore);
    }

    private HttpsServer startMutualTlsServer(AtomicInteger requests, Path gatewayKeyStore) throws Exception {
        HttpsServer server = HttpsServer.create(loopbackAddress(), 0);
        SSLContext sslContext = serverSslContext(gatewayKeyStore);
        server.setHttpsConfigurator(new HttpsConfigurator(sslContext) {
            @Override
            public void configure(HttpsParameters parameters) {
                var sslParameters = getSSLContext().getDefaultSSLParameters();
                sslParameters.setNeedClientAuth(true);
                parameters.setSSLParameters(sslParameters);
            }
        });
        server.createContext("/api/v2/execute", exchange -> {
            requests.incrementAndGet();
            respondWithPistonResult(exchange);
        });
        server.start();
        return server;
    }

    private SSLContext serverSslContext(Path gatewayKeyStore) throws Exception {
        KeyStore serverStore = loadStore(gatewayKeyStore);
        KeyStore clientTrustStore = loadStore(clientCertificateTrustStore);

        KeyManagerFactory keyManagerFactory =
                KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
        keyManagerFactory.init(serverStore, testStorePassword.toCharArray());
        TrustManagerFactory trustManagerFactory =
                TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        trustManagerFactory.init(clientTrustStore);

        SSLContext context = SSLContext.getInstance("TLS");
        context.init(
                keyManagerFactory.getKeyManagers(),
                trustManagerFactory.getTrustManagers(),
                new SecureRandom());
        return context;
    }

    private KeyStore loadStore(Path path) throws Exception {
        KeyStore keyStore = KeyStore.getInstance("PKCS12");
        try (var input = Files.newInputStream(path)) {
            keyStore.load(input, testStorePassword.toCharArray());
        }
        return keyStore;
    }

    private static InetSocketAddress loopbackAddress() throws Exception {
        return new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0);
    }

    private static void generateKeyPair(String alias, Path keyStore, String subjectAlternativeName)
            throws Exception {
        var command = new java.util.ArrayList<>(List.of(
                keytoolPath(),
                "-genkeypair",
                "-noprompt",
                "-alias", alias,
                "-keyalg", "RSA",
                "-keysize", "2048",
                "-validity", "2",
                "-dname", "CN=" + alias,
                "-storetype", "PKCS12",
                "-keystore", keyStore.toString(),
                "-storepass", testStorePassword,
                "-keypass", testStorePassword));
        if (subjectAlternativeName != null) {
            command.addAll(List.of("-ext", "SAN=" + subjectAlternativeName));
        }
        runKeytool(command);
    }

    private static void exportCertificate(String alias, Path keyStore, Path certificate) throws Exception {
        runKeytool(List.of(
                keytoolPath(),
                "-exportcert",
                "-alias", alias,
                "-keystore", keyStore.toString(),
                "-storetype", "PKCS12",
                "-storepass", testStorePassword,
                "-file", certificate.toString()));
    }

    private static void importCertificate(String alias, Path certificate, Path trustStore) throws Exception {
        runKeytool(List.of(
                keytoolPath(),
                "-importcert",
                "-noprompt",
                "-alias", alias,
                "-file", certificate.toString(),
                "-keystore", trustStore.toString(),
                "-storetype", "PKCS12",
                "-storepass", testStorePassword));
    }

    private static void runKeytool(List<String> command) throws Exception {
        Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
        String output;
        try (var input = process.getInputStream()) {
            output = new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
        int exitCode = process.waitFor();
        if (exitCode != 0) {
            throw new IllegalStateException("Could not create ephemeral TLS test fixtures: " + output);
        }
    }

    private static String keytoolPath() {
        String executable = System.getProperty("os.name").toLowerCase().contains("win")
                ? "keytool.exe"
                : "keytool";
        return Path.of(System.getProperty("java.home"), "bin", executable).toString();
    }

    private static PistonExecutionRequest request() {
        return new PistonExecutionRequest(
                "javascript",
                "20.11.1",
                List.of(new PistonExecutionRequest.PistonFile("main.js", "console.log('verified')")),
                "",
                10_000,
                3_000,
                512 * 1024 * 1024,
                128 * 1024 * 1024);
    }

    private void respondWithPistonResult(HttpExchange exchange) throws IOException {
        byte[] response = PISTON_RESPONSE.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(200, response.length);
        try (var output = exchange.getResponseBody()) {
            output.write(response);
        }
    }

    private static String rootCauseMessage(Throwable throwable) {
        Throwable cause = throwable;
        while (cause.getCause() != null) {
            cause = cause.getCause();
        }
        return cause.getMessage() == null ? "" : cause.getMessage();
    }
}

package com.smartplacement.coding;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

class PistonRestClientTest {

    @Test
    void postsPinnedExecutionPayloadToPistonAndParsesResult() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://piston.test");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("http://piston.test/api/v2/execute"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().json("""
                        {
                          "language": "java",
                          "version": "15.0.2",
                          "files": [{"name": "Main.java", "content": "class Main {}"}],
                          "stdin": "",
                          "compile_timeout": 10000,
                          "run_timeout": 3000,
                          "compile_memory_limit": 536870912,
                          "run_memory_limit": 134217728
                        }
                        """))
                .andRespond(withSuccess("""
                        {
                          "language": "java",
                          "version": "15.0.2",
                          "run": {
                            "stdout": "hello",
                            "stderr": "",
                            "output": "hello",
                            "code": 0,
                            "signal": null,
                            "cpu_time": 10.5,
                            "wall_time": 12.0,
                            "time": 0.012,
                            "memory": 1024
                          }
                        }
                        """, MediaType.APPLICATION_JSON));
        PistonRestClient client = new PistonRestClient(builder.build(), JsonMapper.builder().build());

        PistonExecutionResult result = client.execute(new PistonExecutionRequest(
                "java",
                "15.0.2",
                List.of(new PistonExecutionRequest.PistonFile("Main.java", "class Main {}")),
                "",
                10_000,
                3_000,
                512 * 1024 * 1024,
                128 * 1024 * 1024
        ));

        assertEquals("hello", result.run().stdout());
        assertEquals(0, result.run().code());
        assertEquals(10.5, result.run().cpuTime());
        assertEquals(12.0, result.run().wallTime());
        server.verify();
    }

    @Test
    void doesNotExposePistonErrorResponseDetails() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://piston.test");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("http://piston.test/api/v2/execute"))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR)
                        .contentType(MediaType.TEXT_PLAIN)
                        .body("private server detail"));
        PistonRestClient client = new PistonRestClient(builder.build(), JsonMapper.builder().build());

        assertThrows(PistonUnavailableException.class, () -> client.execute(new PistonExecutionRequest(
                "python",
                "3.12.0",
                List.of(new PistonExecutionRequest.PistonFile("main.py", "print(1)")),
                "",
                10_000,
                3_000,
                512 * 1024 * 1024,
                128 * 1024 * 1024
        )));
        server.verify();
    }

    @Test
    void distinguishesPistonBadRequestFromAvailabilityFailure() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://piston.test");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("http://piston.test/api/v2/execute"))
                .andRespond(withStatus(HttpStatus.BAD_REQUEST)
                        .contentType(MediaType.TEXT_PLAIN)
                        .body("private request rejection detail"));
        PistonRestClient client = new PistonRestClient(builder.build(), JsonMapper.builder().build());

        assertThrows(PistonRequestRejectedException.class, () -> client.execute(new PistonExecutionRequest(
                "python",
                "3.12.0",
                List.of(new PistonExecutionRequest.PistonFile("main.py", "print(1)")),
                "",
                10_000,
                3_000,
                512 * 1024 * 1024,
                128 * 1024 * 1024
        )));
        server.verify();
    }
}

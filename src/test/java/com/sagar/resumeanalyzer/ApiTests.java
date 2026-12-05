package com.sagar.resumeanalyzer;

import java.net.URI;
import java.net.http.*;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ApiTests {
    @LocalServerPort int port;
    HttpResponse<String> post(String json) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/resume/analyze"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json)).build();
        return HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
    }

    @Test void exposesOriginalJsonContract() throws Exception {
        var response = post("{\"resumeText\":\"Java\",\"jobDescription\":\"Java and Docker\"}");
        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("\"coverage\":50"));
    }

    @Test void rejectsMissingAndOversizedInputs() throws Exception {
        assertEquals(400, post("{\"resumeText\":\" \",\"jobDescription\":\"Java\"}").statusCode());
        assertEquals(400, post("{\"resumeText\":\"Java\"}").statusCode());
        assertEquals(400, post("{\"resumeText\":\"Java\",\"jobDescription\":\"" + "X".repeat(40001) + "\"}").statusCode());
    }
}

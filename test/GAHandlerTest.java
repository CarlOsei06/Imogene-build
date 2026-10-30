import com.sun.net.httpserver.HttpServer;
import com.utils.Util;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.backend.BackendApplication.GAHandler;
import com.backend.BackendApplication;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.*;

public class GAHandlerTest {

    private HttpServer server;
    private HttpClient client;
    private String baseUrl;

    @BeforeEach
    void setUp() throws IOException {

        // Use a random available port to avoid conflicts with port 8080
        server = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0), 0
        );

        // All endpoints must share the same GA instance
        BackendApplication.GAHandler handler =
                new BackendApplication.GAHandler();

        server.createContext("/ga/start", handler);
        server.createContext("/ga/step", handler);
        server.createContext("/ga/best", handler);
        server.createContext("/ga/smooth", handler);

        server.start();

        client = HttpClient.newHttpClient();

        baseUrl = "http://127.0.0.1:"
                + server.getAddress().getPort();
    }

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
    }

    private HttpResponse<String> request(String path, String method)
            throws Exception {

        HttpRequest.Builder builder = HttpRequest.newBuilder(
                URI.create(baseUrl + path)
        );

        if (method.equals("POST")) {
            builder.POST(HttpRequest.BodyPublishers.noBody());
        } else {
            builder.GET();
        }

        return client.send(
                builder.build(),
                HttpResponse.BodyHandlers.ofString()
        );
    }

    private void startGA() throws Exception {
        HttpResponse<String> response = request(
                "/ga/start?width=20&height=20"
                        + "&population=20&elite=2&regeneration=2",
                "POST"
        );

        assertEquals(200, response.statusCode());
    }

    @Test
    void testGAInitialisation() throws Exception {

        HttpResponse<String> response = request(
                "/ga/start?width=20&height=20"
                        + "&population=20&elite=2&regeneration=2",
                "POST"
        );

        assertEquals(200, response.statusCode());
        assertEquals("GA initialised", response.body());
    }

    @Test
    void testGAStepReturnsImage() throws Exception {

        startGA();

        HttpResponse<String> response =
                request("/ga/step", "POST");

        assertEquals(200, response.statusCode());

        int[][][] rgb = Util.parse3DArray(response.body());

        assertEquals(20, rgb.length);
        assertEquals(20, rgb[0].length);
        assertEquals(3, rgb[0][0].length);
    }

    @Test
    void testBestImageMatchesLastStep() throws Exception {

        startGA();

        HttpResponse<String> step =
                request("/ga/step", "POST");

        HttpResponse<String> best =
                request("/ga/best", "GET");

        assertEquals(200, step.statusCode());
        assertEquals(200, best.statusCode());

        assertEquals(step.body(), best.body());
    }

    @Test
    void testStepWithoutInitialisation() throws Exception {

        HttpResponse<String> response =
                request("/ga/step", "POST");

        assertEquals(409, response.statusCode());
    }

    @Test
    void testInvalidGAConfiguration() throws Exception {

        HttpResponse<String> response = request(
                "/ga/start?population=2&elite=10&regeneration=10",
                "POST"
        );

        assertEquals(400, response.statusCode());
    }

    @Test
    void testRemoteSmoothing() throws Exception {

        startGA();
        request("/ga/step", "POST");

        HttpResponse<String> response =
                request("/ga/smooth", "POST");

        assertEquals(200, response.statusCode());

        int[][][] rgb = Util.parse3DArray(response.body());

        assertEquals(20, rgb.length);
        assertEquals(20, rgb[0].length);
        assertEquals(3, rgb[0][0].length);
    }
}

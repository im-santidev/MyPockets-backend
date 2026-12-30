package io.github.imsantidev.mypockets.support;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * Base of the tests that call the whole API against a real PostgreSQL. Each test creates its own users, so
 * the tests can run in any order and be repeated on the same database.
 */
@SpringBootTest
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@Import(TestDatabase.class)
public abstract class IntegrationTest {

    protected static final String PASSWORD = "Qa-password-1";
    protected static final JsonMapper JSON = JsonMapper.builder()
            .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS)
            .build();

    @Autowired
    protected MockMvc mockMvc;
    @Autowired
    protected JdbcTemplate jdbc;

    /**
     * Sends a request. The body may be a raw JSON {@code String} or any object to serialize, and the headers
     * are name and value pairs.
     */
    protected ApiResponse call(String method, String url, String token, Object body, String... headers) {
        MockHttpServletRequestBuilder request = MockMvcRequestBuilders
                .request(HttpMethod.valueOf(method), java.net.URI.create(url));
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON)
                    .content(body instanceof String raw ? raw : JSON.writeValueAsString(body));
        }
        for (int i = 0; i < headers.length; i += 2) {
            request.header(headers[i], headers[i + 1]);
        }
        try {
            MockHttpServletResponse response = mockMvc.perform(request).andReturn().getResponse();
            String content = response.getContentAsString(StandardCharsets.UTF_8);
            return new ApiResponse(response.getStatus(), content,
                    content.startsWith("{") || content.startsWith("[") ? JSON.readTree(content) : JSON.nullNode());
        } catch (Exception ex) {
            throw new AssertionError(method + " " + url + " threw an exception instead of answering", ex);
        }
    }

    protected ApiResponse get(String url, String token, String... headers) {
        return call("GET", url, token, null, headers);
    }

    protected static String newEmail() {
        return "qa-" + UUID.randomUUID() + "@example.com";
    }

    protected ApiResponse register(String email, String password) {
        return call("POST", "/auth/register", null,
                Map.of("firstName", "Qa", "lastName", "Test", "email", email, "password", password));
    }

    protected ApiResponse login(String email, String password) {
        return call("POST", "/auth/login", null, Map.of("email", email, "password", password));
    }

    protected ApiResponse refresh(String refreshToken) {
        return call("POST", "/auth/refresh", null, Map.of("refreshToken", refreshToken));
    }

    protected TestUser newUser() {
        String email = newEmail();
        register(email, PASSWORD).expect(201);
        ApiResponse tokens = login(email, PASSWORD).expect(200);
        return new TestUser(this, email, tokens.text("accessToken"), tokens.text("refreshToken"));
    }

    /**
     * Runs the tasks at the same time and returns their results in order.
     */
    protected static <T> List<T> simultaneously(List<Callable<T>> tasks) throws Exception {
        CyclicBarrier barrier = new CyclicBarrier(tasks.size());
        try (ExecutorService executor = Executors.newFixedThreadPool(tasks.size())) {
            List<Future<T>> futures = new ArrayList<>();
            for (Callable<T> task : tasks) {
                futures.add(executor.submit(() -> {
                    barrier.await();
                    return task.call();
                }));
            }
            List<T> results = new ArrayList<>();
            for (Future<T> future : futures) {
                results.add(future.get());
            }
            return results;
        }
    }
}

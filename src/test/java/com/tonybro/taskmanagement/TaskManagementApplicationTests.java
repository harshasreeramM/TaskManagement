package com.tonybro.taskmanagement;

import com.tonybro.taskmanagement.repository.TaskRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("h2")
class TaskManagementApplicationTests {

    private static final Pattern TASK_ID_PATTERN = Pattern.compile("\"id\"\\s*:\\s*(\\d+)");

    @LocalServerPort
    private int port;

    @Autowired
    private TaskRepository taskRepository;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    @BeforeEach
    void clearTasks() {
        taskRepository.deleteAll();
    }

    @Test
    void shouldCreateRetrieveAndListTasks() throws Exception {
        HttpResponse<String> created = send("POST", "/api/tasks", """
                {"title":"Integration test task","description":"Exercise the public API"}
                """);

        assertEquals(201, created.statusCode());
        assertNotNull(created.headers().firstValue("Location").orElse(null));
        assertTrue(created.body().contains("\"title\":\"Integration test task\""));
        assertTrue(created.body().contains("\"completed\":false"));
        assertTrue(created.body().contains("\"createdAt\":"));
        String taskId = extractTaskId(created.body());

        HttpResponse<String> retrieved = send("GET", "/api/tasks/" + taskId, null);
        assertEquals(200, retrieved.statusCode());
        assertTrue(retrieved.body().contains("\"description\":\"Exercise the public API\""));

        HttpResponse<String> page = send("GET", "/api/tasks?page=0&size=10", null);
        assertEquals(200, page.statusCode());
        assertTrue(page.body().contains("\"totalElements\":1"));
        assertTrue(page.body().contains("\"id\":" + taskId));
    }

    @Test
    void shouldUpdateCompleteAndDeleteTasks() throws Exception {
        String taskId = createTask();

        HttpResponse<String> updated = send("PUT", "/api/tasks/" + taskId, """
                {"title":"Updated task","description":"Updated description"}
                """);
        assertEquals(200, updated.statusCode());
        assertTrue(updated.body().contains("\"title\":\"Updated task\""));
        assertTrue(updated.body().contains("\"completed\":false"));

        HttpResponse<String> completed = send("PATCH", "/api/tasks/" + taskId + "/complete", null);
        assertEquals(200, completed.statusCode());
        assertTrue(completed.body().contains("\"completed\":true"));

        HttpResponse<String> deleted = send("DELETE", "/api/tasks/" + taskId, null);
        assertEquals(204, deleted.statusCode());

        HttpResponse<String> missing = send("GET", "/api/tasks/" + taskId, null);
        assertEquals(404, missing.statusCode());
        assertTrue(missing.body().contains("Task not found"));
    }

    @Test
    void shouldRejectInvalidTaskRequests() throws Exception {
        HttpResponse<String> blankTitle = send("POST", "/api/tasks", """
                {"title":"   "}
                """);
        assertEquals(400, blankTitle.statusCode());

        String longDescription = "x".repeat(501);
        HttpResponse<String> descriptionTooLong = send("POST", "/api/tasks",
                "{\"title\":\"Valid title\",\"description\":\"" + longDescription + "\"}");
        assertEquals(400, descriptionTooLong.statusCode());
    }

    private String createTask() throws Exception {
        HttpResponse<String> created = send("POST", "/api/tasks", """
                {"title":"Task to update"}
                """);
        assertEquals(201, created.statusCode());
        return extractTaskId(created.body());
    }

    private HttpResponse<String> send(String method, String path, String body) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path));
        if (body == null) {
            request.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            request.header("Content-Type", "application/json")
                    .method(method, HttpRequest.BodyPublishers.ofString(body));
        }
        return httpClient.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private String extractTaskId(String responseBody) {
        Matcher matcher = TASK_ID_PATTERN.matcher(responseBody);
        assertTrue(matcher.find(), "Expected response to contain a task id");
        return matcher.group(1);
    }
}

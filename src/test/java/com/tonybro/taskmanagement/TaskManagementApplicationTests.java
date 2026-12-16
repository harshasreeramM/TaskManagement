package com.tonybro.taskmanagement;

import com.tonybro.taskmanagement.repository.TaskRepository;
import com.tonybro.taskmanagement.repository.UserRepository;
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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("h2")
class TaskManagementApplicationTests {

    private static final Pattern TASK_ID_PATTERN = Pattern.compile("\"id\"\\s*:\\s*(\\d+)");
    private static final Pattern USER_ID_PATTERN = Pattern.compile("\"user_id\"\\s*:\\s*(\\d+)");

    @LocalServerPort
    private int port;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private UserRepository userRepository;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    @BeforeEach
    void clearRepositories() {
        taskRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void shouldCreateRetrieveAndListTasks() throws Exception {
        String userId = createUser();
        HttpResponse<String> created = send("POST", "/api/tasks", """
                {"title":"Integration test task","description":"Exercise the public API","userId":%s}
                """.formatted(userId));

        assertEquals(201, created.statusCode());
        assertNotNull(created.headers().firstValue("Location").orElse(null));
        assertTrue(created.body().contains("\"title\":\"Integration test task\""));
        assertTrue(created.body().contains("\"completed\":false"));
        assertTrue(created.body().contains("\"createdAt\":"));
        assertTrue(created.body().contains("\"userId\":" + userId));
        String taskId = extractTaskId(created.body());

        HttpResponse<String> retrieved = send("GET", "/api/tasks/" + taskId + "?userId=" + userId, null);
        assertEquals(200, retrieved.statusCode());
        assertTrue(retrieved.body().contains("\"description\":\"Exercise the public API\""));

        HttpResponse<String> page = send("GET", "/api/tasks?userId=" + userId + "&page=0&size=10", null);
        assertEquals(200, page.statusCode());
        assertTrue(page.body().contains("\"totalElements\":1"));
        assertTrue(page.body().contains("\"id\":" + taskId));
    }

    @Test
    void shouldCreateRetrieveUpdatePasswordAndDeleteUser() throws Exception {
        HttpResponse<String> created = send("POST", "/api/user", """
                {"name":"Test User","email":"test@example.com","password":"StrongPassword1!"}
                """);

        assertEquals(201, created.statusCode());
        assertNotNull(created.headers().firstValue("Location").orElse(null));
        assertTrue(created.body().contains("\"name\":\"Test User\""));
        String userId = extractUserId(created.body());
        String storedPassword = userRepository.findById(Long.valueOf(userId)).orElseThrow().getHashedPassword();
        assertNotEquals("StrongPassword1!", storedPassword);

        HttpResponse<String> retrieved = send("GET", "/api/user/" + userId, null);
        assertEquals(200, retrieved.statusCode());
        assertTrue(retrieved.body().contains("\"email\":\"test@example.com\""));

        HttpResponse<String> updated = send("PUT", "/api/user/" + userId, """
                {"name":"Updated User","email":"updated@example.com"}
                """);
        assertEquals(200, updated.statusCode());
        assertTrue(updated.body().contains("\"name\":\"Updated User\""));
        assertTrue(updated.body().contains("\"email\":\"updated@example.com\""));

        HttpResponse<String> wrongPassword = send("PATCH", "/api/user/" + userId + "/password", """
                {"oldPassword":"IncorrectPassword1!","newPassword":"AnotherStrongPassword2!"}
                """);
        assertEquals(400, wrongPassword.statusCode());

        HttpResponse<String> passwordChanged = send("PATCH", "/api/user/" + userId + "/password", """
                {"oldPassword":"StrongPassword1!","newPassword":"AnotherStrongPassword2!"}
                """);
        assertEquals(204, passwordChanged.statusCode());

        HttpResponse<String> deleted = send("DELETE", "/api/user/" + userId, null);
        assertEquals(204, deleted.statusCode());

        HttpResponse<String> missing = send("GET", "/api/user/" + userId, null);
        assertEquals(404, missing.statusCode());
    }

    @Test
    void shouldUpdateCompleteAndDeleteTasks() throws Exception {
        String userId = createUser();
        String taskId = createTask(userId);

        HttpResponse<String> updated = send("PUT", "/api/tasks/" + taskId + "?userId=" + userId, """
                {"title":"Updated task","description":"Updated description"}
                """);
        assertEquals(200, updated.statusCode());
        assertTrue(updated.body().contains("\"title\":\"Updated task\""));
        assertTrue(updated.body().contains("\"completed\":false"));

        HttpResponse<String> completed = send(
                "PATCH", "/api/tasks/" + taskId + "/complete?userId=" + userId, null);
        assertEquals(200, completed.statusCode());
        assertTrue(completed.body().contains("\"completed\":true"));

        HttpResponse<String> deleted = send("DELETE", "/api/tasks/" + taskId + "?userId=" + userId, null);
        assertEquals(204, deleted.statusCode());

        HttpResponse<String> missing = send("GET", "/api/tasks/" + taskId + "?userId=" + userId, null);
        assertEquals(404, missing.statusCode());
        assertTrue(missing.body().contains("Task not found"));
    }

    @Test
    void shouldPreventAnotherUserFromChangingOrDeletingTask() throws Exception {
        String ownerId = createUser();
        String otherUserId = createUser("Other User", "other-user@example.com");
        String taskId = createTask(ownerId);

        HttpResponse<String> updated = send("PUT", "/api/tasks/" + taskId + "?userId=" + otherUserId, """
                {"title":"Unauthorized update","description":"Must not be applied"}
                """);
        assertEquals(404, updated.statusCode());

        HttpResponse<String> completed = send("PATCH",
                "/api/tasks/" + taskId + "/complete?userId=" + otherUserId, null);
        assertEquals(404, completed.statusCode());

        HttpResponse<String> deleted = send("DELETE", "/api/tasks/" + taskId + "?userId=" + otherUserId, null);
        assertEquals(404, deleted.statusCode());

        HttpResponse<String> unchanged = send("GET", "/api/tasks/" + taskId + "?userId=" + ownerId, null);
        assertEquals(200, unchanged.statusCode());
        assertTrue(unchanged.body().contains("\"title\":\"Task to update\""));
        assertTrue(unchanged.body().contains("\"completed\":false"));
    }

    @Test
    void shouldRejectUpdatingUserToAnotherUsersEmail() throws Exception {
        String userId = createUser("First User", "first@example.com");
        createUser("Second User", "second@example.com");

        HttpResponse<String> duplicateEmail = send("PUT", "/api/user/" + userId, """
                {"name":"First User","email":"second@example.com"}
                """);

        assertEquals(409, duplicateEmail.statusCode());
    }

    @Test
    void shouldRejectInvalidTaskRequests() throws Exception {
        HttpResponse<String> blankTitle = send("POST", "/api/tasks", """
                {"title":"   ","userId":1}
                """);
        assertEquals(400, blankTitle.statusCode());

        String longDescription = "x".repeat(501);
        HttpResponse<String> descriptionTooLong = send("POST", "/api/tasks",
                "{\"title\":\"Valid title\",\"description\":\"" + longDescription + "\",\"userId\":1}");
        assertEquals(400, descriptionTooLong.statusCode());

        HttpResponse<String> missingUser = send("POST", "/api/tasks", """
                {"title":"Valid title","description":"Missing owner"}
                """);
        assertEquals(400, missingUser.statusCode());

        HttpResponse<String> unknownUser = send("POST", "/api/tasks", """
                {"title":"Valid title","description":"Unknown owner","userId":999999}
                """);
        assertEquals(404, unknownUser.statusCode());
    }

    private String createUser() throws Exception {
        return createUser("Task Owner", "task-owner@example.com");
    }

    private String createUser(String name, String email) throws Exception {
        HttpResponse<String> created = send("POST", "/api/user", """
                {"name":"%s","email":"%s","password":"StrongPassword1!"}
                """.formatted(name, email));
        assertEquals(201, created.statusCode());
        return extractUserId(created.body());
    }

    private String createTask(String userId) throws Exception {
        HttpResponse<String> created = send("POST", "/api/tasks", """
                {"title":"Task to update","userId":%s}
                """.formatted(userId));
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

    private String extractUserId(String responseBody) {
        Matcher matcher = USER_ID_PATTERN.matcher(responseBody);
        assertTrue(matcher.find(), "Expected response to contain a user id");
        return matcher.group(1);
    }
}

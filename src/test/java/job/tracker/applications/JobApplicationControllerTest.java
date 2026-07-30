package job.tracker.applications;

import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.client.HttpClient;
import io.micronaut.http.client.annotation.Client;
import io.micronaut.http.client.exceptions.HttpClientResponseException;
import io.micronaut.security.authentication.UsernamePasswordCredentials;
import io.micronaut.security.token.render.AccessRefreshToken;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import job.tracker.users.RegisterRequest;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@MicronautTest
class JobApplicationControllerTest {

    @Inject
    @Client("/")
    HttpClient client;

    private String registerAndLogin() {
        String email = "jobapp-test-" + UUID.randomUUID() + "@example.com";
        String password = "correct horse battery staple";

        client.toBlocking().exchange(HttpRequest.POST("/register", new RegisterRequest(email, password)));

        AccessRefreshToken token = client.toBlocking().retrieve(
                HttpRequest.POST("/login", new UsernamePasswordCredentials(email, password)),
                AccessRefreshToken.class);
        return token.getAccessToken();
    }

    @Test
    void applicationsRequireAuthentication() {
        var ex = assertThrows(HttpClientResponseException.class, () ->
                client.toBlocking().exchange(HttpRequest.GET("/applications")));
        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatus());
    }

    @Test
    void createListUpdateAndDeleteAnApplication() {
        String token = registerAndLogin();

        JobApplication created = client.toBlocking().retrieve(
                HttpRequest.POST("/applications",
                                new NewApplicationRequest("Acme Corp", "Backend Engineer", "https://acme.example/job", null))
                        .bearerAuth(token),
                JobApplication.class);
        assertEquals("Acme Corp", created.company());
        assertEquals(ApplicationStatus.SAVED, created.status());

        JobApplication[] all = client.toBlocking().retrieve(
                HttpRequest.GET("/applications").bearerAuth(token), JobApplication[].class);
        assertTrue(Arrays.stream(all).anyMatch(a -> a.id().equals(created.id())));

        JobApplication updated = client.toBlocking().retrieve(
                HttpRequest.PATCH("/applications/" + created.id(),
                                new UpdateApplicationRequest(null, null, null, null, ApplicationStatus.APPLIED, null, "Applied via referral"))
                        .bearerAuth(token),
                JobApplication.class);
        assertEquals(ApplicationStatus.APPLIED, updated.status());
        assertEquals("Applied via referral", updated.notes());
        assertEquals("Acme Corp", updated.company()); // untouched fields preserved

        client.toBlocking().exchange(
                HttpRequest.DELETE("/applications/" + created.id()).bearerAuth(token));

        var ex = assertThrows(HttpClientResponseException.class, () ->
                client.toBlocking().exchange(
                        HttpRequest.GET("/applications/" + created.id()).bearerAuth(token)));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
    }

    @Test
    void eachUserOnlySeesTheirOwnApplications() {
        String userAToken = registerAndLogin();
        String userBToken = registerAndLogin();

        client.toBlocking().exchange(HttpRequest.POST("/applications",
                new NewApplicationRequest("User A Co", "Role A", null, null)).bearerAuth(userAToken));
        client.toBlocking().exchange(HttpRequest.POST("/applications",
                new NewApplicationRequest("User B Co", "Role B", null, null)).bearerAuth(userBToken));

        JobApplication[] userAApps = client.toBlocking().retrieve(
                HttpRequest.GET("/applications").bearerAuth(userAToken), JobApplication[].class);
        JobApplication[] userBApps = client.toBlocking().retrieve(
                HttpRequest.GET("/applications").bearerAuth(userBToken), JobApplication[].class);

        assertTrue(Arrays.stream(userAApps).allMatch(a -> a.company().equals("User A Co")));
        assertTrue(Arrays.stream(userBApps).allMatch(a -> a.company().equals("User B Co")));
    }

    @Test
    void cannotAccessAnotherUsersApplicationById() {
        String userAToken = registerAndLogin();
        String userBToken = registerAndLogin();

        JobApplication appA = client.toBlocking().retrieve(
                HttpRequest.POST("/applications",
                                new NewApplicationRequest("Secret Co", "Secret Role", null, null))
                        .bearerAuth(userAToken),
                JobApplication.class);

        var ex = assertThrows(HttpClientResponseException.class, () ->
                client.toBlocking().exchange(
                        HttpRequest.GET("/applications/" + appA.id()).bearerAuth(userBToken)));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
    }

    @Test
    void blankCompanyIsRejected() {
        String token = registerAndLogin();
        var ex = assertThrows(HttpClientResponseException.class, () ->
                client.toBlocking().exchange(
                        HttpRequest.POST("/applications", new NewApplicationRequest("", "Role", null, null))
                                .bearerAuth(token)));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }
}

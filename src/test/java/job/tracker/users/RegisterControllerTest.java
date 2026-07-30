package job.tracker.users;

import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.client.HttpClient;
import io.micronaut.http.client.annotation.Client;
import io.micronaut.http.client.exceptions.HttpClientResponseException;
import io.micronaut.security.authentication.UsernamePasswordCredentials;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@MicronautTest
class RegisterControllerTest {

    @Inject
    @Client("/")
    HttpClient client;

    @Test
    void registeringTheSameEmailTwiceConflicts() {
        String email = "dup-test-" + UUID.randomUUID() + "@example.com";
        RegisterRequest request = new RegisterRequest(email, "correct horse battery staple");

        client.toBlocking().exchange(HttpRequest.POST("/register", request));

        var ex = assertThrows(HttpClientResponseException.class, () ->
                client.toBlocking().exchange(HttpRequest.POST("/register", request)));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    @Test
    void loginWithWrongPasswordIsRejected() {
        String email = "wrongpass-test-" + UUID.randomUUID() + "@example.com";
        client.toBlocking().exchange(
                HttpRequest.POST("/register", new RegisterRequest(email, "correct horse battery staple")));

        var ex = assertThrows(HttpClientResponseException.class, () ->
                client.toBlocking().exchange(
                        HttpRequest.POST("/login", new UsernamePasswordCredentials(email, "wrong password"))));
        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatus());
    }
}

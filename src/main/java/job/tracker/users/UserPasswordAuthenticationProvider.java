package job.tracker.users;

import io.micronaut.core.annotation.Nullable;
import io.micronaut.http.HttpRequest;
import io.micronaut.security.authentication.AuthenticationRequest;
import io.micronaut.security.authentication.AuthenticationResponse;
import io.micronaut.security.authentication.provider.HttpRequestAuthenticationProvider;
import jakarta.inject.Singleton;

// Backs the built-in POST /login endpoint that micronaut-security-jwt exposes
// once an AuthenticationProvider bean exists — no controller needed for /login.
@Singleton
public class UserPasswordAuthenticationProvider implements HttpRequestAuthenticationProvider<Object> {

    private final UserRepository userRepository;
    private final PasswordHasher passwordHasher;

    public UserPasswordAuthenticationProvider(UserRepository userRepository, PasswordHasher passwordHasher) {
        this.userRepository = userRepository;
        this.passwordHasher = passwordHasher;
    }

    @Override
    public AuthenticationResponse authenticate(
            @Nullable HttpRequest<Object> requestContext,
            AuthenticationRequest<String, String> authenticationRequest) {

        String email = authenticationRequest.getIdentity().toString().toLowerCase();
        String rawPassword = authenticationRequest.getSecret();

        return userRepository.findByEmail(email)
                .filter(user -> passwordHasher.matches(rawPassword, user.passwordHash()))
                .<AuthenticationResponse>map(user -> AuthenticationResponse.success(user.email()))
                .orElseGet(() -> AuthenticationResponse.failure("Invalid email or password"));
    }
}

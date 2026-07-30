package job.tracker.users;

import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.annotation.Body;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Post;
import io.micronaut.http.annotation.Status;
import io.micronaut.security.annotation.Secured;
import io.micronaut.security.rules.SecurityRule;
import io.micronaut.serde.annotation.Serdeable;
import jakarta.validation.Valid;

@Controller("/register")
@Secured(SecurityRule.IS_ANONYMOUS)
public class RegisterController {

    private final UserRepository userRepository;
    private final PasswordHasher passwordHasher;

    public RegisterController(UserRepository userRepository, PasswordHasher passwordHasher) {
        this.userRepository = userRepository;
        this.passwordHasher = passwordHasher;
    }

    @Post
    @Status(HttpStatus.CREATED)
    public HttpResponse<?> register(@Body @Valid RegisterRequest request) {
        String email = request.email().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            return HttpResponse.status(HttpStatus.CONFLICT, "An account with that email already exists");
        }
        String hashed = passwordHasher.encode(request.password());
        AppUser saved = userRepository.save(AppUser.newUser(email, hashed));
        return HttpResponse.created(new NewUserResponse(saved.id(), saved.email()));
    }

    @Serdeable
    record NewUserResponse(Long id, String email) {
    }
}

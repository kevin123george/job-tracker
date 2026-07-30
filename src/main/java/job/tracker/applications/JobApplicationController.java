package job.tracker.applications;

import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.annotation.*;
import io.micronaut.security.annotation.Secured;
import io.micronaut.security.authentication.Authentication;
import io.micronaut.security.rules.SecurityRule;
import jakarta.validation.Valid;
import job.tracker.users.UserRepository;

import java.util.List;

@Controller("/applications")
@Secured(SecurityRule.IS_AUTHENTICATED)
public class JobApplicationController {

    private final JobApplicationRepository applicationRepository;
    private final UserRepository userRepository;
    private final JobDescriptionAnalyzer analyzer;

    public JobApplicationController(
            JobApplicationRepository applicationRepository,
            UserRepository userRepository,
            JobDescriptionAnalyzer analyzer) {
        this.applicationRepository = applicationRepository;
        this.userRepository = userRepository;
        this.analyzer = analyzer;
    }

    private Long currentUserId(Authentication authentication) {
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new IllegalStateException("Authenticated user no longer exists"))
                .id();
    }

    @Get
    public List<JobApplication> list(Authentication authentication) {
        return applicationRepository.findByUserIdOrderByCreatedAtDesc(currentUserId(authentication));
    }

    @Get("/{id}")
    public HttpResponse<JobApplication> get(Long id, Authentication authentication) {
        return applicationRepository.findByIdAndUserId(id, currentUserId(authentication))
                .map(HttpResponse::ok)
                .orElseGet(HttpResponse::notFound);
    }

    @Post
    @Status(HttpStatus.CREATED)
    public JobApplication create(@Body @Valid NewApplicationRequest request, Authentication authentication) {
        return applicationRepository.save(JobApplication.newApplication(
                currentUserId(authentication), request.company(), request.roleTitle(),
                request.jobUrl(), request.jobDescription()));
    }

    @Patch("/{id}")
    public HttpResponse<JobApplication> update(Long id, @Body UpdateApplicationRequest request,
                                                Authentication authentication) {
        Long userId = currentUserId(authentication);
        return applicationRepository.findByIdAndUserId(id, userId)
                .map(existing -> applicationRepository.update(new JobApplication(
                        existing.id(),
                        existing.userId(),
                        request.company() != null ? request.company() : existing.company(),
                        request.roleTitle() != null ? request.roleTitle() : existing.roleTitle(),
                        request.jobUrl() != null ? request.jobUrl() : existing.jobUrl(),
                        request.jobDescription() != null ? request.jobDescription() : existing.jobDescription(),
                        request.status() != null ? request.status() : existing.status(),
                        request.appliedDate() != null ? request.appliedDate() : existing.appliedDate(),
                        request.notes() != null ? request.notes() : existing.notes(),
                        existing.aiSummary(),
                        existing.aiKeySkills(),
                        existing.createdAt(),
                        existing.updatedAt())))
                .map(HttpResponse::ok)
                .orElseGet(HttpResponse::notFound);
    }

    @Post("/{id}/analyze")
    public HttpResponse<JobApplication> analyze(Long id, Authentication authentication) {
        Long userId = currentUserId(authentication);
        return applicationRepository.findByIdAndUserId(id, userId)
                .map(existing -> {
                    if (existing.jobDescription() == null || existing.jobDescription().isBlank()) {
                        return HttpResponse.<JobApplication>status(HttpStatus.BAD_REQUEST);
                    }
                    JobDescriptionAnalyzer.Result result = analyzer.analyze(existing.jobDescription());
                    JobApplication updated = applicationRepository.update(new JobApplication(
                            existing.id(), existing.userId(), existing.company(), existing.roleTitle(),
                            existing.jobUrl(), existing.jobDescription(), existing.status(),
                            existing.appliedDate(), existing.notes(),
                            result.summary(), String.join(", ", result.keySkills()),
                            existing.createdAt(), existing.updatedAt()));
                    return HttpResponse.ok(updated);
                })
                .orElseGet(HttpResponse::notFound);
    }

    @Delete("/{id}")
    public HttpResponse<Void> delete(Long id, Authentication authentication) {
        Long userId = currentUserId(authentication);
        if (applicationRepository.findByIdAndUserId(id, userId).isEmpty()) {
            return HttpResponse.notFound();
        }
        applicationRepository.deleteByIdAndUserId(id, userId);
        return HttpResponse.noContent();
    }
}

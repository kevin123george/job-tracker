package job.tracker.applications;

import io.micronaut.core.annotation.Nullable;
import io.micronaut.serde.annotation.Serdeable;
import jakarta.validation.constraints.NotBlank;

@Serdeable
public record NewApplicationRequest(
        @NotBlank String company,
        @NotBlank String roleTitle,
        @Nullable String jobUrl,
        @Nullable String jobDescription
) {
}

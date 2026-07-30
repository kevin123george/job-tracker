package job.tracker.applications;

import io.micronaut.core.annotation.Nullable;
import io.micronaut.serde.annotation.Serdeable;

import java.time.LocalDate;

// Every field is nullable and treated as "leave unchanged" when absent —
// a simple merge-style partial update, not a strict PATCH per RFC 7396.
@Serdeable
public record UpdateApplicationRequest(
        @Nullable String company,
        @Nullable String roleTitle,
        @Nullable String jobUrl,
        @Nullable String jobDescription,
        @Nullable ApplicationStatus status,
        @Nullable LocalDate appliedDate,
        @Nullable String notes
) {
}

package job.tracker.applications;

import io.micronaut.core.annotation.Nullable;
import io.micronaut.data.annotation.DateCreated;
import io.micronaut.data.annotation.DateUpdated;
import io.micronaut.data.annotation.GeneratedValue;
import io.micronaut.data.annotation.Id;
import io.micronaut.data.annotation.MappedEntity;
import io.micronaut.data.annotation.MappedProperty;
import io.micronaut.serde.annotation.Serdeable;

import java.time.Instant;
import java.time.LocalDate;

// Non-primitive fields are treated as NOT NULL by Micronaut Data's introspection
// unless explicitly marked @Nullable — miss one that's genuinely nullable in the
// schema and every read of an existing null row 500s ("Null value read for
// non-null constructor argument"), even though the column allows NULL just fine.
@MappedEntity("job_applications")
@Serdeable
public record JobApplication(
        @Id @GeneratedValue Long id,
        Long userId,
        String company,
        String roleTitle,
        @Nullable String jobUrl,
        @Nullable String jobDescription,
        ApplicationStatus status,
        @Nullable LocalDate appliedDate,
        @Nullable String notes,
        @Nullable String aiSummary,
        @Nullable @MappedProperty("ai_key_skills") String aiKeySkills,
        @DateCreated Instant createdAt,
        @DateUpdated Instant updatedAt
) {
    public static JobApplication newApplication(Long userId, String company, String roleTitle, String jobUrl,
                                                 String jobDescription) {
        return new JobApplication(null, userId, company, roleTitle, jobUrl, jobDescription,
                ApplicationStatus.SAVED, null, null, null, null, null, null);
    }
}

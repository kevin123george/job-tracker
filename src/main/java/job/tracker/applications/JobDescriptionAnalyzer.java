package job.tracker.applications;

import io.micronaut.context.annotation.Value;
import io.micronaut.serde.ObjectMapper;
import jakarta.inject.Singleton;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

// Talks to a local Ollama instance — nothing about a job posting ever leaves
// this machine. Uses the JDK's own HttpClient rather than Micronaut's, since
// this is a single blocking call with no need for the DI/reactive machinery.
@Singleton
public class JobDescriptionAnalyzer {

    private final String ollamaUrl;
    private final String model;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    public JobDescriptionAnalyzer(
            @Value("${ollama.url}") String ollamaUrl,
            @Value("${ollama.model}") String model,
            ObjectMapper objectMapper) {
        this.ollamaUrl = ollamaUrl;
        this.model = model;
        this.objectMapper = objectMapper;
    }

    public record Result(String summary, List<String> keySkills) {
    }

    public Result analyze(String jobDescription) {
        String prompt = """
                You are analyzing a job posting. Return ONLY valid JSON, no markdown formatting,
                no commentary, matching exactly this shape:
                {"summary": "...", "keySkills": ["skill1", "skill2"]}

                "summary" MUST be written in YOUR OWN WORDS, at most 2 sentences, stating the role
                and seniority and what the person would actually do day to day. Do not copy any
                sentence from the posting verbatim — paraphrase it. For example, given a posting
                about a senior backend role using Java and Postgres, a good summary is: "A senior
                backend engineering role building Java services on Postgres, working closely with
                product to ship scalable APIs." A bad summary just repeats the posting's own sentences.

                "keySkills" lists at most 8 of the most important skills/requirements, ordered by importance.

                JOB POSTING:
                %s
                """.formatted(jobDescription);

        try {
            String requestBody = objectMapper.writeValueAsString(Map.of(
                    "model", model,
                    "prompt", prompt,
                    "format", "json",
                    "stream", false));

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(ollamaUrl + "/api/generate"))
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(60))
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new IllegalStateException(
                        "Local model server returned " + response.statusCode() + " — is Ollama running?");
            }

            @SuppressWarnings("unchecked")
            Map<String, Object> ollamaResponse = objectMapper.readValue(response.body(), Map.class);
            String rawJson = String.valueOf(ollamaResponse.get("response"));

            @SuppressWarnings("unchecked")
            Map<String, Object> parsed = objectMapper.readValue(rawJson, Map.class);
            String summary = String.valueOf(parsed.getOrDefault("summary", ""));
            @SuppressWarnings("unchecked")
            List<String> keySkills = (List<String>) parsed.getOrDefault("keySkills", List.of());

            return new Result(summary, keySkills);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to analyze job description: " + e.getMessage(), e);
        }
    }
}

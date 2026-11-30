package com.athletiq.service;

import com.athletiq.exception.ApiException;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.List;
import java.util.Map;

@Service
public class AiClientService {

    private final RestClient restClient;

    public AiClientService(
            RestClient.Builder builder,
            @Value("${athletiq.ai-service.base-url}") String aiBaseUrl,
            @Value("${athletiq.ai-service.shared-secret:}") String sharedSecret
    ) {
        RestClient.Builder configured = builder.baseUrl(aiBaseUrl);
        if (sharedSecret != null && !sharedSecret.isBlank()) {
            configured.defaultHeader("X-Internal-Secret", sharedSecret.trim());
        }
        this.restClient = configured.build();
    }

    public JsonNode health() {
        return restClient.get()
                .uri("/api/v1/health")
                .retrieve()
                .body(JsonNode.class);
    }

    public JsonNode precheckCamera(String videoPath) {
        return precheckCamera(videoPath, false);
    }

    public JsonNode precheckCamera(String videoSource, boolean isUrl) {
        Map<String, Object> payload = isUrl
                ? Map.of("video_url", videoSource, "sample_frames", 10)
                : Map.of("video_path", videoSource, "sample_frames", 10);
        try {
            return restClient.post()
                    .uri("/api/v1/camera/precheck")
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .body(JsonNode.class);
        } catch (RestClientResponseException ex) {
            throw new ApiException(502, "AI service camera precheck failed (" + ex.getStatusCode() + "): " + ex.getResponseBodyAsString());
        } catch (Exception ex) {
            throw new ApiException(502, "AI service camera precheck unavailable or failed: " + ex.getMessage());
        }
    }

    public JsonNode analyzeVideo(Map<String, Object> payload) {
        try {
            JsonNode body = restClient.post()
                    .uri("/api/v1/analyze")
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .body(JsonNode.class);
            if (body == null) {
                throw new ApiException(502, "AI service returned an empty analysis payload.");
            }
            return body;
        } catch (RestClientResponseException ex) {
            throw new ApiException(502, "AI service /api/v1/analyze returned HTTP " + ex.getStatusCode() + ": " + ex.getResponseBodyAsString());
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ApiException(502, "AI service /api/v1/analyze failed: " + ex.getMessage());
        }
    }

    public JsonNode compareSessions(Map<String, Object> payload) {
        return restClient.post()
                .uri("/api/v1/compare")
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .body(JsonNode.class);
    }

    public JsonNode computeMovementDna(List<Map<String, Object>> sessions) {
        return restClient.post()
                .uri("/api/v1/movement-dna")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("sessions", sessions))
                .retrieve()
                .body(JsonNode.class);
    }

    public JsonNode queryCompanion(Map<String, Object> payload) {
        return restClient.post()
                .uri("/api/v1/assistant/query")
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .body(JsonNode.class);
    }

    public JsonNode runBenchmark(List<String> videoPaths) {
        return restClient.post()
                .uri("/api/v1/evaluate/benchmark")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("video_paths", videoPaths))
                .retrieve()
                .body(JsonNode.class);
    }

    public JsonNode assessRecovery(List<Map<String, Object>> latestMetrics, List<Map<String, Object>> loadLogs) {
        return restClient.post()
                .uri("/api/v1/recovery/assess")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("latest_metrics", latestMetrics, "load_logs", loadLogs))
                .retrieve()
                .body(JsonNode.class);
    }
}

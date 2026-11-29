package com.athletiq;

import com.athletiq.entity.*;
import com.athletiq.repository.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AthletiqIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private AthleteProfileRepository athleteRepo;
    @Autowired private VideoRepository videoRepo;
    @Autowired private ActivityRepository activityRepo;
    @Autowired private AnalysisRepository analysisRepo;
    @Autowired private PerformanceMetricRepository metricRepo;
    @Autowired private RecommendationRepository recRepo;
    @Autowired private PoseMeasurementRepository poseRepo;
    @Autowired private MovementEventRepository eventRepo;

    private String login(String email, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "password", password))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("token").asText();
    }

    @Test
    void testAuthRbacOwnershipAndFullV2Workflow() throws Exception {
        // 1. Demo accounts login
        String athleteToken = login("athlete@athletiq.ai", "Athlete@123");
        String coachToken = login("coach@athletiq.ai", "Coach@123");
        String adminToken = login("admin@athletiq.ai", "Admin@123");

        // 2. Register second athlete & duplicate email check
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Rohan Verma",
                                "email", "rohan@athletiq.ai",
                                "password", "Secret@123",
                                "role", "ATHLETE"
                        ))))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Dup User",
                                "email", "rohan@athletiq.ai",
                                "password", "Secret@123",
                                "role", "ATHLETE"
                        ))))
                .andExpect(status().isConflict());

        String rohanToken = login("rohan@athletiq.ai", "Secret@123");
        AthleteProfile aarav = athleteRepo.findByUser_Email("athlete@athletiq.ai").orElseThrow();

        // 3. RBAC & Ownership checks
        mockMvc.perform(get("/api/admin/users").header("Authorization", "Bearer " + athleteToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/movement-dna?athleteId=" + aarav.getAthleteId())
                        .header("Authorization", "Bearer " + rohanToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/coach/athletes").header("Authorization", "Bearer " + athleteToken))
                .andExpect(status().isForbidden());

        // 4. Invalid video extension rejected + missing consent rejected
        MockMultipartFile badFile = new MockMultipartFile("file", "notes.txt", "text/plain", "hello".getBytes());
        mockMvc.perform(multipart("/api/videos/upload")
                        .file(badFile)
                        .param("consentAccepted", "true")
                        .header("Authorization", "Bearer " + athleteToken))
                .andExpect(status().isBadRequest());

        MockMultipartFile mp4WithoutConsent = new MockMultipartFile("file", "clip.mp4", "video/mp4", new byte[]{0, 0, 0, 24});
        mockMvc.perform(multipart("/api/videos/upload")
                        .file(mp4WithoutConsent)
                        .param("consentAccepted", "false")
                        .header("Authorization", "Bearer " + athleteToken))
                .andExpect(status().isBadRequest());

        // 5. Seed two completed cricket batting analyses for Aarav to test full v2.0 longitudinal flows
        Activity cricketBatting = activityRepo.findById(1L).orElseThrow();
        Analysis baseline = createCompletedSession(aarav, cricketBatting, "baseline.mp4", "SIDE_ON", 22.4, 0.19);
        Analysis followup = createCompletedSession(aarav, cricketBatting, "followup.mp4", "SIDE_ON", 13.1, 0.11);

        // 6. Verify Movement DNA & Consistency Index
        MvcResult dnaRes = mockMvc.perform(get("/api/movement-dna").header("Authorization", "Bearer " + athleteToken))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode dnaJson = objectMapper.readTree(dnaRes.getResponse().getContentAsString());
        assertThat(dnaJson.get("completedSessionCount").asInt()).isGreaterThanOrEqualTo(2);
        assertThat(dnaJson.get("signature").get("knee_angle_variation").get("latestValue").asDouble()).isEqualTo(13.1);

        // 7. AI Performance Replay & Confidence Map
        mockMvc.perform(get("/api/analysis/" + baseline.getAnalysisId() + "/replay")
                        .header("Authorization", "Bearer " + athleteToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.frames[0].jointAngles.left_knee_angle").exists());

        // 8. Change Lab Experiment workflow: Create -> Log Drill -> Evaluate Follow-up
        MvcResult expRes = mockMvc.perform(post("/api/change-lab/experiments")
                        .header("Authorization", "Bearer " + athleteToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "baselineAnalysisId", baseline.getAnalysisId(),
                                "focusAreaKey", "knee_angle_variation",
                                "title", "Front Knee Stability Trial",
                                "targetDurationDays", 14
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long expId = objectMapper.readTree(expRes.getResponse().getContentAsString()).get("experimentId").asLong();

        mockMvc.perform(post("/api/practice/log")
                        .header("Authorization", "Bearer " + athleteToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "drillId", 3,
                                "experimentId", expId,
                                "completedSets", 4,
                                "completedReps", 10,
                                "durationMinutes", 15,
                                "notes", "Felt steadier at impact."
                        ))))
                .andExpect(status().isCreated());

        MvcResult evalRes = mockMvc.perform(post("/api/change-lab/experiments/" + expId + "/evaluate")
                        .header("Authorization", "Bearer " + athleteToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "followupAnalysisId", followup.getAnalysisId()
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode evalJson = objectMapper.readTree(evalRes.getResponse().getContentAsString());
        assertThat(evalJson.get("result").get("outcome").asText()).isEqualTo("MEASURABLE_CHANGE_OBSERVED");

        // 9. Coach Verification & Feedback (assigned coach succeeds)
        List<Recommendation> recs = recRepo.findByAnalysis_AnalysisId(baseline.getAnalysisId());
        mockMvc.perform(post("/api/coach/verifications")
                        .header("Authorization", "Bearer " + coachToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "analysisId", baseline.getAnalysisId(),
                                "recommendationId", recs.get(0).getRecommendationId(),
                                "decision", "CONFIRMED",
                                "explanation", "Confirmed knee oscillation on front-foot plant."
                        ))))
                .andExpect(status().isCreated());

        // 10. Grounded Companion, Growth Timeline, PDF Report, Admin Monitoring
        mockMvc.perform(post("/api/companion/ask")
                        .header("Authorization", "Bearer " + athleteToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("question", "Did my latest practice experiment show a measurable change?"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").isNotEmpty());

        mockMvc.perform(get("/api/timeline").header("Authorization", "Bearer " + athleteToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].eventType").isNotEmpty());

        MvcResult pdfRes = mockMvc.perform(get("/api/reports/" + followup.getAnalysisId() + "/download")
                        .header("Authorization", "Bearer " + athleteToken))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(pdfRes.getResponse().getContentAsByteArray()).startsWith("%PDF".getBytes());

        mockMvc.perform(get("/api/admin/monitoring").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completedAnalyses").value(2));

        // 11. Recovery & Strain Indicators Check-In
        mockMvc.perform(post("/api/recovery/check-in")
                        .header("Authorization", "Bearer " + athleteToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "rpeScore", 7,
                                "durationMinutes", 60,
                                "sorenessLevel", 3,
                                "fatigueLevel", 3,
                                "sleepHours", 7.5,
                                "notes", "Net batting session"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.overallStrainLevel").isNotEmpty())
                .andExpect(jsonPath("$.recoveryGuidance").isArray());
    }

    private Analysis createCompletedSession(
            AthleteProfile athlete,
            Activity activity,
            String fileName,
            String cameraAngle,
            double kneeVar,
            double headVar
    ) {
        Video v = new Video();
        v.setAthlete(athlete);
        v.setFileName(fileName);
        v.setFilePath("./target/test-storage/videos/" + fileName);
        v.setFileSize(102400L);
        v.setResolutionWidth(1280);
        v.setResolutionHeight(720);
        v.setFps(BigDecimal.valueOf(30.0));
        v.setDuration(BigDecimal.valueOf(3.0));
        v.setOrientation("LANDSCAPE");
        v.setCameraAngle(cameraAngle);
        v.setUploadStatus("UPLOADED");
        v = videoRepo.save(v);

        Analysis a = new Analysis();
        a.setVideo(v);
        a.setActivity(activity);
        a.setStatus("COMPLETED");
        a.setProgressPercent(100);
        a.setCompletedAt(LocalDateTime.now());
        a.setProcessingTimeMs(450L);
        a.setOverallConfidence(BigDecimal.valueOf(0.89));
        a.setSummary("Completed test cricket batting analysis for " + fileName);
        a.setLimitationsText("Single-camera 2D proxy disclosure.");
        a = analysisRepo.save(a);

        saveMetric(a, "front_knee_angle", "Front Knee Mean Angle", 142.5, "degrees", 0.91);
        saveMetric(a, "knee_angle_variation", "Knee Angle Variation (SD)", kneeVar, "degrees", 0.90);
        saveMetric(a, "head_position_variation", "Head Position Variation", headVar, "torso_ratio", 0.88);

        Recommendation rec = new Recommendation();
        rec.setAnalysis(a);
        rec.setObservationKey("knee_angle_variation_eval");
        rec.setMetricName("knee_angle_variation");
        rec.setObservedResult("Knee Angle Variation measured " + kneeVar + " degrees.");
        rec.setRuleReference("CB_RULE_02");
        rec.setRecommendationText("Use pause-at-impact drills.");
        rec.setCategory(kneeVar > 16.0 ? "FOCUS_OPPORTUNITY" : "WITHIN_REFERENCE");
        rec.setConfidence(BigDecimal.valueOf(0.90));
        rec.setIsConfirmed(true);
        rec.setFocusAreaKey("knee_angle_variation");
        recRepo.save(rec);

        saveLandmark(a, 0, "left_hip", 0.48f, 0.50f, 0.92f, "HIGH");
        saveLandmark(a, 0, "left_knee", 0.52f, 0.70f, 0.90f, "HIGH");
        saveLandmark(a, 0, "left_ankle", 0.50f, 0.90f, 0.89f, "HIGH");

        MovementEvent ev = new MovementEvent();
        ev.setAnalysis(a);
        ev.setEventType("STANCE_SET");
        ev.setLabel("Initial Stance");
        ev.setFrameNumber(0);
        ev.setTimestampSec(BigDecimal.ZERO);
        ev.setDescription("Opening stance frame.");
        eventRepo.save(ev);

        return a;
    }

    private void saveMetric(Analysis a, String key, String label, double val, String unit, double conf) {
        PerformanceMetric m = new PerformanceMetric();
        m.setAnalysis(a);
        m.setMetricName(key);
        m.setMetricLabel(label);
        m.setMetricValue(BigDecimal.valueOf(val));
        m.setUnit(unit);
        m.setConfidence(BigDecimal.valueOf(conf));
        m.setSampleSize(15);
        m.setIsReliable(true);
        metricRepo.save(m);
    }

    private void saveLandmark(Analysis a, int frame, String name, float x, float y, float vis, String tier) {
        PoseMeasurement pm = new PoseMeasurement();
        pm.setAnalysis(a);
        pm.setFrameNumber(frame);
        pm.setTimestampSec(BigDecimal.ZERO);
        pm.setLandmarkName(name);
        pm.setXCoordinate(x);
        pm.setYCoordinate(y);
        pm.setVisibility(vis);
        pm.setReliabilityTier(tier);
        poseRepo.save(pm);
    }
}

package com.athletiq.service;

import com.athletiq.entity.*;
import com.athletiq.repository.*;
import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.util.List;

@Service
public class ReportService {

    private final AnalysisService analysisService;
    private final PerformanceMetricRepository metricRepository;
    private final RecommendationRepository recommendationRepository;
    private final CoachVerificationRepository verificationRepository;
    private final CoachFeedbackRepository feedbackRepository;
    private final StorageService storageService;
    private final VideoRepository videoRepository;

    public ReportService(
            AnalysisService analysisService,
            PerformanceMetricRepository metricRepository,
            RecommendationRepository recommendationRepository,
            CoachVerificationRepository verificationRepository,
            CoachFeedbackRepository feedbackRepository,
            StorageService storageService,
            VideoRepository videoRepository
    ) {
        this.analysisService = analysisService;
        this.metricRepository = metricRepository;
        this.recommendationRepository = recommendationRepository;
        this.verificationRepository = verificationRepository;
        this.feedbackRepository = feedbackRepository;
        this.storageService = storageService;
        this.videoRepository = videoRepository;
    }

    @Transactional
    public byte[] generateAnalysisPdf(Long analysisId) {
        Analysis a = analysisService.getAuthorizedAnalysis(analysisId);
        Video video = a.getVideo();
        if (storageService.isStoredInS3(video) && video.getReportObjectKey() != null && !video.getReportObjectKey().isBlank()) {
            var cached = storageService.getBytes(video.getReportObjectKey());
            if (cached.isPresent()) {
                return cached.get();
            }
        }
        AthleteProfile athlete = video.getAthlete();
        List<PerformanceMetric> metrics = metricRepository.findByAnalysis_AnalysisId(analysisId);
        List<Recommendation> observations = recommendationRepository.findByAnalysis_AnalysisId(analysisId);
        List<CoachVerification> verifications = verificationRepository.findByAnalysis_AnalysisIdOrderByVerifiedAtDesc(analysisId);
        List<CoachFeedback> feedbacks = feedbackRepository.findByAnalysis_AnalysisIdOrderByCreatedAtDesc(analysisId);

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(doc, baos);
            doc.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, new Color(15, 23, 42));
            Font subFont = FontFactory.getFont(FontFactory.HELVETICA, 10, new Color(71, 85, 105));
            Font h2Font = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 13, new Color(14, 116, 144));
            Font bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.BLACK);
            Font boldFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.BLACK);

            doc.add(new Paragraph("ATHLETIQ AI — Performance Analysis Report", titleFont));
            doc.add(new Paragraph("Analyze Your Movement. Understand Your Game. Engineer Your Improvement.", subFont));
            doc.add(Chunk.NEWLINE);

            doc.add(new Paragraph("Session Details", h2Font));
            doc.add(new Paragraph("Athlete: " + athlete.getUser().getFullName() + " (" + athlete.getDominantHand() + "-handed)", bodyFont));
            doc.add(new Paragraph("Sport / Activity: " + a.getActivity().getSport().getSportName() + " — " + a.getActivity().getActivityName(), bodyFont));
            doc.add(new Paragraph("Analysis ID: #" + a.getAnalysisId() + " | Status: " + a.getStatus() + " | Date: " + a.getCreatedAt(), bodyFont));
            doc.add(new Paragraph("Summary: " + (a.getSummary() != null ? a.getSummary() : "N/A"), bodyFont));
            doc.add(Chunk.NEWLINE);

            doc.add(new Paragraph("Movement Measurements (2D Video Proxies)", h2Font));
            PdfPTable table = new PdfPTable(4);
            table.setWidthPercentage(100);
            table.setSpacingBefore(6);
            for (String hdr : List.of("Measurement", "Value", "Confidence", "Reliable")) {
                PdfPCell cell = new PdfPCell(new Phrase(hdr, boldFont));
                cell.setBackgroundColor(new Color(226, 232, 240));
                cell.setPadding(5);
                table.addCell(cell);
            }
            for (PerformanceMetric m : metrics) {
                table.addCell(new Phrase(m.getMetricLabel(), bodyFont));
                table.addCell(new Phrase(m.getMetricValue() != null ? m.getMetricValue() + " " + m.getUnit() : "Not Available", bodyFont));
                table.addCell(new Phrase(m.getConfidence() != null ? Math.round(m.getConfidence().doubleValue() * 100) + "%" : "N/A", bodyFont));
                table.addCell(new Phrase(Boolean.TRUE.equals(m.getIsReliable()) ? "Yes (n=" + m.getSampleSize() + ")" : "Low visibility", bodyFont));
            }
            doc.add(table);
            doc.add(Chunk.NEWLINE);

            doc.add(new Paragraph("Observations & Supported Guidance", h2Font));
            for (Recommendation r : observations) {
                doc.add(new Paragraph("• [" + r.getCategory() + "] " + r.getObservedResult(), boldFont));
                doc.add(new Paragraph("   Rule: " + r.getRuleReference(), subFont));
                doc.add(new Paragraph("   Guidance: " + r.getRecommendationText(), bodyFont));
            }
            doc.add(Chunk.NEWLINE);

            if (!verifications.isEmpty() || !feedbacks.isEmpty()) {
                doc.add(new Paragraph("Coach Verification & Contextual Feedback", h2Font));
                for (CoachVerification cv : verifications) {
                    doc.add(new Paragraph("• [" + cv.getDecision() + "] by " + cv.getCoach().getUser().getFullName() + ": " + cv.getExplanation(), bodyFont));
                }
                for (CoachFeedback fb : feedbacks) {
                    doc.add(new Paragraph("• Feedback from " + fb.getCoach().getUser().getFullName() + ": " + fb.getFeedbackText(), bodyFont));
                }
                doc.add(Chunk.NEWLINE);
            }

            doc.add(new Paragraph("AI Limitations & Scientific Disclosures", h2Font));
            String lims = a.getLimitationsText() != null ? a.getLimitationsText()
                    : "Single-camera 2D pose estimation cannot measure true 3D biomechanics. Not medical advice.";
            for (String line : lims.split("\n")) {
                doc.add(new Paragraph("• " + line, subFont));
            }

            doc.close();
            byte[] pdfBytes = baos.toByteArray();
            if (storageService.isStoredInS3(video)) {
                try {
                    String reportKey = "reports/analysis_" + analysisId + "_" + video.getVideoId() + ".pdf";
                    storageService.putBytes(reportKey, pdfBytes, "application/pdf");
                    video.setReportObjectKey(reportKey);
                    videoRepository.save(video);
                } catch (Exception ignored) {
                    // Return freshly generated PDF even if archive upload is temporarily unavailable
                }
            }
            return pdfBytes;
        } catch (Exception ex) {
            throw new RuntimeException("Failed to generate PDF report", ex);
        }
    }
}

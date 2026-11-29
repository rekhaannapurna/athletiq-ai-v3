package com.athletiq.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "athlete_drill_progress")
public class AthleteDrillProgress {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "progress_id")
    private Long progressId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "athlete_id", nullable = false)
    private AthleteProfile athlete;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "experiment_id")
    private PracticeExperiment experiment;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "drill_id", nullable = false)
    private PracticeDrill drill;

    @Column(name = "practice_date", nullable = false)
    private LocalDate practiceDate;

    @Column(name = "completed_sets", nullable = false)
    private Integer completedSets;

    @Column(name = "completed_reps", nullable = false)
    private Integer completedReps;

    @Column(name = "duration_minutes", nullable = false)
    private Integer durationMinutes;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    @Column(name = "completed", nullable = false)
    private Boolean completed = true;

    @Column(name = "logged_at", nullable = false)
    private LocalDateTime loggedAt;

    @PrePersist
    public void prePersist() {
        if (loggedAt == null) loggedAt = LocalDateTime.now();
        if (practiceDate == null) practiceDate = LocalDate.now();
        if (completed == null) completed = true;
    }

    public Long getProgressId() { return progressId; }
    public void setProgressId(Long progressId) { this.progressId = progressId; }
    public AthleteProfile getAthlete() { return athlete; }
    public void setAthlete(AthleteProfile athlete) { this.athlete = athlete; }
    public PracticeExperiment getExperiment() { return experiment; }
    public void setExperiment(PracticeExperiment experiment) { this.experiment = experiment; }
    public PracticeDrill getDrill() { return drill; }
    public void setDrill(PracticeDrill drill) { this.drill = drill; }
    public LocalDate getPracticeDate() { return practiceDate; }
    public void setPracticeDate(LocalDate practiceDate) { this.practiceDate = practiceDate; }
    public Integer getCompletedSets() { return completedSets; }
    public void setCompletedSets(Integer completedSets) { this.completedSets = completedSets; }
    public Integer getCompletedReps() { return completedReps; }
    public void setCompletedReps(Integer completedReps) { this.completedReps = completedReps; }
    public Integer getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(Integer durationMinutes) { this.durationMinutes = durationMinutes; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public Boolean getCompleted() { return completed; }
    public void setCompleted(Boolean completed) { this.completed = completed; }
    public LocalDateTime getLoggedAt() { return loggedAt; }
    public void setLoggedAt(LocalDateTime loggedAt) { this.loggedAt = loggedAt; }
}

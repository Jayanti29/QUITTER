package com.quitter.api.smoking;

import com.quitter.api.user.AppUser;
import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

@Entity
@Table(name = "smoking_logs", indexes = {
    @Index(name = "idx_smoking_logs_user_date", columnList = "user_id,log_date")
})
public class SmokingLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private AppUser user;

    @Column(name = "log_date", nullable = false)
    private LocalDate logDate;

    @Column(nullable = false)
    private LocalTime eventTime = LocalTime.now();

    @Column(nullable = false, length = 64)
    private String timezone = "Asia/Kolkata";

    @Column(nullable = false)
    private boolean smoked;

    @Column(nullable = false)
    private int cigaretteCount;

    @Column(length = 120)
    private String triggerReason;

    @Column(length = 60)
    private String mood;

    @Column(length = 600)
    private String notes;

    // Historical snapshots captured when the entry was created so editing baseline never alters past numbers
    @Column(nullable = false)
    private int baselineCigarettesSnapshot;

    @Column(nullable = false)
    private double pricePerCigaretteSnapshot;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(nullable = false)
    private Instant updatedAt = Instant.now();

    @PreUpdate
    public void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public AppUser getUser() { return user; }
    public void setUser(AppUser user) { this.user = user; }
    public LocalDate getLogDate() { return logDate; }
    public void setLogDate(LocalDate logDate) { this.logDate = logDate; }
    public LocalTime getEventTime() { return eventTime; }
    public void setEventTime(LocalTime eventTime) { this.eventTime = eventTime; }
    public String getTimezone() { return timezone; }
    public void setTimezone(String timezone) { this.timezone = timezone; }
    public boolean isSmoked() { return smoked; }
    public void setSmoked(boolean smoked) { this.smoked = smoked; }
    public int getCigaretteCount() { return cigaretteCount; }
    public void setCigaretteCount(int cigaretteCount) { this.cigaretteCount = cigaretteCount; }
    public String getTriggerReason() { return triggerReason; }
    public void setTriggerReason(String triggerReason) { this.triggerReason = triggerReason; }
    public String getMood() { return mood; }
    public void setMood(String mood) { this.mood = mood; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public int getBaselineCigarettesSnapshot() { return baselineCigarettesSnapshot; }
    public void setBaselineCigarettesSnapshot(int baselineCigarettesSnapshot) { this.baselineCigarettesSnapshot = baselineCigarettesSnapshot; }
    public double getPricePerCigaretteSnapshot() { return pricePerCigaretteSnapshot; }
    public void setPricePerCigaretteSnapshot(double pricePerCigaretteSnapshot) { this.pricePerCigaretteSnapshot = pricePerCigaretteSnapshot; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}

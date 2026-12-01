package com.quitter.api.user;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalTime;

@Entity
@Table(name = "users")
public class AppUser {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 180)
    private String email;

    @Column(nullable = false)
    private String passwordHash;

    @Column(nullable = false, length = 100)
    private String name;

    private Integer age;

    @Column(length = 80)
    private String occupation;

    @Column(length = 40)
    private String dailyRoutine;

    @Column(length = 40)
    private String preferredLanguage = "English";

    private LocalTime wakeUpTime = LocalTime.of(6, 30);

    private LocalTime sleepTime = LocalTime.of(22, 30);

    @Column(length = 500)
    private String personalityTraits;

    @Column(length = 500)
    private String interests;

    @Column(length = 500)
    private String goals;

    @Column(length = 500)
    private String triggers;

    @Column(length = 1200)
    private String aiProfileSummary;

    @Column(length = 40)
    private String latestMood = "Hopeful";

    private boolean onboardingCompleted = false;

    private boolean aiConsentGranted = true;

    private boolean darkModeEnabled = false;

    private boolean localOnlyMode = false;

    @Column(length = 120)
    private String privatePinHash;

    private int longestStreakDays = 0;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(nullable = false)
    private Instant updatedAt = Instant.now();

    @PreUpdate
    public void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Integer getAge() { return age; }
    public void setAge(Integer age) { this.age = age; }
    public String getOccupation() { return occupation; }
    public void setOccupation(String occupation) { this.occupation = occupation; }
    public String getDailyRoutine() { return dailyRoutine; }
    public void setDailyRoutine(String dailyRoutine) { this.dailyRoutine = dailyRoutine; }
    public String getPreferredLanguage() { return preferredLanguage; }
    public void setPreferredLanguage(String preferredLanguage) { this.preferredLanguage = preferredLanguage; }
    public LocalTime getWakeUpTime() { return wakeUpTime; }
    public void setWakeUpTime(LocalTime wakeUpTime) { this.wakeUpTime = wakeUpTime; }
    public LocalTime getSleepTime() { return sleepTime; }
    public void setSleepTime(LocalTime sleepTime) { this.sleepTime = sleepTime; }
    public String getPersonalityTraits() { return personalityTraits; }
    public void setPersonalityTraits(String personalityTraits) { this.personalityTraits = personalityTraits; }
    public String getInterests() { return interests; }
    public void setInterests(String interests) { this.interests = interests; }
    public String getGoals() { return goals; }
    public void setGoals(String goals) { this.goals = goals; }
    public String getTriggers() { return triggers; }
    public void setTriggers(String triggers) { this.triggers = triggers; }
    public String getAiProfileSummary() { return aiProfileSummary; }
    public void setAiProfileSummary(String aiProfileSummary) { this.aiProfileSummary = aiProfileSummary; }
    public String getLatestMood() { return latestMood; }
    public void setLatestMood(String latestMood) { this.latestMood = latestMood; }
    public boolean isOnboardingCompleted() { return onboardingCompleted; }
    public void setOnboardingCompleted(boolean onboardingCompleted) { this.onboardingCompleted = onboardingCompleted; }
    public boolean isAiConsentGranted() { return aiConsentGranted; }
    public void setAiConsentGranted(boolean aiConsentGranted) { this.aiConsentGranted = aiConsentGranted; }
    public boolean isDarkModeEnabled() { return darkModeEnabled; }
    public void setDarkModeEnabled(boolean darkModeEnabled) { this.darkModeEnabled = darkModeEnabled; }
    public boolean isLocalOnlyMode() { return localOnlyMode; }
    public void setLocalOnlyMode(boolean localOnlyMode) { this.localOnlyMode = localOnlyMode; }
    public String getPrivatePinHash() { return privatePinHash; }
    public void setPrivatePinHash(String privatePinHash) { this.privatePinHash = privatePinHash; }
    public int getLongestStreakDays() { return longestStreakDays; }
    public void setLongestStreakDays(int longestStreakDays) { this.longestStreakDays = longestStreakDays; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}

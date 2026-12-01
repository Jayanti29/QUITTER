package com.quitter.api.craving;

import com.quitter.api.user.AppUser;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "cravings")
public class CravingLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private AppUser user;

    @Column(nullable = false)
    private int initialIntensity = 5;

    private Integer postTimerIntensity;

    @Column(length = 120)
    private String triggerType;

    @Column(length = 400)
    private String contextNotes;

    private int timerDurationSeconds = 300;

    @Column(length = 120)
    private String groundingUsed = "4-4-6 Box Breathing";

    @Column(length = 250)
    private String replacementActivity;

    private boolean cravingPassed = false;

    private int roundNumber = 1;

    @Column(nullable = false, updatable = false)
    private Instant occurredAt = Instant.now();

    public Long getId() { return id; }
    public AppUser getUser() { return user; }
    public void setUser(AppUser user) { this.user = user; }
    public int getInitialIntensity() { return initialIntensity; }
    public void setInitialIntensity(int initialIntensity) { this.initialIntensity = initialIntensity; }
    public Integer getPostTimerIntensity() { return postTimerIntensity; }
    public void setPostTimerIntensity(Integer postTimerIntensity) { this.postTimerIntensity = postTimerIntensity; }
    public String getTriggerType() { return triggerType; }
    public void setTriggerType(String triggerType) { this.triggerType = triggerType; }
    public String getContextNotes() { return contextNotes; }
    public void setContextNotes(String contextNotes) { this.contextNotes = contextNotes; }
    public int getTimerDurationSeconds() { return timerDurationSeconds; }
    public void setTimerDurationSeconds(int timerDurationSeconds) { this.timerDurationSeconds = timerDurationSeconds; }
    public String getGroundingUsed() { return groundingUsed; }
    public void setGroundingUsed(String groundingUsed) { this.groundingUsed = groundingUsed; }
    public String getReplacementActivity() { return replacementActivity; }
    public void setReplacementActivity(String replacementActivity) { this.replacementActivity = replacementActivity; }
    public boolean isCravingPassed() { return cravingPassed; }
    public void setCravingPassed(boolean cravingPassed) { this.cravingPassed = cravingPassed; }
    public int getRoundNumber() { return roundNumber; }
    public void setRoundNumber(int roundNumber) { this.roundNumber = roundNumber; }
    public Instant getOccurredAt() { return occurredAt; }
}

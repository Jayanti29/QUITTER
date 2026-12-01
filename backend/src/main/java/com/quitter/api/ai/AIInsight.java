package com.quitter.api.ai;

import com.quitter.api.user.AppUser;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "ai_insights")
public class AIInsight {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private AppUser user;

    @Column(nullable = false, length = 80)
    private String triggerName;

    @Column(nullable = false, length = 500)
    private String detectedPattern;

    @Column(nullable = false, length = 500)
    private String evidenceExplanation;

    @Column(nullable = false, length = 500)
    private String suggestedResponse;

    @Column(nullable = false, updatable = false)
    private Instant generatedAt = Instant.now();

    public Long getId() { return id; }
    public AppUser getUser() { return user; }
    public void setUser(AppUser user) { this.user = user; }
    public String getTriggerName() { return triggerName; }
    public void setTriggerName(String triggerName) { this.triggerName = triggerName; }
    public String getDetectedPattern() { return detectedPattern; }
    public void setDetectedPattern(String detectedPattern) { this.detectedPattern = detectedPattern; }
    public String getEvidenceExplanation() { return evidenceExplanation; }
    public void setEvidenceExplanation(String evidenceExplanation) { this.evidenceExplanation = evidenceExplanation; }
    public String getSuggestedResponse() { return suggestedResponse; }
    public void setSuggestedResponse(String suggestedResponse) { this.suggestedResponse = suggestedResponse; }
    public Instant getGeneratedAt() { return generatedAt; }
}

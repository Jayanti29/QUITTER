package com.quitter.api.journal;

import com.quitter.api.user.AppUser;
import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "journal_entries", indexes = {
    @Index(name = "idx_journal_user_date", columnList = "user_id,entry_date")
})
public class JournalEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private AppUser user;

    @Column(name = "entry_date", nullable = false)
    private LocalDate entryDate = LocalDate.now();

    @Column(nullable = false, length = 60)
    private String mood = "Hopeful";

    private int anxietyLevel = 3;

    private boolean experiencedCraving = false;

    private boolean smoked = false;

    @Column(length = 400)
    private String anxiousAbout;

    @Column(length = 400)
    private String beforeCraving;

    @Column(length = 400)
    private String whatHelpedResist;

    @Column(length = 400)
    private String gratefulFor;

    @Column(length = 400)
    private String improveTomorrow;

    @Column(length = 3000)
    private String freeText;

    @Column(nullable = false)
    private boolean excludeFromAi = false;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public AppUser getUser() { return user; }
    public void setUser(AppUser user) { this.user = user; }
    public LocalDate getEntryDate() { return entryDate; }
    public void setEntryDate(LocalDate entryDate) { this.entryDate = entryDate; }
    public String getMood() { return mood; }
    public void setMood(String mood) { this.mood = mood; }
    public int getAnxietyLevel() { return anxietyLevel; }
    public void setAnxietyLevel(int anxietyLevel) { this.anxietyLevel = anxietyLevel; }
    public boolean isExperiencedCraving() { return experiencedCraving; }
    public void setExperiencedCraving(boolean experiencedCraving) { this.experiencedCraving = experiencedCraving; }
    public boolean isSmoked() { return smoked; }
    public void setSmoked(boolean smoked) { this.smoked = smoked; }
    public String getAnxiousAbout() { return anxiousAbout; }
    public void setAnxiousAbout(String anxiousAbout) { this.anxiousAbout = anxiousAbout; }
    public String getBeforeCraving() { return beforeCraving; }
    public void setBeforeCraving(String beforeCraving) { this.beforeCraving = beforeCraving; }
    public String getWhatHelpedResist() { return whatHelpedResist; }
    public void setWhatHelpedResist(String whatHelpedResist) { this.whatHelpedResist = whatHelpedResist; }
    public String getGratefulFor() { return gratefulFor; }
    public void setGratefulFor(String gratefulFor) { this.gratefulFor = gratefulFor; }
    public String getImproveTomorrow() { return improveTomorrow; }
    public void setImproveTomorrow(String improveTomorrow) { this.improveTomorrow = improveTomorrow; }
    public String getFreeText() { return freeText; }
    public void setFreeText(String freeText) { this.freeText = freeText; }
    public boolean isExcludeFromAi() { return excludeFromAi; }
    public void setExcludeFromAi(boolean excludeFromAi) { this.excludeFromAi = excludeFromAi; }
    public Instant getCreatedAt() { return createdAt; }
}

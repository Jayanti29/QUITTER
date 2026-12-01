package com.quitter.api.smoking;

import com.quitter.api.user.AppUser;
import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "smoking_baseline")
public class SmokingBaseline {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private AppUser user;

    @Column(nullable = false)
    private int dailyCigarettes = 5;

    @Column(nullable = false)
    private int cigarettesPerPack = 20;

    @Column(nullable = false)
    private double pricePerCigarette = 20.0;

    @Column(nullable = false, length = 8)
    private String currencySymbol = "₹";

    private Integer yearsSmoking;

    @Column(length = 300)
    private String preferredSmokingTimes;

    private Integer previousQuitAttempts;

    @Column(length = 400)
    private String mainReasons;

    @Column(length = 80)
    private String quittingApproach = "Gradual & Mindful";

    private LocalDate desiredQuitDate;

    @Column(nullable = false)
    private boolean active = true;

    @Column(nullable = false, updatable = false)
    private Instant effectiveFrom = Instant.now();

    public Long getId() { return id; }
    public AppUser getUser() { return user; }
    public void setUser(AppUser user) { this.user = user; }
    public int getDailyCigarettes() { return dailyCigarettes; }
    public void setDailyCigarettes(int dailyCigarettes) { this.dailyCigarettes = dailyCigarettes; }
    public int getCigarettesPerPack() { return cigarettesPerPack; }
    public void setCigarettesPerPack(int cigarettesPerPack) { this.cigarettesPerPack = cigarettesPerPack; }
    public double getPricePerCigarette() { return pricePerCigarette; }
    public void setPricePerCigarette(double pricePerCigarette) { this.pricePerCigarette = pricePerCigarette; }
    public String getCurrencySymbol() { return currencySymbol; }
    public void setCurrencySymbol(String currencySymbol) { this.currencySymbol = currencySymbol; }
    public Integer getYearsSmoking() { return yearsSmoking; }
    public void setYearsSmoking(Integer yearsSmoking) { this.yearsSmoking = yearsSmoking; }
    public String getPreferredSmokingTimes() { return preferredSmokingTimes; }
    public void setPreferredSmokingTimes(String preferredSmokingTimes) { this.preferredSmokingTimes = preferredSmokingTimes; }
    public Integer getPreviousQuitAttempts() { return previousQuitAttempts; }
    public void setPreviousQuitAttempts(Integer previousQuitAttempts) { this.previousQuitAttempts = previousQuitAttempts; }
    public String getMainReasons() { return mainReasons; }
    public void setMainReasons(String mainReasons) { this.mainReasons = mainReasons; }
    public String getQuittingApproach() { return quittingApproach; }
    public void setQuittingApproach(String quittingApproach) { this.quittingApproach = quittingApproach; }
    public LocalDate getDesiredQuitDate() { return desiredQuitDate; }
    public void setDesiredQuitDate(LocalDate desiredQuitDate) { this.desiredQuitDate = desiredQuitDate; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public Instant getEffectiveFrom() { return effectiveFrom; }
}

package com.quitter.api.nutrition;

import com.quitter.api.user.AppUser;
import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "hydration_logs")
public class HydrationLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private AppUser user;

    @Column(nullable = false)
    private LocalDate logDate = LocalDate.now();

    private int glasses = 1;

    private int milliliters = 250;

    @Column(length = 80)
    private String drinkName = "Water";

    @Column(nullable = false, updatable = false)
    private Instant loggedAt = Instant.now();

    public Long getId() { return id; }
    public AppUser getUser() { return user; }
    public void setUser(AppUser user) { this.user = user; }
    public LocalDate getLogDate() { return logDate; }
    public void setLogDate(LocalDate logDate) { this.logDate = logDate; }
    public int getGlasses() { return glasses; }
    public void setGlasses(int glasses) { this.glasses = glasses; }
    public int getMilliliters() { return milliliters; }
    public void setMilliliters(int milliliters) { this.milliliters = milliliters; }
    public String getDrinkName() { return drinkName; }
    public void setDrinkName(String drinkName) { this.drinkName = drinkName; }
    public Instant getLoggedAt() { return loggedAt; }
}

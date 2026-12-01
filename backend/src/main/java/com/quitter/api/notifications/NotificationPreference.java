package com.quitter.api.notifications;

import com.quitter.api.user.AppUser;
import jakarta.persistence.*;
import java.time.LocalTime;

@Entity
@Table(name = "notification_preferences")
public class NotificationPreference {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private AppUser user;

    private boolean journalingEnabled = true;
    private boolean waterEnabled = true;
    private boolean exerciseEnabled = true;
    private boolean meditationEnabled = true;
    private boolean timetableEnabled = true;
    private boolean sleepEnabled = true;
    private boolean cravingRiskEnabled = true;
    private boolean dailyCheckInEnabled = true;

    private int waterFrequencyMinutes = 120;
    private LocalTime quietHoursStart = LocalTime.of(22, 30);
    private LocalTime quietHoursEnd = LocalTime.of(6, 30);

    public Long getId() { return id; }
    public AppUser getUser() { return user; }
    public void setUser(AppUser user) { this.user = user; }
    public boolean isJournalingEnabled() { return journalingEnabled; }
    public void setJournalingEnabled(boolean journalingEnabled) { this.journalingEnabled = journalingEnabled; }
    public boolean isWaterEnabled() { return waterEnabled; }
    public void setWaterEnabled(boolean waterEnabled) { this.waterEnabled = waterEnabled; }
    public boolean isExerciseEnabled() { return exerciseEnabled; }
    public void setExerciseEnabled(boolean exerciseEnabled) { this.exerciseEnabled = exerciseEnabled; }
    public boolean isMeditationEnabled() { return meditationEnabled; }
    public void setMeditationEnabled(boolean meditationEnabled) { this.meditationEnabled = meditationEnabled; }
    public boolean isTimetableEnabled() { return timetableEnabled; }
    public void setTimetableEnabled(boolean timetableEnabled) { this.timetableEnabled = timetableEnabled; }
    public boolean isSleepEnabled() { return sleepEnabled; }
    public void setSleepEnabled(boolean sleepEnabled) { this.sleepEnabled = sleepEnabled; }
    public boolean isCravingRiskEnabled() { return cravingRiskEnabled; }
    public void setCravingRiskEnabled(boolean cravingRiskEnabled) { this.cravingRiskEnabled = cravingRiskEnabled; }
    public boolean isDailyCheckInEnabled() { return dailyCheckInEnabled; }
    public void setDailyCheckInEnabled(boolean dailyCheckInEnabled) { this.dailyCheckInEnabled = dailyCheckInEnabled; }
    public int getWaterFrequencyMinutes() { return waterFrequencyMinutes; }
    public void setWaterFrequencyMinutes(int waterFrequencyMinutes) { this.waterFrequencyMinutes = waterFrequencyMinutes; }
    public LocalTime getQuietHoursStart() { return quietHoursStart; }
    public void setQuietHoursStart(LocalTime quietHoursStart) { this.quietHoursStart = quietHoursStart; }
    public LocalTime getQuietHoursEnd() { return quietHoursEnd; }
    public void setQuietHoursEnd(LocalTime quietHoursEnd) { this.quietHoursEnd = quietHoursEnd; }
}

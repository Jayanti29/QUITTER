package com.quitter.api.wellness;

import com.quitter.api.user.AppUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface ActivityLogRepository extends JpaRepository<ActivityLog, Long> {
    List<ActivityLog> findByUserOrderByActivityDateDescCreatedAtDesc(AppUser user);
    List<ActivityLog> findByUserAndActivityDate(AppUser user, LocalDate date);
    long countByUserAndCompletedTrue(AppUser user);
}

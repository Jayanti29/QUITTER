package com.quitter.api.nutrition;

import com.quitter.api.user.AppUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface HydrationLogRepository extends JpaRepository<HydrationLog, Long> {
    List<HydrationLog> findByUserAndLogDate(AppUser user, LocalDate date);
    List<HydrationLog> findByUserOrderByLoggedAtDesc(AppUser user);
}

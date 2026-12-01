package com.quitter.api.smoking;

import com.quitter.api.user.AppUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface SmokingLogRepository extends JpaRepository<SmokingLog, Long> {
    List<SmokingLog> findByUserOrderByLogDateDescEventTimeDesc(AppUser user);
    List<SmokingLog> findByUserAndLogDateBetweenOrderByLogDateDescEventTimeDesc(AppUser user, LocalDate start, LocalDate end);
    Optional<SmokingLog> findByIdAndUser(Long id, AppUser user);
}

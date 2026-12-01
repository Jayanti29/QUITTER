package com.quitter.api.craving;

import com.quitter.api.user.AppUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CravingLogRepository extends JpaRepository<CravingLog, Long> {
    List<CravingLog> findByUserOrderByOccurredAtDesc(AppUser user);
    Optional<CravingLog> findByIdAndUser(Long id, AppUser user);
    long countByUserAndCravingPassedTrue(AppUser user);
}

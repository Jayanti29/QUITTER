package com.quitter.api.achievements;

import com.quitter.api.user.AppUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AchievementRepository extends JpaRepository<Achievement, Long> {
    List<Achievement> findByUserOrderByUnlockedAtDesc(AppUser user);
    boolean existsByUserAndBadgeCode(AppUser user, String badgeCode);
}

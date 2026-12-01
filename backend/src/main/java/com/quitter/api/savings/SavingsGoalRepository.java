package com.quitter.api.savings;

import com.quitter.api.user.AppUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SavingsGoalRepository extends JpaRepository<SavingsGoal, Long> {
    List<SavingsGoal> findByUserOrderByCreatedAtDesc(AppUser user);
    Optional<SavingsGoal> findByIdAndUser(Long id, AppUser user);
}

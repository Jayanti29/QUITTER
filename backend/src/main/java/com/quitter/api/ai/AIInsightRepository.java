package com.quitter.api.ai;

import com.quitter.api.user.AppUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AIInsightRepository extends JpaRepository<AIInsight, Long> {
    List<AIInsight> findByUserOrderByGeneratedAtDesc(AppUser user);
}

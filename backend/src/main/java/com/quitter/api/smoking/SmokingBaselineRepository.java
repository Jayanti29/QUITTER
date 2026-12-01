package com.quitter.api.smoking;

import com.quitter.api.user.AppUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SmokingBaselineRepository extends JpaRepository<SmokingBaseline, Long> {
    Optional<SmokingBaseline> findFirstByUserAndActiveTrueOrderByEffectiveFromDesc(AppUser user);
    List<SmokingBaseline> findByUserOrderByEffectiveFromDesc(AppUser user);
}

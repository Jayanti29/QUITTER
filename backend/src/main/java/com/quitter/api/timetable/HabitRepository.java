package com.quitter.api.timetable;

import com.quitter.api.user.AppUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface HabitRepository extends JpaRepository<Habit, Long> {
    List<Habit> findByUserOrderByCreatedAtAsc(AppUser user);
    Optional<Habit> findByIdAndUser(Long id, AppUser user);
}

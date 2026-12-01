package com.quitter.api.timetable;

import com.quitter.api.user.AppUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TimetableEventRepository extends JpaRepository<TimetableEvent, Long> {
    List<TimetableEvent> findByUserOrderByStartTimeAscDisplayOrderAsc(AppUser user);
    Optional<TimetableEvent> findByIdAndUser(Long id, AppUser user);
    Optional<TimetableEvent> findByUserAndGoogleEventId(AppUser user, String googleEventId);
}

package com.quitter.api.calendar;

import com.quitter.api.user.AppUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface GoogleCalendarLinkRepository extends JpaRepository<GoogleCalendarLink, Long> {
    Optional<GoogleCalendarLink> findByUser(AppUser user);
}

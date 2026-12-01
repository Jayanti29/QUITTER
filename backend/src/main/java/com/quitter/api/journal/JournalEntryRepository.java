package com.quitter.api.journal;

import com.quitter.api.user.AppUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface JournalEntryRepository extends JpaRepository<JournalEntry, Long> {
    List<JournalEntry> findByUserOrderByEntryDateDescCreatedAtDesc(AppUser user);
    List<JournalEntry> findByUserAndExcludeFromAiFalseOrderByEntryDateDescCreatedAtDesc(AppUser user);
    List<JournalEntry> findByUserAndEntryDateBetweenOrderByEntryDateAsc(AppUser user, LocalDate start, LocalDate end);
    Optional<JournalEntry> findByIdAndUser(Long id, AppUser user);
    long countByUser(AppUser user);
}

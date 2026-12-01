package com.quitter.api.books;

import com.quitter.api.user.AppUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BookProgressRepository extends JpaRepository<BookProgress, Long> {
    List<BookProgress> findByUser(AppUser user);
    Optional<BookProgress> findByUserAndBookKey(AppUser user, String bookKey);
}

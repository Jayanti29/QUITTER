package com.quitter.api.books;

import com.quitter.api.user.AppUser;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "book_progress", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"user_id", "book_key"})
})
public class BookProgress {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private AppUser user;

    @Column(name = "book_key", nullable = false, length = 60)
    private String bookKey;

    private int progressPercent = 0;

    @Column(length = 1000)
    private String personalNotes;

    private Instant updatedAt = Instant.now();

    @PreUpdate
    public void onUpdate() { this.updatedAt = Instant.now(); }

    public Long getId() { return id; }
    public AppUser getUser() { return user; }
    public void setUser(AppUser user) { this.user = user; }
    public String getBookKey() { return bookKey; }
    public void setBookKey(String bookKey) { this.bookKey = bookKey; }
    public int getProgressPercent() { return progressPercent; }
    public void setProgressPercent(int progressPercent) { this.progressPercent = progressPercent; }
    public String getPersonalNotes() { return personalNotes; }
    public void setPersonalNotes(String personalNotes) { this.personalNotes = personalNotes; }
}

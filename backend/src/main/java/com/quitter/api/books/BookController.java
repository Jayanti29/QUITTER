package com.quitter.api.books;

import com.quitter.api.user.AppUser;
import com.quitter.api.user.CurrentUserService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/books")
public class BookController {

    public record BookItem(
            String key,
            String title,
            String author,
            String category,
            String description,
            String officialUrl,
            int progressPercent,
            String personalNotes
    ) {}

    public record UpdateBookProgressRequest(@Min(0) @Max(100) int progressPercent, String personalNotes) {}

    private record SeedBook(String key, String title, String author, String category, String description, String officialUrl) {}

    // Only verified official URLs provided in specification — never fabricated
    private static final List<SeedBook> BOOKS = List.of(
            new SeedBook("allen-carr", "Allen Carr's Easy Way to Stop Smoking", "Allen Carr", "Smoking Cessation",
                    "A dedicated book about understanding and breaking smoking dependence.", "https://www.allencarr.com/"),
            new SeedBook("atomic-habits", "Atomic Habits", "James Clear", "Habit Building",
                    "Build small routines that gradually replace unhealthy habits.", "https://jamesclear.com/atomic-habits"),
            new SeedBook("power-of-now", "The Power of Now", "Eckhart Tolle", "Mindfulness",
                    "Explore mindfulness and being present during anxious moments.", "https://www.eckharttolle.com/"),
            new SeedBook("ikigai", "Ikigai", "Héctor García & Francesc Miralles", "Purpose & Lifestyle",
                    "Explore purpose, lifestyle, and meaningful daily routines.", "https://www.penguin.co.in/")
    );

    private final CurrentUserService currentUserService;
    private final BookProgressRepository progressRepository;

    public BookController(CurrentUserService currentUserService, BookProgressRepository progressRepository) {
        this.currentUserService = currentUserService;
        this.progressRepository = progressRepository;
    }

    @GetMapping
    public List<BookItem> listBooks(
            Authentication authentication,
            @RequestParam(required = false, defaultValue = "") String query) {
        AppUser user = currentUserService.requireUser(authentication);
        Map<String, BookProgress> progressMap = progressRepository.findByUser(user).stream()
                .collect(Collectors.toMap(BookProgress::getBookKey, p -> p));

        String q = query.trim().toLowerCase();
        return BOOKS.stream()
                .filter(b -> q.isEmpty() || b.title().toLowerCase().contains(q)
                        || b.author().toLowerCase().contains(q)
                        || b.category().toLowerCase().contains(q))
                .map(b -> {
                    BookProgress p = progressMap.get(b.key());
                    return new BookItem(
                            b.key(), b.title(), b.author(), b.category(), b.description(), b.officialUrl(),
                            p != null ? p.getProgressPercent() : 0,
                            p != null && p.getPersonalNotes() != null ? p.getPersonalNotes() : ""
                    );
                })
                .toList();
    }

    @PutMapping("/{key}")
    @Transactional
    public BookItem updateProgress(
            Authentication authentication,
            @PathVariable String key,
            @Valid @RequestBody UpdateBookProgressRequest req) {
        AppUser user = currentUserService.requireUser(authentication);
        SeedBook seed = BOOKS.stream().filter(b -> b.key().equals(key)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown book key: " + key));

        BookProgress bp = progressRepository.findByUserAndBookKey(user, key).orElseGet(() -> {
            BookProgress created = new BookProgress();
            created.setUser(user);
            created.setBookKey(key);
            return created;
        });
        bp.setProgressPercent(req.progressPercent());
        bp.setPersonalNotes(req.personalNotes());
        bp = progressRepository.save(bp);

        return new BookItem(seed.key(), seed.title(), seed.author(), seed.category(), seed.description(),
                seed.officialUrl(), bp.getProgressPercent(), bp.getPersonalNotes());
    }
}

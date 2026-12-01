package com.quitter.api.calendar;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.quitter.api.timetable.TimetableEvent;
import com.quitter.api.timetable.TimetableEventRepository;
import com.quitter.api.user.AppUser;
import com.quitter.api.user.CurrentUserService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * Google Calendar OAuth 2.0 integration + non-destructive ICS export fallback.
 * Never overwrites existing calendar events without explicit user permission.
 */
@RestController
@RequestMapping("/api/calendar")
public class GoogleCalendarController {

    public record CalendarStatusResponse(
            boolean oauthConfigured,
            boolean connected,
            String connectedEmail,
            Instant lastSyncedAt,
            String authUrl
    ) {}

    public record SyncResultResponse(int exportedCount, int importedCount, String message) {}

    private final CurrentUserService currentUserService;
    private final GoogleCalendarLinkRepository linkRepository;
    private final TimetableEventRepository timetableRepository;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();

    @Value("${GOOGLE_CALENDAR_CLIENT_ID:}")
    private String clientId;

    @Value("${GOOGLE_CALENDAR_CLIENT_SECRET:}")
    private String clientSecret;

    @Value("${GOOGLE_CALENDAR_REDIRECT_URI:http://localhost:8080/api/calendar/callback}")
    private String redirectUri;

    public GoogleCalendarController(
            CurrentUserService currentUserService,
            GoogleCalendarLinkRepository linkRepository,
            TimetableEventRepository timetableRepository,
            ObjectMapper objectMapper) {
        this.currentUserService = currentUserService;
        this.linkRepository = linkRepository;
        this.timetableRepository = timetableRepository;
        this.objectMapper = objectMapper;
    }

    @GetMapping("/status")
    public CalendarStatusResponse getStatus(Authentication authentication) {
        AppUser user = currentUserService.requireUser(authentication);
        boolean configured = clientId != null && !clientId.isBlank() && clientSecret != null && !clientSecret.isBlank();
        GoogleCalendarLink link = linkRepository.findByUser(user).orElse(null);

        String authUrl = configured
                ? "https://accounts.google.com/o/oauth2/v2/auth?client_id=" + enc(clientId)
                + "&redirect_uri=" + enc(redirectUri)
                + "&response_type=code&access_type=offline&prompt=consent"
                + "&scope=" + enc("https://www.googleapis.com/auth/calendar.events")
                : "";

        return new CalendarStatusResponse(
                configured,
                link != null && link.isConnected(),
                link != null ? link.getConnectedEmail() : null,
                link != null ? link.getLastSyncedAt() : null,
                authUrl
        );
    }

    @PostMapping("/connect")
    @Transactional
    public CalendarStatusResponse connectWithAuthCode(
            Authentication authentication,
            @RequestParam String code,
            @RequestParam(required = false) String email) throws Exception {
        AppUser user = currentUserService.requireUser(authentication);
        if (clientId == null || clientId.isBlank() || clientSecret == null || clientSecret.isBlank()) {
            throw new IllegalArgumentException("Google Calendar OAuth credentials are not configured in .env yet. You can still use .ics export!");
        }

        String form = "code=" + enc(code)
                + "&client_id=" + enc(clientId)
                + "&client_secret=" + enc(clientSecret)
                + "&redirect_uri=" + enc(redirectUri)
                + "&grant_type=authorization_code";

        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create("https://oauth2.googleapis.com/token"))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form))
                .build();
        HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
            throw new IllegalArgumentException("Google OAuth token exchange failed.");
        }
        JsonNode json = objectMapper.readTree(resp.body());

        GoogleCalendarLink link = linkRepository.findByUser(user).orElseGet(() -> {
            GoogleCalendarLink l = new GoogleCalendarLink();
            l.setUser(user);
            return l;
        });
        link.setAccessToken(json.path("access_token").asText());
        if (json.hasNonNull("refresh_token")) {
            link.setRefreshToken(json.get("refresh_token").asText());
        }
        link.setTokenExpiresAt(Instant.now().plusSeconds(json.path("expires_in").asLong(3600)));
        link.setConnectedEmail(email != null ? email : user.getEmail());
        link.setConnected(true);
        linkRepository.save(link);

        return getStatus(authentication);
    }

    @PostMapping("/sync")
    @Transactional
    public SyncResultResponse syncNonDestructive(
            Authentication authentication,
            @RequestParam(defaultValue = "false") boolean allowOverwriteExisting) throws Exception {
        AppUser user = currentUserService.requireUser(authentication);
        GoogleCalendarLink link = linkRepository.findByUser(user).orElse(null);
        if (link == null || !link.isConnected()) {
            return new SyncResultResponse(0, 0, "Google Calendar not connected. Download the .ics schedule below to import into any calendar!");
        }

        int exported = 0;
        List<TimetableEvent> events = timetableRepository.findByUserOrderByStartTimeAscDisplayOrderAsc(user);
        LocalDate baseDate = LocalDate.now();

        for (TimetableEvent ev : events) {
            if (ev.getGoogleEventId() != null && !allowOverwriteExisting) {
                continue; // Never overwrite existing events without permission
            }
            LocalDate eventDate = ev.getSpecificDate() != null ? ev.getSpecificDate() : baseDate;
            ZonedDateTime start = ZonedDateTime.of(eventDate, ev.getStartTime(), ZoneId.systemDefault());
            ZonedDateTime end = ZonedDateTime.of(eventDate, ev.getEndTime(), ZoneId.systemDefault());

            Map<String, Object> body = Map.of(
                    "summary", "Quitter: " + ev.getTitle(),
                    "description", ev.getNotes() != null ? ev.getNotes() : "Scheduled in Quitter",
                    "start", Map.of("dateTime", start.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)),
                    "end", Map.of("dateTime", end.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME))
            );
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create("https://www.googleapis.com/calendar/v3/calendars/primary/events"))
                    .header("Authorization", "Bearer " + link.getAccessToken())
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                    .build();
            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() >= 200 && resp.statusCode() < 300) {
                String gId = objectMapper.readTree(resp.body()).path("id").asText();
                ev.setGoogleEventId(gId);
                timetableRepository.save(ev);
                exported++;
            }
        }
        link.setLastSyncedAt(Instant.now());
        linkRepository.save(link);
        return new SyncResultResponse(exported, 0, "Synced " + exported + " new timetable event(s) safely without overwriting existing events.");
    }

    @PostMapping("/disconnect")
    @Transactional
    public void disconnect(Authentication authentication) {
        AppUser user = currentUserService.requireUser(authentication);
        linkRepository.findByUser(user).ifPresent(link -> {
            link.setConnected(false);
            link.setAccessToken(null);
            link.setRefreshToken(null);
            linkRepository.save(link);
        });
    }

    @GetMapping(value = "/export-ics", produces = "text/calendar")
    public ResponseEntity<byte[]> exportIcs(Authentication authentication) {
        AppUser user = currentUserService.requireUser(authentication);
        List<TimetableEvent> events = timetableRepository.findByUserOrderByStartTimeAscDisplayOrderAsc(user);
        LocalDate baseDate = LocalDate.now();
        DateTimeFormatter icsFmt = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss");

        StringBuilder sb = new StringBuilder();
        sb.append("BEGIN:VCALENDAR\r\nVERSION:2.0\r\nPRODID:-//Quitter//Wellness Timetable//EN\r\n");
        for (TimetableEvent ev : events) {
            LocalDate d = ev.getSpecificDate() != null ? ev.getSpecificDate() : baseDate;
            sb.append("BEGIN:VEVENT\r\n");
            sb.append("UID:quitter-").append(ev.getId()).append("@quitter.app\r\n");
            sb.append("SUMMARY:").append(ev.getTitle().replace("\n", " ")).append("\r\n");
            sb.append("DTSTART:").append(LocalDateTime.of(d, ev.getStartTime()).format(icsFmt)).append("\r\n");
            sb.append("DTEND:").append(LocalDateTime.of(d, ev.getEndTime()).format(icsFmt)).append("\r\n");
            if (ev.isRecurring()) {
                sb.append("RRULE:FREQ=DAILY\r\n");
            }
            sb.append("END:VEVENT\r\n");
        }
        sb.append("END:VCALENDAR\r\n");

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=quitter-timetable.ics")
                .contentType(MediaType.parseMediaType("text/calendar; charset=UTF-8"))
                .body(sb.toString().getBytes(StandardCharsets.UTF_8));
    }

    private String enc(String val) {
        return URLEncoder.encode(val, StandardCharsets.UTF_8);
    }
}

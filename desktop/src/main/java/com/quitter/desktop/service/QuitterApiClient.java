package com.quitter.desktop.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.quitter.desktop.model.ApiModels.*;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.ZoneId;
import java.util.List;

public class QuitterApiClient {

    private final String baseUrl;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private String jwtToken;

    public QuitterApiClient(String baseUrl) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        this.objectMapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    public boolean isAuthenticated() {
        return jwtToken != null && !jwtToken.isBlank();
    }

    public void signOut() {
        this.jwtToken = null;
    }

    public AuthResponse register(RegisterRequest payload) {
        AuthResponse res = sendJson("POST", "/api/auth/register", payload, AuthResponse.class, false);
        this.jwtToken = res.token();
        return res;
    }

    public AuthResponse login(LoginRequest payload) {
        AuthResponse res = sendJson("POST", "/api/auth/login", payload, AuthResponse.class, false);
        this.jwtToken = res.token();
        return res;
    }

    public ProfileResponse getProfile() { return sendGet("/api/profile", ProfileResponse.class, true); }
    public ProfileResponse completeOnboarding(OnboardingRequest payload) { return sendJson("PUT", "/api/profile/onboarding", payload, ProfileResponse.class, true); }
    public ProfileResponse updateProfile(ProfileUpdateRequest payload) { return sendJson("PUT", "/api/profile", payload, ProfileResponse.class, true); }

    public DashboardResponse getDashboard() {
        return sendGet("/api/smoking/dashboard?timezone=" + ZoneId.systemDefault().getId(), DashboardResponse.class, true);
    }

    public List<SmokingLogResponse> getLogs() { return sendGetList("/api/smoking/logs", new TypeReference<>() {}); }
    public LogMutationResponse createLog(LogSmokingRequest payload) { return sendJson("POST", "/api/smoking/logs", payload, LogMutationResponse.class, true); }
    public LogMutationResponse updateLog(Long id, LogSmokingRequest payload) { return sendJson("PUT", "/api/smoking/logs/" + id, payload, LogMutationResponse.class, true); }
    public DashboardResponse deleteLog(Long id) { return sendDelete("/api/smoking/logs/" + id + "?timezone=" + ZoneId.systemDefault().getId(), DashboardResponse.class); }
    public BaselineResponse updateBaseline(UpdateBaselineRequest payload) { return sendJson("PUT", "/api/smoking/baseline", payload, BaselineResponse.class, true); }

    public LumiReply sendMoodCheckIn(String mood) { return sendJson("POST", "/api/lumi/mood-checkin", new MoodCheckInRequest(mood), LumiReply.class, true); }
    public SupportBundle getSupportResources() { return sendGet("/api/support/resources", SupportBundle.class, false); }

    // Phase 2 endpoints
    public List<TimetableEventResponse> getTimetable() { return sendGetList("/api/timetable", new TypeReference<>() {}); }
    public List<TimetableEventResponse> getTodayTimetable() { return sendGetList("/api/timetable/today", new TypeReference<>() {}); }
    public List<TimetableEventResponse> seedCollegeRoutine() { return sendPostList("/api/timetable/seed-college", new TypeReference<>() {}); }
    public TimetableEventResponse createEvent(TimetableEventRequest req) { return sendJson("POST", "/api/timetable", req, TimetableEventResponse.class, true); }
    public TimetableEventResponse updateEvent(Long id, TimetableEventRequest req) { return sendJson("PUT", "/api/timetable/" + id, req, TimetableEventResponse.class, true); }
    public TimetableEventResponse rescheduleEvent(Long id, RescheduleRequest req) { return sendJson("POST", "/api/timetable/" + id + "/reschedule", req, TimetableEventResponse.class, true); }
    public void deleteEvent(Long id) { sendDeleteVoid("/api/timetable/" + id); }

    public List<HabitResponse> getHabits() { return sendGetList("/api/habits", new TypeReference<>() {}); }
    public HabitResponse createHabit(HabitRequest req) { return sendJson("POST", "/api/habits", req, HabitResponse.class, true); }
    public HabitResponse completeHabit(Long id) { return sendJson("POST", "/api/habits/" + id + "/complete", java.util.Map.of(), HabitResponse.class, true); }
    public void deleteHabit(Long id) { sendDeleteVoid("/api/habits/" + id); }

    public List<JournalResponse> getJournalEntries() { return sendGetList("/api/journal", new TypeReference<>() {}); }
    public JournalResponse createJournalEntry(JournalRequest req) { return sendJson("POST", "/api/journal", req, JournalResponse.class, true); }
    public void deleteJournalEntry(Long id) { sendDeleteVoid("/api/journal/" + id); }

    public SavingsSummaryResponse getSavingsSummary() { return sendGet("/api/savings/summary", SavingsSummaryResponse.class, true); }
    public GoalResponse createSavingsGoal(GoalRequest req) { return sendJson("POST", "/api/savings/goals", req, GoalResponse.class, true); }
    public GoalResponse redeemSavingsGoal(Long id) { return sendJson("POST", "/api/savings/goals/" + id + "/redeem", java.util.Map.of(), GoalResponse.class, true); }
    public void deleteSavingsGoal(Long id) { sendDeleteVoid("/api/savings/goals/" + id); }
    public ExpenseCalculationResponse calculateExpense(int dailyCigs, double price) {
        return sendGet("/api/savings/calculator?dailyCigarettes=" + dailyCigs + "&pricePerCigarette=" + price, ExpenseCalculationResponse.class, true);
    }

    // Phase 3 endpoints
    public CravingResponse startCravingSession(StartCravingRequest req) { return sendJson("POST", "/api/cravings", req, CravingResponse.class, true); }
    public CravingResponse completeCravingSession(Long id, CompleteCravingRequest req) { return sendJson("PUT", "/api/cravings/" + id + "/complete", req, CravingResponse.class, true); }
    public List<ChatMessageDto> getLumiChatHistory() { return sendGetList("/api/lumi/chat", new TypeReference<>() {}); }
    public ChatMessageDto sendLumiChat(String message) { return sendJson("POST", "/api/lumi/chat", new ChatRequest(message), ChatMessageDto.class, true); }
    public TriggerAnalysisBundle getTriggerAnalysis() { return sendGet("/api/lumi/triggers", TriggerAnalysisBundle.class, true); }
    public WeeklyAiReportResponse getWeeklyAiReport() { return sendGet("/api/lumi/weekly-report", WeeklyAiReportResponse.class, true); }
    public DailyDiscoverBundle getDailyDiscover(int maxMinutes) { return sendGet("/api/discover/daily?maxMinutes=" + maxMinutes, DailyDiscoverBundle.class, true); }
    public ActivityRecommendation surpriseMe(int maxMinutes) { return sendGet("/api/discover/surprise?maxMinutes=" + maxMinutes, ActivityRecommendation.class, true); }

    // Phase 4 endpoints
    public WellnessSummary getWellnessSummary(String level) { return sendGet("/api/wellness/summary?level=" + level, WellnessSummary.class, true); }
    public ActivityResponse logActivity(LogActivityRequest req) { return sendJson("POST", "/api/wellness/activities", req, ActivityResponse.class, true); }
    public NutritionOverview getNutritionOverview() { return sendGet("/api/nutrition/overview", NutritionOverview.class, true); }
    public NutritionOverview logHydration(int glasses, String drink) { return sendJson("POST", "/api/nutrition/hydration", new HydrationRequest(glasses, drink), NutritionOverview.class, true); }
    public List<BookItem> searchBooks(String query) { return sendGetList("/api/books?query=" + java.net.URLEncoder.encode(query, java.nio.charset.StandardCharsets.UTF_8), new TypeReference<>() {}); }
    public BookItem updateBookProgress(String key, UpdateBookProgressRequest req) { return sendJson("PUT", "/api/books/" + key, req, BookItem.class, true); }
    public AchievementBundle getAchievements() { return sendGet("/api/achievements", AchievementBundle.class, true); }

    // Phase 5 endpoints
    public AnalyticsBundle getAnalytics(int days) { return sendGet("/api/reports/analytics?days=" + days, AnalyticsBundle.class, true); }
    public byte[] downloadPdfReport(int days) { return sendGetBytes("/api/reports/export/pdf?days=" + days); }
    public byte[] downloadIcsCalendar() { return sendGetBytes("/api/calendar/export-ics"); }
    public byte[] downloadJsonBackup() { return sendGetBytes("/api/privacy/export"); }

    public NotificationPrefDto getNotificationPrefs() { return sendGet("/api/notifications/preferences", NotificationPrefDto.class, true); }
    public NotificationPrefDto updateNotificationPrefs(NotificationPrefDto dto) { return sendJson("PUT", "/api/notifications/preferences", dto, NotificationPrefDto.class, true); }
    public List<ReminderDto> generateSmartReminders() { return sendPostList("/api/notifications/generate-smart", new TypeReference<>() {}); }

    public CalendarStatusResponse getCalendarStatus() { return sendGet("/api/calendar/status", CalendarStatusResponse.class, true); }
    public SyncResultResponse syncCalendar() { return sendJson("POST", "/api/calendar/sync", java.util.Map.of(), SyncResultResponse.class, true); }
    public void disconnectCalendar() { sendJson("POST", "/api/calendar/disconnect", java.util.Map.of(), java.util.Map.class, true); }

    public PrivacySettingsResponse getPrivacySettings() { return sendGet("/api/privacy/settings", PrivacySettingsResponse.class, true); }
    public PrivacySettingsResponse updatePrivacySettings(PrivacySettingsRequest req) { return sendJson("PUT", "/api/privacy/settings", req, PrivacySettingsResponse.class, true); }
    public void deleteAccount() { sendDeleteVoid("/api/privacy/account"); signOut(); }

    private byte[] sendGetBytes(String path) {
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder().uri(URI.create(baseUrl + path)).timeout(Duration.ofSeconds(15)).GET();
            if (jwtToken != null) builder.header("Authorization", "Bearer " + jwtToken);
            HttpResponse<byte[]> response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() >= 200 && response.statusCode() < 300) return response.body();
            throw new ApiException("Download failed with status " + response.statusCode());
        } catch (ApiException ex) { throw ex; } catch (Exception ex) { throw new ApiException("Download error: " + ex.getMessage()); }
    }

    private <T> T sendGet(String path, Class<T> responseType, boolean auth) {
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder().uri(URI.create(baseUrl + path)).timeout(Duration.ofSeconds(12)).GET();
            if (auth && jwtToken != null) builder.header("Authorization", "Bearer " + jwtToken);
            HttpResponse<String> response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            return parseResponse(response, responseType);
        } catch (ApiException ex) { throw ex; } catch (Exception ex) { throw new ApiException("Unable to reach Quitter backend: " + ex.getMessage()); }
    }

    private <T> T sendGetList(String path, TypeReference<T> typeRef) {
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder().uri(URI.create(baseUrl + path)).timeout(Duration.ofSeconds(12)).GET();
            if (jwtToken != null) builder.header("Authorization", "Bearer " + jwtToken);
            HttpResponse<String> response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 200 && response.statusCode() < 300) return objectMapper.readValue(response.body(), typeRef);
            throw new ApiException(extractErrorMessage(response));
        } catch (ApiException ex) { throw ex; } catch (Exception ex) { throw new ApiException("Unable to load records: " + ex.getMessage()); }
    }

    private <T> T sendPostList(String path, TypeReference<T> typeRef) {
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + path))
                    .timeout(Duration.ofSeconds(12))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString("{}"));
            if (jwtToken != null) builder.header("Authorization", "Bearer " + jwtToken);
            HttpResponse<String> response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 200 && response.statusCode() < 300) return objectMapper.readValue(response.body(), typeRef);
            throw new ApiException(extractErrorMessage(response));
        } catch (ApiException ex) { throw ex; } catch (Exception ex) { throw new ApiException("Request failed: " + ex.getMessage()); }
    }

    private <T> T sendJson(String method, String path, Object body, Class<T> responseType, boolean auth) {
        try {
            String json = objectMapper.writeValueAsString(body);
            HttpRequest.Builder builder = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + path))
                    .timeout(Duration.ofSeconds(15))
                    .header("Content-Type", "application/json")
                    .method(method, HttpRequest.BodyPublishers.ofString(json));
            if (auth && jwtToken != null) builder.header("Authorization", "Bearer " + jwtToken);
            HttpResponse<String> response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            return parseResponse(response, responseType);
        } catch (ApiException ex) { throw ex; } catch (Exception ex) { throw new ApiException("Connection error: " + ex.getMessage()); }
    }

    private <T> T sendDelete(String path, Class<T> responseType) {
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder().uri(URI.create(baseUrl + path)).timeout(Duration.ofSeconds(12)).DELETE();
            if (jwtToken != null) builder.header("Authorization", "Bearer " + jwtToken);
            HttpResponse<String> response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            return parseResponse(response, responseType);
        } catch (ApiException ex) { throw ex; } catch (Exception ex) { throw new ApiException("Unable to delete entry: " + ex.getMessage()); }
    }

    private void sendDeleteVoid(String path) {
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder().uri(URI.create(baseUrl + path)).timeout(Duration.ofSeconds(12)).DELETE();
            if (jwtToken != null) builder.header("Authorization", "Bearer " + jwtToken);
            HttpResponse<String> response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) throw new ApiException(extractErrorMessage(response));
        } catch (ApiException ex) { throw ex; } catch (Exception ex) { throw new ApiException("Unable to delete entry: " + ex.getMessage()); }
    }

    private <T> T parseResponse(HttpResponse<String> response, Class<T> responseType) throws Exception {
        if (response.statusCode() >= 200 && response.statusCode() < 300) return objectMapper.readValue(response.body(), responseType);
        throw new ApiException(extractErrorMessage(response));
    }

    private String extractErrorMessage(HttpResponse<String> response) {
        try {
            JsonNode node = objectMapper.readTree(response.body());
            if (node.hasNonNull("message")) return node.get("message").asText();
        } catch (Exception ignored) {}
        return "Request failed with status " + response.statusCode();
    }

    public static class ApiException extends RuntimeException {
        public ApiException(String message) { super(message); }
    }
}

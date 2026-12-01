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

    public boolean isBackendHealthy() {
        try {
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/api/health"))
                    .timeout(Duration.ofSeconds(3))
                    .GET()
                    .build();
            HttpResponse<String> res = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            return res.statusCode() == 200;
        } catch (Exception ex) {
            return false;
        }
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

    public ProfileResponse getProfile() {
        return sendGet("/api/profile", ProfileResponse.class, true);
    }

    public ProfileResponse completeOnboarding(OnboardingRequest payload) {
        return sendJson("PUT", "/api/profile/onboarding", payload, ProfileResponse.class, true);
    }

    public ProfileResponse updateProfile(ProfileUpdateRequest payload) {
        return sendJson("PUT", "/api/profile", payload, ProfileResponse.class, true);
    }

    public DashboardResponse getDashboard() {
        String tz = ZoneId.systemDefault().getId();
        return sendGet("/api/smoking/dashboard?timezone=" + tz, DashboardResponse.class, true);
    }

    public List<SmokingLogResponse> getLogs() {
        return sendGetList("/api/smoking/logs", new TypeReference<>() {});
    }

    public LogMutationResponse createLog(LogSmokingRequest payload) {
        return sendJson("POST", "/api/smoking/logs", payload, LogMutationResponse.class, true);
    }

    public LogMutationResponse updateLog(Long id, LogSmokingRequest payload) {
        return sendJson("PUT", "/api/smoking/logs/" + id, payload, LogMutationResponse.class, true);
    }

    public DashboardResponse deleteLog(Long id) {
        String tz = ZoneId.systemDefault().getId();
        return sendDelete("/api/smoking/logs/" + id + "?timezone=" + tz, DashboardResponse.class);
    }

    public BaselineResponse updateBaseline(UpdateBaselineRequest payload) {
        return sendJson("PUT", "/api/smoking/baseline", payload, BaselineResponse.class, true);
    }

    public LumiReply sendMoodCheckIn(String mood) {
        return sendJson("POST", "/api/lumi/mood-checkin", new MoodCheckInRequest(mood), LumiReply.class, true);
    }

    public SupportBundle getSupportResources() {
        return sendGet("/api/support/resources", SupportBundle.class, false);
    }

    private <T> T sendGet(String path, Class<T> responseType, boolean auth) {
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + path))
                    .timeout(Duration.ofSeconds(12))
                    .GET();
            if (auth && jwtToken != null) {
                builder.header("Authorization", "Bearer " + jwtToken);
            }
            HttpResponse<String> response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            return parseResponse(response, responseType);
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ApiException("Unable to reach Quitter backend at " + baseUrl + ": " + ex.getMessage());
        }
    }

    private <T> T sendGetList(String path, TypeReference<T> typeRef) {
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + path))
                    .timeout(Duration.ofSeconds(12))
                    .GET();
            if (jwtToken != null) {
                builder.header("Authorization", "Bearer " + jwtToken);
            }
            HttpResponse<String> response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                return objectMapper.readValue(response.body(), typeRef);
            }
            throw new ApiException(extractErrorMessage(response));
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ApiException("Unable to load records: " + ex.getMessage());
        }
    }

    private <T> T sendJson(String method, String path, Object body, Class<T> responseType, boolean auth) {
        try {
            String json = objectMapper.writeValueAsString(body);
            HttpRequest.Builder builder = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + path))
                    .timeout(Duration.ofSeconds(15))
                    .header("Content-Type", "application/json")
                    .method(method, HttpRequest.BodyPublishers.ofString(json));
            if (auth && jwtToken != null) {
                builder.header("Authorization", "Bearer " + jwtToken);
            }
            HttpResponse<String> response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            return parseResponse(response, responseType);
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ApiException("Connection error: " + ex.getMessage());
        }
    }

    private <T> T sendDelete(String path, Class<T> responseType) {
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + path))
                    .timeout(Duration.ofSeconds(12))
                    .DELETE();
            if (jwtToken != null) {
                builder.header("Authorization", "Bearer " + jwtToken);
            }
            HttpResponse<String> response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            return parseResponse(response, responseType);
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ApiException("Unable to delete entry: " + ex.getMessage());
        }
    }

    private <T> T parseResponse(HttpResponse<String> response, Class<T> responseType) throws Exception {
        if (response.statusCode() >= 200 && response.statusCode() < 300) {
            return objectMapper.readValue(response.body(), responseType);
        }
        throw new ApiException(extractErrorMessage(response));
    }

    private String extractErrorMessage(HttpResponse<String> response) {
        try {
            JsonNode node = objectMapper.readTree(response.body());
            if (node.hasNonNull("message")) {
                return node.get("message").asText();
            }
        } catch (Exception ignored) {}
        return "Request failed with status " + response.statusCode();
    }

    public static class ApiException extends RuntimeException {
        public ApiException(String message) {
            super(message);
        }
    }
}

package com.quitter.api.support;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class SupportController {

    public record QuitlineResource(
            String title,
            String phoneOrTiming,
            String description,
            String officialUrl
    ) {}

    public record SupportBundle(
            String headline,
            String guidanceNote,
            List<QuitlineResource> resources
    ) {}

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP", "app", "quitter");
    }

    @GetMapping("/support/resources")
    public SupportBundle getSupportResources() {
        return new SupportBundle(
                "Get Professional Help",
                "The World Health Organization recommends combining behavioural support with appropriate evidence-based cessation treatment (such as nicotine replacement therapy discussed with a qualified healthcare professional) rather than relying on willpower alone.",
                List.of(
                        new QuitlineResource(
                                "National Tobacco Quitline (India)",
                                "1800-11-2356 (Toll-Free)",
                                "Free telephone counselling through the Government of India's National Tobacco Control Programme.",
                                "https://ntcp.mohfw.gov.in/national_tobacco_quit_line_services"
                        ),
                        new QuitlineResource(
                                "NIMHANS Bengaluru Tobacco Quitline",
                                "Tuesday–Sunday, 8:00 AM–8:00 PM",
                                "Free, confidential counselling available in English, Hindi, Kannada, and other regional languages.",
                                "https://cam.nimhans.ac.in/quittobacco/"
                        )
                )
        );
    }
}

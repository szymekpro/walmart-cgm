package com.szymek.cgm.core.reading;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/readings")
@RequiredArgsConstructor
public class GlucoseReadingController {

    /** Upper limit for ?hours= (30 days), keeps responses reasonable. */
    static final int MAX_HOURS = 24 * 30;

    private final GlucoseReadingRepository repository;

    /** Readings from the last {@code hours} hours, newest first. Example: GET /api/readings?hours=24 */
    @GetMapping
    public List<GlucoseReadingResponse> recent(@RequestParam(defaultValue = "24") int hours) {
        int clamped = Math.clamp(hours, 1, MAX_HOURS);
        Instant from = Instant.now().minus(Duration.ofHours(clamped));
        return repository.findByReadingTimeAfterOrderByReadingTimeDesc(from).stream()
                .map(GlucoseReadingResponse::from)
                .toList();
    }

    /** The newest stored reading, or 404 if there is none yet. */
    @GetMapping("/latest")
    public ResponseEntity<GlucoseReadingResponse> latest() {
        return repository.findTopBySourceOrderByReadingTimeDesc(ReadingSource.DEXCOM_SHARE)
                .map(GlucoseReadingResponse::from)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}

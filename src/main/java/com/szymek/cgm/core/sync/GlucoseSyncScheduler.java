package com.szymek.cgm.core.sync;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "cgm.sync.enabled", havingValue = "true")
public class GlucoseSyncScheduler {

    private final GlucoseSyncService syncService;

    @Scheduled(initialDelayString = "${cgm.sync.initial-delay:PT10S}", fixedDelayString = "${cgm.sync.interval:PT12H}")
    public void run() {
        try {
            syncService.sync();
        } catch (Exception e) {
            // Next run fetches the full 24 h again, so a single failure does not lose data.
            log.warn("Dexcom sync failed: {}", e.getMessage());
        }
    }
}


package com.example.expiry.config;

import com.example.expiry.service.FileService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class ExpirySweeper {
    private final FileService fileService;

    // Runs every 60 seconds
    @Scheduled(fixedDelay = 60000)
    public void sweep() {
        try {
            int count = fileService.sweepExpired();
            if (count > 0) {
                log.info("Auto-deleted {} expired files", count);
            }
        } catch (Exception e) {
            log.error("Sweeper error", e);
        }
    }
}

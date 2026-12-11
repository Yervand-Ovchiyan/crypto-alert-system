package com.ovchiyan.cryptoalert.price;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Starts each poll and the hourly history cleanup. Turned off in tests by SchedulingConfig. */
@Component
public class PriceScheduler {

    private final PriceService priceService;

    public PriceScheduler(PriceService priceService) {
        this.priceService = priceService;
    }

    // fixedDelay waits for one poll to finish before the next wait starts, so polls never overlap.
    @Scheduled(fixedDelayString = "${price.poll-interval}")
    public void poll() {
        priceService.pollOnce();
    }

    // At minute 0 of every hour.
    @Scheduled(cron = "0 0 * * * *")
    public void cleanUpHistory() {
        priceService.deleteOldHistory();
    }
}

package com.claimit.lifecycle;

import com.claimit.account.EmailLinkService;
import java.time.LocalDate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Runs once a day. If one task fails, the others still run. */
@Component
public class DailyTasks {

    private static final Logger log = LoggerFactory.getLogger(DailyTasks.class);

    private final LifecycleService lifecycle;
    private final EmailLinkService emailLinks;

    public DailyTasks(LifecycleService lifecycle, EmailLinkService emailLinks) {
        this.emailLinks = emailLinks;
        this.lifecycle = lifecycle;
    }

    @Scheduled(cron = "0 0 9 * * *", zone = "Asia/Kolkata")
    public void run() {
        LocalDate today = LocalDate.now();
        attempt("claims", () -> lifecycle.checkClaims(today));
        attempt("lost reports", () -> lifecycle.checkLostReports(today));
        attempt("found reports", () -> lifecycle.checkFoundReports(today));
        attempt("private details", () -> lifecycle.removePrivateDetails(today));
        attempt("old email links", emailLinks::deleteExpired);
    }

    private static void attempt(String name, Runnable task) {
        try {
            task.run();
        } catch (RuntimeException e) {
            log.error("Daily task failed: {}", name, e);
        }
    }
}

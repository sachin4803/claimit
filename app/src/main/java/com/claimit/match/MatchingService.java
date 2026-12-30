package com.claimit.match;

import com.claimit.report.ReportSaved;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;

/** Runs matching in the background each time a report is added, whichever side comes first. */
@Service
public class MatchingService {

    private static final Logger log = LoggerFactory.getLogger(MatchingService.class);

    private final MatchStore store;
    private final ItemMatcher matcher;

    public MatchingService(MatchStore store, ItemMatcher matcher) {
        this.store = store;
        this.matcher = matcher;
    }

    @Async
    @TransactionalEventListener(fallbackExecution = true)
    public void onReportSaved(ReportSaved event) {
        try {
            store.prepare(event.kind(), event.id()).ifPresent(work -> {
                List<Suggestion> suggestions = matcher.suggest(work.item(), work.candidates());
                store.save(event.kind(), event.id(), suggestions);
            });
        } catch (RuntimeException e) {
            log.error("Matching failed for {} report {}", event.kind(), event.id(), e);
        }
    }
}

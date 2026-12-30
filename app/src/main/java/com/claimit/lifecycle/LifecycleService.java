package com.claimit.lifecycle;

import com.claimit.claim.Claim;
import com.claimit.claim.ClaimRepository;
import com.claimit.claim.ClaimStatus;
import com.claimit.mail.Mail;
import com.claimit.match.Match;
import com.claimit.match.MatchRepository;
import com.claimit.photo.PhotoService;
import com.claimit.report.FoundReport;
import com.claimit.report.FoundReportRepository;
import com.claimit.report.ItemHistory;
import com.claimit.report.ItemHistoryRepository;
import com.claimit.report.ItemReport;
import com.claimit.report.LostReport;
import com.claimit.report.LostReportRepository;
import com.claimit.report.ReportStatus;
import java.time.LocalDate;
import java.util.List;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** What happens to reports that nobody answers, and when private details are deleted. */
@Service
public class LifecycleService {

    private final LostReportRepository lostReports;
    private final FoundReportRepository foundReports;
    private final ClaimRepository claims;
    private final MatchRepository matches;
    private final ItemHistoryRepository history;
    private final PhotoService photos;
    private final ApplicationEventPublisher events;

    public LifecycleService(LostReportRepository lostReports, FoundReportRepository foundReports,
                            ClaimRepository claims, MatchRepository matches, ItemHistoryRepository history,
                            PhotoService photos, ApplicationEventPublisher events) {
        this.lostReports = lostReports;
        this.foundReports = foundReports;
        this.claims = claims;
        this.matches = matches;
        this.history = history;
        this.photos = photos;
        this.events = events;
    }

    @Transactional
    public void checkLostReports(LocalDate today) {
        for (LostReport report : lostReports.findByStatusAndOpenUntilLessThanEqual(ReportStatus.OPEN, today)) {
            switch (WaitingRules.forLost(report.getOpenUntil(), report.getAskedOn(), today)) {
                case ASK -> {
                    report.markAsked();
                    mail(report, "should we keep looking?",
                            "We have not found a match for what you lost near " + report.getAreaName()
                                    + ". Choose \"Keep looking\" within a week, or the report will close.");
                }
                case CLOSE -> report.close();
                case WAIT -> { }
            }
        }
    }

    @Transactional
    public void checkFoundReports(LocalDate today) {
        LocalDate lastDay = today.plusDays(WaitingRules.FOUND_OPEN_DAYS);
        for (FoundReport report : foundReports.findByStatusAndOpenUntilLessThanEqual(ReportStatus.OPEN, lastDay)) {
            switch (WaitingRules.forFound(report.getOpenUntil(), report.getAskedOn(), today)) {
                case ASK -> {
                    report.markAsked();
                    mail(report, "is the item still there?",
                            "Nobody has claimed the item you found near " + report.getAreaName()
                                    + " yet. Please hand it to the nearest police station if you can,"
                                    + " and update the place in your report.");
                }
                case CLOSE -> {
                    report.close();
                    history.save(new ItemHistory(report.getId(), "Closed because nobody claimed it"));
                }
                case WAIT -> { }
            }
        }
    }

    @Transactional
    public void checkClaims(LocalDate today) {
        for (Claim claim : claims.findWithStatus(List.of(ClaimStatus.WAITING, ClaimStatus.ACCEPTED))) {
            boolean waiting = claim.getStatus() == ClaimStatus.WAITING;
            LocalDate lastStep = waiting ? claim.getCreatedOn() : claim.getAcceptedOn();
            switch (WaitingRules.forClaim(lastStep, claim.getRemindedOn(), today)) {
                case ASK -> {
                    claim.markReminded();
                    if (waiting) {
                        mail(claim.getFound(), "someone is waiting for your answer",
                                "A person claimed the item you found near " + claim.getFound().getAreaName()
                                        + ". Please read their answers and accept or decline.");
                    } else {
                        String text = "Is the item back with its owner? Please open the claim and say so."
                                + " If nobody answers, the claim ends and both reports open again.";
                        mail(claim.getFound(), "is the item back?", text);
                        mail(claim.getLost(), "is the item back?", text);
                    }
                }
                case CLOSE -> {
                    claim.finishAfterLongSilence();
                    history.save(new ItemHistory(claim.getFound().getId(), claim.getStatus() == ClaimStatus.RETURNED
                            ? "Returned to the owner" : "Claim ended after a long silence"));
                    if (claim.getStatus() == ClaimStatus.ENDED) {
                        String text = "Nobody finished this claim, so it has ended.";
                        mail(claim.getFound(), "a claim has ended", text);
                        mail(claim.getLost(), "a claim has ended", text);
                    }
                }
                case WAIT -> { }
            }
        }
    }

    @Transactional
    public void removePrivateDetails(LocalDate today) {
        LocalDate day = WaitingRules.removeDetailsClosedBy(today);
        for (LostReport report : lostReports.findWithDetailsToRemove(day, ItemReport.REMOVED)) {
            clean(report, claims.findForLost(report.getId()), matches.findReasonsForLost(report.getId()));
        }
        for (FoundReport report : foundReports.findWithDetailsToRemove(day, ItemReport.REMOVED)) {
            clean(report, claims.findForFound(report.getId()), matches.findReasonsForFound(report.getId()));
        }
    }

    private void clean(ItemReport report, List<Claim> itsClaims, List<Match> itsMatches) {
        photos.delete(report.getPhoto());
        report.removePrivateDetails();
        itsClaims.forEach(Claim::removeAnswers);
        itsMatches.forEach(Match::removeReason);
    }

    private void mail(ItemReport report, String subject, String text) {
        events.publishEvent(new Mail(report.getReporter().getEmail(), "ClaimIt: " + subject, text));
    }
}

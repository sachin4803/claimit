package com.claimit.account;

import com.claimit.claim.Claim;
import com.claimit.claim.ClaimRepository;
import com.claimit.claim.ProblemReportRepository;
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
import com.claimit.user.AppUser;
import com.claimit.user.AppUserRepository;
import java.util.ArrayList;
import java.util.List;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Changing or deleting your own account. */
@Service
public class AccountService {

    private final AppUserRepository users;
    private final LostReportRepository lostReports;
    private final FoundReportRepository foundReports;
    private final ClaimRepository claims;
    private final MatchRepository matches;
    private final ProblemReportRepository problems;
    private final ItemHistoryRepository history;
    private final EmailLinkRepository links;
    private final PhotoService photos;
    private final PasswordEncoder passwordEncoder;
    private final ApplicationEventPublisher events;

    public AccountService(AppUserRepository users, LostReportRepository lostReports,
                          FoundReportRepository foundReports, ClaimRepository claims, MatchRepository matches,
                          ProblemReportRepository problems, ItemHistoryRepository history, EmailLinkRepository links,
                          PhotoService photos, PasswordEncoder passwordEncoder, ApplicationEventPublisher events) {
        this.users = users;
        this.lostReports = lostReports;
        this.foundReports = foundReports;
        this.claims = claims;
        this.matches = matches;
        this.problems = problems;
        this.history = history;
        this.links = links;
        this.photos = photos;
        this.passwordEncoder = passwordEncoder;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public AppUser account(Long userId) {
        return users.findById(userId).orElseThrow();
    }

    @Transactional
    public void changePhone(Long userId, String phone) {
        users.findById(userId).orElseThrow().changePhone(phone);
    }

    /**
     * Removes everything that says who the person was. The empty rows stay, because the other
     * people's claims are linked to them. Returns false if the password is wrong.
     */
    @Transactional
    public boolean delete(Long userId, String password) {
        AppUser user = users.findById(userId).orElseThrow();
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            return false;
        }
        for (Claim claim : claims.findAllOf(userId)) {
            endClaim(claim, userId);
        }
        List<String> photoFiles = new ArrayList<>();
        for (LostReport report : lostReports.findByReporterIdOrderByIdDesc(userId)) {
            matches.findReasonsForLost(report.getId()).forEach(Match::removeReason);
            empty(report, photoFiles);
        }
        for (FoundReport report : foundReports.findByReporterIdOrderByIdDesc(userId)) {
            matches.findReasonsForFound(report.getId()).forEach(Match::removeReason);
            empty(report, photoFiles);
        }
        problems.removeReasonsWrittenBy(userId, ItemReport.REMOVED);
        links.deleteAllOf(userId);
        user.delete();
        afterCommit(() -> photoFiles.forEach(photos::delete));
        return true;
    }

    private void endClaim(Claim claim, Long userId) {
        if (claim.isActive()) {
            AppUser other = claim.getOwner().getId().equals(userId) ? claim.getFinder() : claim.getOwner();
            claim.end();
            history.save(new ItemHistory(claim.getFound().getId(), "Claim ended because an account was deleted"));
            events.publishEvent(new Mail(other.getEmail(), "ClaimIt: a claim has ended",
                    "The other person has deleted their account, so the claim has ended."
                            + " If your report was waiting for this claim, it is open again."));
        }
        claim.removeAnswers();
    }

    private static void empty(ItemReport report, List<String> photoFiles) {
        if (report.getPhoto() != null) {
            photoFiles.add(report.getPhoto());
        }
        report.closeIfNotFinished();
        report.removePrivateDetails();
    }

    /** Files cannot be brought back, so they are deleted only when the database change is certain. */
    private static void afterCommit(Runnable work) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                work.run();
            }
        });
    }
}

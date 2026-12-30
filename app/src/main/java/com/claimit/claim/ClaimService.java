package com.claimit.claim;

import com.claimit.mail.Mail;
import com.claimit.match.Match;
import com.claimit.match.MatchRepository;
import com.claimit.match.MatchResult;
import com.claimit.match.MatchStore;
import com.claimit.report.FoundReport;
import com.claimit.report.ItemHistory;
import com.claimit.report.ItemHistoryRepository;
import com.claimit.report.LostReport;
import com.claimit.report.LostReportRepository;
import com.claimit.report.ReportNotFoundException;
import com.claimit.report.ReturnWay;
import com.claimit.user.AccountPausedException;
import com.claimit.user.AppUser;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ClaimService {

    /** An account reported by this many different people is paused. */
    static final int PEOPLE_TO_PAUSE = 3;

    private final ClaimRepository claims;
    private final ProblemReportRepository problems;
    private final LostReportRepository lostReports;
    private final MatchRepository matches;
    private final MatchStore matchStore;
    private final ItemHistoryRepository history;
    private final ApplicationEventPublisher events;

    public ClaimService(ClaimRepository claims, ProblemReportRepository problems, LostReportRepository lostReports,
                        MatchRepository matches, MatchStore matchStore, ItemHistoryRepository history,
                        ApplicationEventPublisher events) {
        this.claims = claims;
        this.problems = problems;
        this.lostReports = lostReports;
        this.matches = matches;
        this.matchStore = matchStore;
        this.history = history;
        this.events = events;
    }

    /** Likely matches first, then other items of the same kind found nearby, in case matching missed one. */
    @Transactional(readOnly = true)
    public List<PossibleItem> possibleItems(Long lostId, Long userId) {
        LostReport lost = ownLost(lostId, userId);
        if (!lost.isOpen()) {
            return List.of();
        }
        Set<Long> claimed = new HashSet<>(claims.findFoundIdsClaimedBy(userId));
        Set<Long> suggested = new HashSet<>();
        List<PossibleItem> items = new ArrayList<>();
        matches.findForLost(lostId).stream()
                .filter(match -> match.getFound().isOpen() && match.getResult() != MatchResult.UNLIKELY)
                .sorted(Comparator.comparing(Match::getResult))
                .forEach(match -> {
                    suggested.add(match.getFound().getId());
                    items.add(possible(match.getFound(), match.getResult() == MatchResult.LIKELY, claimed));
                });
        matchStore.foundNear(lost).stream()
                .filter(found -> found.getCategory() == lost.getCategory() && !suggested.contains(found.getId()))
                .forEach(found -> items.add(possible(found, false, claimed)));
        return items;
    }

    private static PossibleItem possible(FoundReport found, boolean likely, Set<Long> claimed) {
        return new PossibleItem(found.getId(), found.getCategory().getLabel(), found.getAreaName(),
                found.getDateFound(), likely, claimed.contains(found.getId()));
    }

    @Transactional(readOnly = true)
    public ClaimQuestions questions(Long lostId, Long foundId, Long userId) {
        FoundReport found = claimable(ownLost(lostId, userId), foundId, userId);
        return new ClaimQuestions(found.getCategory().getLabel(), found.getAreaName(), found.getDateFound(),
                found.getQuestion1(), found.getQuestion2());
    }

    @Transactional
    public Long claim(Long lostId, Long foundId, Long userId, ClaimForm form) {
        LostReport lost = ownLost(lostId, userId);
        requireActive(lost.getReporter());
        FoundReport found = claimable(lost, foundId, userId);
        Claim claim = claims.save(new Claim(lost, found, form.getAnswer1(),
                found.getQuestion2() == null ? null : form.getAnswer2()));
        history.save(new ItemHistory(foundId, "Someone claimed the item"));
        mail(found.getReporter(), "someone has claimed the item you found",
                "Someone says the item you found near " + found.getAreaName()
                        + " is theirs. Please read their answers and accept or decline.");
        return claim.getId();
    }

    /** A person can claim only items that passed the place and date filter, and each item only once. */
    private FoundReport claimable(LostReport lost, Long foundId, Long userId) {
        if (!lost.isOpen()) {
            throw new ClaimActionException("The lost report is not open");
        }
        if (claims.findFoundIdsClaimedBy(userId).contains(foundId)) {
            throw new ClaimActionException("This item has already been claimed by the same person");
        }
        return matchStore.foundNear(lost).stream()
                .filter(found -> found.getId().equals(foundId))
                .findFirst()
                .orElseThrow(ReportNotFoundException::new);
    }

    @Transactional(readOnly = true)
    public List<ClaimView> claimsOf(Long userId) {
        return claims.findAllOf(userId).stream().map(claim -> view(claim, userId)).toList();
    }

    @Transactional(readOnly = true)
    public ClaimView view(Long claimId, Long userId) {
        return view(own(claimId, userId), userId);
    }

    private ClaimView view(Claim claim, Long userId) {
        String reason = matches.findByLostIdAndFoundId(claim.getLost().getId(), claim.getFound().getId())
                .map(Match::getReason).orElse(null);
        return ClaimView.of(claim, userId, reason);
    }

    @Transactional
    public void accept(Long claimId, Long userId) {
        Claim claim = asFinder(claimId, userId);
        requireActive(claim.getFinder());
        claim.accept();
        note(claim, "Claim accepted by the finder");
        mail(claim.getOwner(), "the finder accepted your claim",
                "Good news. Please look at the item and confirm that it is yours.");
    }

    @Transactional
    public void decline(Long claimId, Long userId) {
        Claim claim = asFinder(claimId, userId);
        claim.decline();
        note(claim, "Claim declined by the finder");
        mail(claim.getOwner(), "your claim was not accepted",
                "The finder did not think this item is yours. Your lost report stays open.");
    }

    @Transactional
    public void confirm(Long claimId, Long userId) {
        Claim claim = asOwner(claimId, userId);
        requireActive(claim.getOwner());
        claim.confirm();
        note(claim, "Owner confirmed the item");
        if (claim.getFound().getReturnWay() == ReturnWay.SAFE_PLACE) {
            mail(claim.getOwner(), "where to collect your item",
                    "Your item is at: " + claim.getFound().getPlaceNote()
                            + ". Show the photo or the accepted claim on your phone at the counter.");
            mail(claim.getFinder(), "the owner is going to collect the item",
                    "The owner has confirmed the item and knows where you left it. Thank you for helping.");
        } else {
            mail(claim.getOwner(), "contact details of the finder", contactText(claim.getFinder()));
            mail(claim.getFinder(), "contact details of the owner", contactText(claim.getOwner()));
        }
    }

    private static String contactText(AppUser other) {
        return "You can reach " + other.getName() + " at " + other.getContact()
                + ". Please meet in a public place in the daytime."
                + " If the item is a phone, ask the owner to unlock it before handing it over.";
    }

    @Transactional
    public void notMine(Long claimId, Long userId) {
        Claim claim = asOwner(claimId, userId);
        claim.notMine();
        note(claim, "Claim ended: not the right item");
        mail(claim.getFinder(), "the item is still waiting for its owner",
                "The person who claimed it says it is not theirs. Your report is open again.");
    }

    @Transactional
    public void markReturned(Long claimId, Long userId) {
        Claim claim = own(claimId, userId);
        claim.markReturned(claim.getOwner().getId().equals(userId));
        if (claim.getStatus() == ClaimStatus.RETURNED) {
            note(claim, "Returned to the owner");
        }
    }

    /** Puts the claim on hold at once. Nobody has to approve it. */
    @Transactional
    public void reportProblem(Long claimId, Long userId, String reason) {
        Claim claim = own(claimId, userId);
        claim.hold(userId);
        AppUser other = claim.getOwner().getId().equals(userId) ? claim.getFinder() : claim.getOwner();
        problems.saveAndFlush(new ProblemReport(claimId, userId, other.getId(), reason.trim()));
        note(claim, "Claim put on hold");
        mail(other, "a claim is on hold", "The other person reported a problem, so the claim is on hold."
                + " If something serious has happened, please contact the police.");
        if (!other.isPaused() && problems.countPeopleWhoReported(other.getId()) >= PEOPLE_TO_PAUSE) {
            other.pause();
            mail(other, "your account is paused", "Several people reported problems with your claims or reports."
                    + " If this is a mistake, reply to this email.");
        }
    }

    @Transactional
    public void resume(Long claimId, Long userId) {
        Claim claim = own(claimId, userId);
        claim.resume(userId);
        note(claim, "Claim continued");
    }

    /** The photo file, but only for the owner and only after the claim is accepted. */
    @Transactional(readOnly = true)
    public String photo(Long claimId, Long userId) {
        Claim claim = asOwner(claimId, userId);
        if (!claim.isPhotoVisibleToOwner() || claim.getFound().getPhoto() == null) {
            throw new ReportNotFoundException();
        }
        return claim.getFound().getPhoto();
    }

    private LostReport ownLost(Long lostId, Long userId) {
        return lostReports.findByIdAndReporterId(lostId, userId).orElseThrow(ReportNotFoundException::new);
    }

    private Claim own(Long claimId, Long userId) {
        return claims.findById(claimId)
                .filter(claim -> claim.getOwner().getId().equals(userId) || claim.getFinder().getId().equals(userId))
                .orElseThrow(ReportNotFoundException::new);
    }

    private Claim asFinder(Long claimId, Long userId) {
        return claims.findById(claimId).filter(claim -> claim.getFinder().getId().equals(userId))
                .orElseThrow(ReportNotFoundException::new);
    }

    private Claim asOwner(Long claimId, Long userId) {
        return claims.findById(claimId).filter(claim -> claim.getOwner().getId().equals(userId))
                .orElseThrow(ReportNotFoundException::new);
    }

    private static void requireActive(AppUser user) {
        if (user.isPaused()) {
            throw new AccountPausedException();
        }
    }

    private void note(Claim claim, String event) {
        history.save(new ItemHistory(claim.getFound().getId(), event));
    }

    private void mail(AppUser to, String subject, String text) {
        events.publishEvent(new Mail(to.getEmail(), "ClaimIt: " + subject, text));
    }
}

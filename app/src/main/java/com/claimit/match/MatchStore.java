package com.claimit.match;

import com.claimit.mail.Mail;
import com.claimit.report.Colour;
import com.claimit.report.FoundReport;
import com.claimit.report.FoundReportRepository;
import com.claimit.report.ItemReport;
import com.claimit.report.LostReport;
import com.claimit.report.LostReportRepository;
import com.claimit.report.ReportSaved.Kind;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The database side of matching. Kept apart so that no database connection waits for the AI. */
@Service
public class MatchStore {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH);
    private static final int MAX_SEARCH_KM = 100;
    private static final double KM_PER_DEGREE = 111.0;

    private final LostReportRepository lostReports;
    private final FoundReportRepository foundReports;
    private final MatchRepository matches;
    private final TextMeaning meaning;
    private final ApplicationEventPublisher events;

    /** A new report and the reports from the other side that passed the filter. */
    public record Work(ItemMatcher.Item item, List<ItemMatcher.Item> candidates) {
    }

    public MatchStore(LostReportRepository lostReports, FoundReportRepository foundReports,
                      MatchRepository matches, TextMeaning meaning, ApplicationEventPublisher events) {
        this.lostReports = lostReports;
        this.foundReports = foundReports;
        this.matches = matches;
        this.meaning = meaning;
        this.events = events;
    }

    @Transactional
    public Optional<Work> prepare(Kind kind, Long id) {
        return kind == Kind.LOST
                ? lostReports.findById(id).filter(ItemReport::isOpen)
                        .map(lost -> new Work(item(lost.getId(), lost), foundNear(lost).stream()
                                .filter(found -> !matches.existsByLostIdAndFoundId(lost.getId(), found.getId()))
                                .map(found -> item(found.getId(), found)).toList()))
                : foundReports.findById(id).filter(ItemReport::isOpen)
                        .map(found -> new Work(item(found.getId(), found), lostNear(found).stream()
                                .filter(lost -> !matches.existsByLostIdAndFoundId(lost.getId(), found.getId()))
                                .map(lost -> item(lost.getId(), lost)).toList()));
    }

    /** Open found reports that this lost report could match by date and place. */
    @Transactional(readOnly = true)
    public List<FoundReport> foundNear(LostReport lost) {
        double[] box = box(lost, lost.getSearchDistanceKm());
        ItemFacts facts = facts(lost.getId(), lost);
        return foundReports.findCandidates(lost.getReporter().getId(),
                        lost.getDateLost().minusDays(MatchFilter.DAYS_OF_DOUBT), box[0], box[1], box[2], box[3])
                .stream()
                .filter(found -> MatchFilter.canMatch(facts, lost.getSearchDistanceKm(), facts(found.getId(), found)))
                .toList();
    }

    private List<LostReport> lostNear(FoundReport found) {
        double[] box = box(found, MAX_SEARCH_KM);
        ItemFacts facts = facts(found.getId(), found);
        return lostReports.findCandidates(found.getReporter().getId(),
                        found.getDateFound().plusDays(MatchFilter.DAYS_OF_DOUBT), box[0], box[1], box[2], box[3])
                .stream()
                .filter(lost -> MatchFilter.canMatch(facts(lost.getId(), lost), lost.getSearchDistanceKm(), facts))
                .toList();
    }

    @Transactional
    public void save(Kind kind, Long id, List<Suggestion> suggestions) {
        if (kind == Kind.LOST) {
            LostReport lost = lostReports.findById(id).orElseThrow();
            long likely = suggestions.stream()
                    .filter(suggestion -> store(lost, foundReports.findById(suggestion.candidateId()), suggestion))
                    .count();
            if (likely > 0) {
                tellOwner(lost, likely + (likely == 1 ? " found item looks" : " found items look")
                        + " similar to what you lost.");
            }
        } else {
            FoundReport found = foundReports.findById(id).orElseThrow();
            for (Suggestion suggestion : suggestions) {
                lostReports.findById(suggestion.candidateId())
                        .filter(lost -> store(lost, Optional.of(found), suggestion))
                        .ifPresent(lost -> tellOwner(lost, "An item similar to the one you reported was found near "
                                + found.getAreaName() + " on " + DAY.format(found.getDateFound()) + ". Is it yours?"));
            }
        }
    }

    /** Returns true if this is a new, likely match between two reports that are still open. */
    private boolean store(LostReport lost, Optional<FoundReport> found, Suggestion suggestion) {
        if (found.isEmpty() || !lost.isOpen() || !found.get().isOpen()
                || matches.existsByLostIdAndFoundId(lost.getId(), found.get().getId())) {
            return false;
        }
        matches.save(new Match(lost, found.get(), suggestion));
        return suggestion.verdict().result() == MatchResult.LIKELY;
    }

    /** Only the area and date are mentioned. The other details stay hidden. */
    private void tellOwner(LostReport lost, String text) {
        events.publishEvent(new Mail(lost.getReporter().getEmail(), "ClaimIt: this could be yours",
                text + " Log in and answer the finder's question to claim it."));
    }

    private ItemMatcher.Item item(Long id, ItemReport report) {
        ItemFacts facts = facts(id, report);
        if (report.getEmbedding() == null) {
            report.setEmbedding(Similarity.toBytes(meaning.of(facts.textForMeaning())));
        }
        return new ItemMatcher.Item(facts, Similarity.fromBytes(report.getEmbedding()));
    }

    static ItemFacts facts(Long id, ItemReport report) {
        return new ItemFacts(id, report.getCategory().getLabel(),
                report.getColour() == Colour.NOT_SURE ? null : report.getColour().getLabel(),
                report.getBrand(), report.getNameOnItem(), report.getDescription(),
                report instanceof LostReport lost ? lost.getDateLost() : ((FoundReport) report).getDateFound(),
                report.getLatitude(), report.getLongitude());
    }

    /** South, north, west and east edges of a square around the pin. */
    private static double[] box(ItemReport report, int km) {
        double up = km / KM_PER_DEGREE;
        double across = km / (KM_PER_DEGREE * Math.cos(Math.toRadians(report.getLatitude())));
        return new double[] {report.getLatitude() - up * 1.01, report.getLatitude() + up * 1.01,
                report.getLongitude() - across * 1.01, report.getLongitude() + across * 1.01};
    }
}

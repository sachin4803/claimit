package com.claimit.report;

import com.claimit.lifecycle.WaitingRules;
import com.claimit.photo.PhotoService;
import com.claimit.report.ReportSaved.Kind;
import com.claimit.user.AccountPausedException;
import com.claimit.user.AppUser;
import com.claimit.user.AppUserRepository;
import java.util.List;
import java.util.function.Function;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/** Every method that takes a report id also takes the user id, so nobody can reach another person's report. */
@Service
public class ReportService {

    private static final int PAGE_SIZE = 20;

    private final LostReportRepository lostReports;
    private final FoundReportRepository foundReports;
    private final ItemHistoryRepository history;
    private final AppUserRepository users;
    private final PhotoService photos;
    private final ApplicationEventPublisher events;

    public ReportService(LostReportRepository lostReports, FoundReportRepository foundReports,
                         ItemHistoryRepository history, AppUserRepository users, PhotoService photos,
                         ApplicationEventPublisher events) {
        this.lostReports = lostReports;
        this.foundReports = foundReports;
        this.history = history;
        this.users = users;
        this.photos = photos;
        this.events = events;
    }

    public void reportLost(Long userId, LostForm form, MultipartFile photo) {
        AppUser reporter = activeUser(userId);
        LostReport saved = saveWithPhoto(photo, name -> lostReports.save(new LostReport(reporter, form, name)));
        events.publishEvent(new ReportSaved(Kind.LOST, saved.getId()));
    }

    public void reportFound(Long userId, FoundForm form, MultipartFile photo) {
        AppUser reporter = activeUser(userId);
        FoundReport saved = saveWithPhoto(photo, name -> foundReports.save(new FoundReport(reporter, form, name)));
        history.save(new ItemHistory(saved.getId(), "Reported as found"));
        events.publishEvent(new ReportSaved(Kind.FOUND, saved.getId()));
    }

    /** If the report cannot be saved, its photo is removed again so no stray files are left behind. */
    private <T> T saveWithPhoto(MultipartFile photo, Function<String, T> save) {
        String name = photos.store(photo);
        try {
            return save.apply(name);
        } catch (RuntimeException e) {
            photos.delete(name);
            throw e;
        }
    }

    private AppUser activeUser(Long userId) {
        AppUser user = users.findById(userId).orElseThrow();
        if (user.isPaused()) {
            throw new AccountPausedException();
        }
        return user;
    }

    public Slice<FoundSummary> publicFoundItems(int page) {
        return foundReports.findSummaries(ReportStatus.OPEN, PageRequest.of(page, PAGE_SIZE));
    }

    public List<LostReport> lostBy(Long userId) {
        return lostReports.findByReporterIdOrderByIdDesc(userId);
    }

    public List<FoundReport> foundBy(Long userId) {
        return foundReports.findByReporterIdOrderByIdDesc(userId);
    }

    public LostReport lost(Long id, Long userId) {
        return lostReports.findByIdAndReporterId(id, userId).orElseThrow(ReportNotFoundException::new);
    }

    public FoundReport found(Long id, Long userId) {
        return foundReports.findByIdAndReporterId(id, userId).orElseThrow(ReportNotFoundException::new);
    }

    @Transactional
    public void closeLost(Long id, Long userId) {
        LostReport report = lost(id, userId);
        if (report.isOpen()) {
            report.close();
        }
    }

    @Transactional
    public void closeFound(Long id, Long userId) {
        FoundReport report = found(id, userId);
        if (report.isOpen()) {
            report.close();
            history.save(new ItemHistory(id, "Report closed by the finder"));
        }
    }

    /** "Yes, keep looking", or opening a closed report again while its details still exist. */
    @Transactional
    public void keepLostOpen(Long id, Long userId) {
        activeUser(userId);
        LostReport report = lost(id, userId);
        if (canStayOpen(report)) {
            report.keepOpen(WaitingRules.LOST_OPEN_DAYS);
            events.publishEvent(new ReportSaved(Kind.LOST, id));
        }
    }

    @Transactional
    public void keepFoundOpen(Long id, Long userId) {
        activeUser(userId);
        FoundReport report = found(id, userId);
        if (canStayOpen(report)) {
            report.keepOpen(WaitingRules.FOUND_OPEN_DAYS);
            history.save(new ItemHistory(id, "Kept open by the finder"));
            events.publishEvent(new ReportSaved(Kind.FOUND, id));
        }
    }

    private static boolean canStayOpen(ItemReport report) {
        return (report.isOpen() || report.getStatus() == ReportStatus.CLOSED) && !report.isDetailsRemoved();
    }

    @Transactional
    public void moveFound(Long id, Long userId, String newPlace) {
        FoundReport report = found(id, userId);
        if (report.isOpen() || report.getStatus() == ReportStatus.CLAIMED) {
            report.moveTo(newPlace);
            history.save(new ItemHistory(id, "Moved to another place by the finder"));
        }
    }

    public String lostPhoto(Long id, Long userId) {
        return requirePhoto(lost(id, userId));
    }

    public String foundPhoto(Long id, Long userId) {
        return requirePhoto(found(id, userId));
    }

    private static String requirePhoto(ItemReport report) {
        if (report.getPhoto() == null) {
            throw new ReportNotFoundException();
        }
        return report.getPhoto();
    }
}

package com.claimit.web;

import com.claimit.photo.InvalidPhotoException;
import com.claimit.photo.PhotoService;
import com.claimit.report.Category;
import com.claimit.report.Colour;
import com.claimit.report.FoundForm;
import com.claimit.report.ItemForm;
import com.claimit.report.LostForm;
import com.claimit.report.ReportService;
import com.claimit.report.ReturnWay;
import com.claimit.report.SensitiveText;
import com.claimit.user.LoggedInUser;
import jakarta.validation.Valid;
import java.time.LocalDate;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

/** Pages for logged-in people: report an item and look after your own reports. */
@Controller
public class ReportController {

    static final String SENSITIVE_MESSAGE =
            "Please remove Aadhaar, PAN, bank card or IMEI numbers";

    private static final int MAX_PLACE = 200;

    private final ReportService reports;
    private final PhotoService photos;

    public ReportController(ReportService reports, PhotoService photos) {
        this.reports = reports;
        this.photos = photos;
    }

    @ModelAttribute("categories")
    public Category[] categories() {
        return Category.values();
    }

    @ModelAttribute("colours")
    public Colour[] colours() {
        return Colour.values();
    }

    @ModelAttribute("returnWays")
    public ReturnWay[] returnWays() {
        return ReturnWay.values();
    }

    @ModelAttribute("today")
    public LocalDate today() {
        return LocalDate.now();
    }

    @GetMapping("/lost/new")
    public String lostForm(@ModelAttribute("form") LostForm form) {
        return "report-lost";
    }

    @PostMapping("/lost")
    public String reportLost(@Valid @ModelAttribute("form") LostForm form, BindingResult result,
                             @RequestParam(name = "photo", required = false) MultipartFile photo,
                             @AuthenticationPrincipal LoggedInUser me, Model model) {
        rejectSensitiveText(form, result);
        if (result.hasErrors()) {
            return "report-lost";
        }
        try {
            reports.reportLost(me.getId(), form, photo);
        } catch (InvalidPhotoException e) {
            model.addAttribute("photoError", e.getMessage());
            return "report-lost";
        }
        return "redirect:/my-reports?saved";
    }

    @GetMapping("/found/new")
    public String foundForm(@ModelAttribute("form") FoundForm form) {
        return "report-found";
    }

    @PostMapping("/found")
    public String reportFound(@Valid @ModelAttribute("form") FoundForm form, BindingResult result,
                              @RequestParam(name = "photo", required = false) MultipartFile photo,
                              @AuthenticationPrincipal LoggedInUser me, Model model) {
        rejectSensitiveText(form, result);
        rejectIfSensitive(result, "question1", form.getQuestion1());
        rejectIfSensitive(result, "question2", form.getQuestion2());
        if (form.getReturnWay() == ReturnWay.SAFE_PLACE) {
            if (form.getPlaceNote() == null || form.getPlaceNote().isBlank()) {
                result.rejectValue("placeNote", "missing", "Please say where you left it");
            } else {
                rejectIfSensitive(result, "placeNote", form.getPlaceNote());
            }
        }
        if (result.hasErrors()) {
            return "report-found";
        }
        try {
            reports.reportFound(me.getId(), form, photo);
        } catch (InvalidPhotoException e) {
            model.addAttribute("photoError", e.getMessage());
            return "report-found";
        }
        return "redirect:/my-reports?saved";
    }

    @GetMapping("/my-reports")
    public String myReports(@AuthenticationPrincipal LoggedInUser me, Model model) {
        model.addAttribute("lostReports", reports.lostBy(me.getId()));
        model.addAttribute("foundReports", reports.foundBy(me.getId()));
        return "my-reports";
    }

    @PostMapping("/lost/{id}/close")
    public String closeLost(@PathVariable("id") Long id, @AuthenticationPrincipal LoggedInUser me) {
        reports.closeLost(id, me.getId());
        return "redirect:/my-reports?closed";
    }

    @PostMapping("/found/{id}/close")
    public String closeFound(@PathVariable("id") Long id, @AuthenticationPrincipal LoggedInUser me) {
        reports.closeFound(id, me.getId());
        return "redirect:/my-reports?closed";
    }

    @PostMapping("/lost/{id}/keep-open")
    public String keepLostOpen(@PathVariable("id") Long id, @AuthenticationPrincipal LoggedInUser me) {
        reports.keepLostOpen(id, me.getId());
        return "redirect:/my-reports?kept";
    }

    @PostMapping("/found/{id}/keep-open")
    public String keepFoundOpen(@PathVariable("id") Long id, @AuthenticationPrincipal LoggedInUser me) {
        reports.keepFoundOpen(id, me.getId());
        return "redirect:/my-reports?kept";
    }

    @PostMapping("/found/{id}/move")
    public String moveFound(@PathVariable("id") Long id, @RequestParam(name = "place") String place,
                            @AuthenticationPrincipal LoggedInUser me) {
        if (place.isBlank() || place.length() > MAX_PLACE || SensitiveText.isPresentIn(place)) {
            return "redirect:/my-reports?badPlace";
        }
        reports.moveFound(id, me.getId(), place);
        return "redirect:/my-reports?moved";
    }

    @GetMapping("/lost/{id}/photo")
    public ResponseEntity<Resource> lostPhoto(@PathVariable("id") Long id, @AuthenticationPrincipal LoggedInUser me) {
        return photo(reports.lostPhoto(id, me.getId()));
    }

    @GetMapping("/found/{id}/photo")
    public ResponseEntity<Resource> foundPhoto(@PathVariable("id") Long id, @AuthenticationPrincipal LoggedInUser me) {
        return photo(reports.foundPhoto(id, me.getId()));
    }

    private ResponseEntity<Resource> photo(String name) {
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_JPEG)
                .cacheControl(CacheControl.noStore())
                .body(photos.load(name));
    }

    private static void rejectSensitiveText(ItemForm form, BindingResult result) {
        rejectIfSensitive(result, "description", form.getDescription());
        rejectIfSensitive(result, "nameOnItem", form.getNameOnItem());
        rejectIfSensitive(result, "brand", form.getBrand());
        rejectIfSensitive(result, "areaName", form.getAreaName());
    }

    private static void rejectIfSensitive(BindingResult result, String field, String text) {
        if (SensitiveText.isPresentIn(text)) {
            result.rejectValue(field, "sensitive", SENSITIVE_MESSAGE);
        }
    }
}

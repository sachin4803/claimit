package com.claimit.web;

import com.claimit.claim.ClaimForm;
import com.claimit.claim.ClaimQuestions;
import com.claimit.claim.ClaimService;
import com.claimit.photo.PhotoService;
import com.claimit.report.SensitiveText;
import com.claimit.user.LoggedInUser;
import jakarta.validation.Valid;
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

/** Possible matches, claims and the way back to the owner. */
@Controller
public class ClaimController {

    private static final int MAX_REASON = 300;

    private final ClaimService claims;
    private final PhotoService photos;

    public ClaimController(ClaimService claims, PhotoService photos) {
        this.claims = claims;
        this.photos = photos;
    }

    @GetMapping("/lost/{id}/matches")
    public String matches(@PathVariable("id") Long id, @AuthenticationPrincipal LoggedInUser me, Model model) {
        model.addAttribute("lostId", id);
        model.addAttribute("items", claims.possibleItems(id, me.getId()));
        return "matches";
    }

    @GetMapping("/lost/{id}/claim/{foundId}")
    public String claimForm(@PathVariable("id") Long id, @PathVariable("foundId") Long foundId,
                            @ModelAttribute("form") ClaimForm form,
                            @AuthenticationPrincipal LoggedInUser me, Model model) {
        return showQuestions(id, foundId, claims.questions(id, foundId, me.getId()), model);
    }

    @PostMapping("/lost/{id}/claim/{foundId}")
    public String claim(@PathVariable("id") Long id, @PathVariable("foundId") Long foundId,
                        @Valid @ModelAttribute("form") ClaimForm form, BindingResult result,
                        @AuthenticationPrincipal LoggedInUser me, Model model) {
        ClaimQuestions questions = claims.questions(id, foundId, me.getId());
        if (questions.question2() != null && (form.getAnswer2() == null || form.getAnswer2().isBlank())) {
            result.rejectValue("answer2", "missing", "Please answer this question");
        }
        if (SensitiveText.isPresentIn(form.getAnswer1())) {
            result.rejectValue("answer1", "sensitive", ReportController.SENSITIVE_MESSAGE);
        }
        if (SensitiveText.isPresentIn(form.getAnswer2())) {
            result.rejectValue("answer2", "sensitive", ReportController.SENSITIVE_MESSAGE);
        }
        if (result.hasErrors()) {
            return showQuestions(id, foundId, questions, model);
        }
        return "redirect:/claims/" + claims.claim(id, foundId, me.getId(), form);
    }

    private static String showQuestions(Long lostId, Long foundId, ClaimQuestions questions, Model model) {
        model.addAttribute("lostId", lostId);
        model.addAttribute("foundId", foundId);
        model.addAttribute("questions", questions);
        return "claim-new";
    }

    @GetMapping("/claims")
    public String myClaims(@AuthenticationPrincipal LoggedInUser me, Model model) {
        model.addAttribute("claims", claims.claimsOf(me.getId()));
        return "claims";
    }

    @GetMapping("/claims/{id}")
    public String claim(@PathVariable("id") Long id, @AuthenticationPrincipal LoggedInUser me, Model model) {
        model.addAttribute("claim", claims.view(id, me.getId()));
        return "claim";
    }

    @GetMapping("/claims/{id}/photo")
    public ResponseEntity<Resource> photo(@PathVariable("id") Long id, @AuthenticationPrincipal LoggedInUser me) {
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_JPEG)
                .cacheControl(CacheControl.noStore())
                .body(photos.load(claims.photo(id, me.getId())));
    }

    @PostMapping("/claims/{id}/accept")
    public String accept(@PathVariable("id") Long id, @AuthenticationPrincipal LoggedInUser me) {
        claims.accept(id, me.getId());
        return backTo(id);
    }

    @PostMapping("/claims/{id}/decline")
    public String decline(@PathVariable("id") Long id, @AuthenticationPrincipal LoggedInUser me) {
        claims.decline(id, me.getId());
        return backTo(id);
    }

    @PostMapping("/claims/{id}/confirm")
    public String confirm(@PathVariable("id") Long id, @AuthenticationPrincipal LoggedInUser me) {
        claims.confirm(id, me.getId());
        return backTo(id);
    }

    @PostMapping("/claims/{id}/not-mine")
    public String notMine(@PathVariable("id") Long id, @AuthenticationPrincipal LoggedInUser me) {
        claims.notMine(id, me.getId());
        return backTo(id);
    }

    @PostMapping("/claims/{id}/returned")
    public String returned(@PathVariable("id") Long id, @AuthenticationPrincipal LoggedInUser me) {
        claims.markReturned(id, me.getId());
        return backTo(id);
    }

    @PostMapping("/claims/{id}/problem")
    public String problem(@PathVariable("id") Long id, @RequestParam(name = "reason") String reason,
                          @AuthenticationPrincipal LoggedInUser me) {
        if (reason.isBlank()) {
            return backTo(id);
        }
        claims.reportProblem(id, me.getId(), reason.length() > MAX_REASON ? reason.substring(0, MAX_REASON) : reason);
        return backTo(id);
    }

    @PostMapping("/claims/{id}/resume")
    public String resume(@PathVariable("id") Long id, @AuthenticationPrincipal LoggedInUser me) {
        claims.resume(id, me.getId());
        return backTo(id);
    }

    private static String backTo(Long claimId) {
        return "redirect:/claims/" + claimId;
    }
}

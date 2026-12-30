package com.claimit.web;

import com.claimit.report.ReportService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class PublicController {

    private static final int LAST_PAGE = 500;

    private final ReportService reports;

    public PublicController(ReportService reports) {
        this.reports = reports;
    }

    @GetMapping("/")
    public String home() {
        return "home";
    }

    @GetMapping("/found-items")
    public String foundItems(@RequestParam(name = "page", defaultValue = "0") int page, Model model) {
        int safePage = Math.clamp(page, 0, LAST_PAGE);
        model.addAttribute("items", reports.publicFoundItems(safePage));
        model.addAttribute("page", safePage);
        return "found-items";
    }
}

package com.civicissue.Controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    @GetMapping("/")
    @CrossOrigin(origins = "*")
    public String home() {
        return "redirect:/register.html";
    }

    @GetMapping("/login")
    public String loginPage() {
        return "redirect:/login.html";
    }

    @GetMapping("/dashboard")
    public String dashboard() {
        return "redirect:/dashboard.html";
    }

    @GetMapping("/report-issue")
    public String reportIssue() {
        return "redirect:/report-issue.html";
    }

    @GetMapping("/issue-details")
    public String issueDetails() {
        return "redirect:/issue-details.html";
    }

    @GetMapping("/admin-panel")
    public String adminPanel() {
        return "redirect:/admin-panel.html";
    }

    @GetMapping("/public-dashboard")
    public String publicDashboard() {
        return "redirect:/public-dashboard.html";
    }

    @GetMapping("/profile")
    public String profile() {
        return "redirect:/profile.html";
    }
}

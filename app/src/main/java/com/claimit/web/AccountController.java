package com.claimit.web;

import com.claimit.account.AccountService;
import com.claimit.account.EmailLinkService;
import com.claimit.user.LoggedInUser;
import com.claimit.user.RegisterForm;
import com.claimit.user.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** Sign-up, login, email links and the account page. */
@Controller
public class AccountController {

    private final UserService users;
    private final EmailLinkService emailLinks;
    private final AccountService accounts;

    public AccountController(UserService users, EmailLinkService emailLinks, AccountService accounts) {
        this.users = users;
        this.emailLinks = emailLinks;
        this.accounts = accounts;
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/register")
    public String registerForm(@ModelAttribute("form") RegisterForm form) {
        return "register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("form") RegisterForm form, BindingResult result) {
        if (UserService.isPasswordTooLong(form.getPassword())) {
            result.rejectValue("password", "too.long", "This password is too long");
        }
        if (result.hasErrors()) {
            return "register";
        }
        if (!users.register(form)) {
            result.rejectValue("email", "taken", "This email already has an account. Please log in instead.");
            return "register";
        }
        if (users.isEmailConfirmationNeeded()) {
            emailLinks.sendConfirmLink(form.getEmail());
            return "redirect:/login?checkEmail";
        }
        return "redirect:/login?registered";
    }

    /** Only shows a button. Some email programs open links by themselves, and that must not use up the link. */
    @GetMapping("/confirm-email")
    public String confirmEmailPage(@RequestParam(name = "secret", defaultValue = "") String secret, Model model) {
        model.addAttribute("secret", secret);
        return "confirm-email";
    }

    @PostMapping("/confirm-email")
    public String confirmEmail(@RequestParam(name = "secret") String secret) {
        return emailLinks.confirmEmail(secret) ? "redirect:/login?confirmed" : "redirect:/confirm-email/again?expired";
    }

    @GetMapping("/confirm-email/again")
    public String confirmAgainPage() {
        return "confirm-again";
    }

    @PostMapping("/confirm-email/again")
    public String confirmAgain(@RequestParam(name = "email") String email) {
        emailLinks.sendConfirmLink(email);
        return "redirect:/login?checkEmail";
    }

    @GetMapping("/forgot-password")
    public String forgotPasswordPage() {
        return "forgot-password";
    }

    @PostMapping("/forgot-password")
    public String forgotPassword(@RequestParam(name = "email") String email) {
        emailLinks.sendPasswordLink(email);
        return "redirect:/login?checkEmail";
    }

    @GetMapping("/new-password")
    public String newPasswordPage(@RequestParam(name = "secret", defaultValue = "") String secret, Model model) {
        model.addAttribute("secret", secret);
        return "new-password";
    }

    @PostMapping("/new-password")
    public String newPassword(@RequestParam(name = "secret") String secret,
                              @RequestParam(name = "password") String password, Model model) {
        String problem = UserService.problemWith(password);
        if (problem != null) {
            model.addAttribute("secret", secret);
            model.addAttribute("problem", problem);
            return "new-password";
        }
        return emailLinks.changePassword(secret, password)
                ? "redirect:/login?passwordChanged" : "redirect:/forgot-password?expired";
    }

    @GetMapping("/account")
    public String account(@AuthenticationPrincipal LoggedInUser me, Model model) {
        model.addAttribute("account", accounts.account(me.getId()));
        return "account";
    }

    @PostMapping("/account/phone")
    public String changePhone(@RequestParam(name = "phone", defaultValue = "") String phone,
                              @AuthenticationPrincipal LoggedInUser me) {
        if (!phone.matches(RegisterForm.PHONE)) {
            return "redirect:/account?badPhone";
        }
        accounts.changePhone(me.getId(), phone);
        return "redirect:/account?saved";
    }

    @PostMapping("/account/delete")
    public String delete(@RequestParam(name = "password") String password, @AuthenticationPrincipal LoggedInUser me,
                         HttpServletRequest request, HttpServletResponse response) {
        if (!accounts.delete(me.getId(), password)) {
            return "redirect:/account?wrongPassword";
        }
        new SecurityContextLogoutHandler().logout(request, response, null);
        return "redirect:/login?deleted";
    }
}

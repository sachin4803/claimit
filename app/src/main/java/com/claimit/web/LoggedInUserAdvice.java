package com.claimit.web;

import com.claimit.user.LoggedInUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Makes the logged-in person available to every page as "me" (empty for visitors). */
@ControllerAdvice
public class LoggedInUserAdvice {

    @ModelAttribute("me")
    public LoggedInUser me(@AuthenticationPrincipal LoggedInUser user) {
        return user;
    }
}

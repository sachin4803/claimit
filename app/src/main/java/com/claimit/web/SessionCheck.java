package com.claimit.web;

import com.claimit.user.AppUserRepository;
import com.claimit.user.LoggedInUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/** Logs a person out at once if their account was paused or deleted, or their password was changed. */
@Component
public class SessionCheck implements HandlerInterceptor {

    private final AppUserRepository users;

    public SessionCheck(AppUserRepository users) {
        this.users = users;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        Authentication person = SecurityContextHolder.getContext().getAuthentication();
        if (person != null && person.getPrincipal() instanceof LoggedInUser me
                && users.findById(me.getId()).filter(me::isStillValid).isEmpty()) {
            new SecurityContextLogoutHandler().logout(request, response, person);
            response.sendRedirect(request.getContextPath() + "/login?ended");
            return false;
        }
        return true;
    }
}

package com.claimit.account;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.util.Locale;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Slows down password guessing. After five wrong passwords for one account from one address, or
 * thirty from one address for any account, that address has to wait.
 */
public class LoginGuard extends OncePerRequestFilter {

    private static final Duration WAIT = Duration.ofMinutes(15);

    private final AttemptLimit perAccount = new AttemptLimit(5, WAIT, Clock.systemUTC());
    private final AttemptLimit perAddress = new AttemptLimit(30, WAIT, Clock.systemUTC());

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        boolean login = "POST".equals(request.getMethod()) && "/login".equals(request.getServletPath());
        if (login && (perAccount.isReached(accountKey(request)) || perAddress.isReached(request.getRemoteAddr()))) {
            response.sendRedirect(request.getContextPath() + "/login?wait");
            return;
        }
        chain.doFilter(request, response);
    }

    public void wrongPassword(HttpServletRequest request) {
        perAccount.add(accountKey(request));
        perAddress.add(request.getRemoteAddr());
    }

    public void loggedIn(HttpServletRequest request) {
        perAccount.forget(accountKey(request));
    }

    private static String accountKey(HttpServletRequest request) {
        String email = request.getParameter("email");
        return (email == null ? "" : email.trim().toLowerCase(Locale.ROOT)) + "|" + request.getRemoteAddr();
    }
}

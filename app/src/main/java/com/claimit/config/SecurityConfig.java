package com.claimit.config;

import com.claimit.account.LoginGuard;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;

@Configuration
public class SecurityConfig {

    private static final String[] PUBLIC_PATHS = {
            "/", "/found-items", "/register", "/login", "/error",
            "/confirm-email", "/confirm-email/again", "/forgot-password", "/new-password",
            "/css/**", "/js/**", "/vendor/**", "/favicon.ico"
    };

    /** Scripts and styles come only from this site; map pictures come from OpenStreetMap. */
    private static final String CONTENT_POLICY =
            "default-src 'self'; img-src 'self' data: blob: https://tile.openstreetmap.org; "
                    + "object-src 'none'; base-uri 'self'; form-action 'self'; frame-ancestors 'none'";

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        // Created here and not as a bean, so that it runs only inside this chain.
        LoginGuard guard = new LoginGuard();
        SavedRequestAwareAuthenticationSuccessHandler goOn = new SavedRequestAwareAuthenticationSuccessHandler();
        goOn.setDefaultTargetUrl("/my-reports");

        http
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(PUBLIC_PATHS).permitAll()
                        .anyRequest().authenticated())
                .addFilterBefore(guard, UsernamePasswordAuthenticationFilter.class)
                .formLogin(form -> form
                        .loginPage("/login")
                        .usernameParameter("email")
                        .successHandler((request, response, person) -> {
                            guard.loggedIn(request);
                            goOn.onAuthenticationSuccess(request, response, person);
                        })
                        .failureHandler((request, response, problem) -> {
                            if (problem instanceof BadCredentialsException) {
                                guard.wrongPassword(request);
                            }
                            response.sendRedirect(request.getContextPath() + "/login?error");
                        }))
                .logout(logout -> logout.logoutSuccessUrl("/"))
                .headers(headers -> headers
                        .contentSecurityPolicy(csp -> csp.policyDirectives(CONTENT_POLICY))
                        // OpenStreetMap needs to see which site is using its map.
                        .referrerPolicy(referrer -> referrer
                                .policy(ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN)));
        return http.build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }
}

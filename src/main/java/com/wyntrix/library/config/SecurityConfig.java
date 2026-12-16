package com.wyntrix.library.config;

import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

import java.io.IOException;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/**
 * Desk sign-in. There is one librarian account, protected by LIBRARY_PASSWORD.
 * If LIBRARY_PASSWORD is not set, a random password is made on each start and
 * printed in the log. LIBRARY_VIEW_PASSWORD adds a read-only "viewer" account.
 *
 * The API uses a session cookie and a CSRF token in the XSRF-TOKEN cookie, which
 * the front end copies into the X-XSRF-TOKEN header on every write request.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private static final Logger log = LoggerFactory.getLogger(SecurityConfig.class);

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        CsrfTokenRequestAttributeHandler csrfHandler = new CsrfTokenRequestAttributeHandler();
        csrfHandler.setCsrfRequestAttributeName(null);

        http
                .csrf(csrf -> csrf
                        .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                        .csrfTokenRequestHandler(csrfHandler))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/login.html", "/assets/**", "/favicon.ico", "/error").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/**").hasAnyRole("LIBRARIAN", "VIEWER")
                        .requestMatchers("/api/**").hasRole("LIBRARIAN")
                        .anyRequest().hasAnyRole("LIBRARIAN", "VIEWER"))
                .formLogin(form -> form
                        .loginPage("/login.html")
                        .loginProcessingUrl("/login")
                        .defaultSuccessUrl("/", true)
                        .failureUrl("/login.html?error")
                        .permitAll())
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login.html?logout")
                        .permitAll())
                .exceptionHandling(handling -> handling
                        .authenticationEntryPoint((request, response, failure) -> {
                            if (request.getRequestURI().startsWith(request.getContextPath() + "/api/")) {
                                writeError(response, HttpServletResponse.SC_UNAUTHORIZED,
                                        "Please sign in to continue.");
                            } else {
                                response.sendRedirect(request.getContextPath() + "/login.html");
                            }
                        })
                        .accessDeniedHandler((request, response, denied) -> {
                            String message = denied instanceof CsrfException
                                    ? "This page was open for too long. Refresh the page and try again."
                                    : "Your account can view the library but cannot change it.";
                            writeError(response, HttpServletResponse.SC_FORBIDDEN, message);
                        }));
        return http.build();
    }

    @Bean
    UserDetailsService userDetailsService(
            @Value("${LIBRARY_PASSWORD:}") String librarianPassword,
            @Value("${LIBRARY_VIEW_PASSWORD:}") String viewerPassword,
            PasswordEncoder passwordEncoder) {
        String password = librarianPassword.isBlank() ? generatedPassword() : librarianPassword;
        if (librarianPassword.isBlank()) {
            log.warn("LIBRARY_PASSWORD is not set. Sign in as librarian with this password: {}", password);
        }
        List<UserDetails> accounts = new ArrayList<>();
        accounts.add(User.withUsername("librarian")
                .password(passwordEncoder.encode(password))
                .roles("LIBRARIAN")
                .build());
        if (!viewerPassword.isBlank()) {
            accounts.add(User.withUsername("viewer")
                    .password(passwordEncoder.encode(viewerPassword))
                    .roles("VIEWER")
                    .build());
        }
        return new InMemoryUserDetailsManager(accounts);
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    private static String generatedPassword() {
        byte[] bytes = new byte[9];
        new SecureRandom().nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static void writeError(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"message\":\"" + message + "\",\"fieldErrors\":{}}");
    }
}


package controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import database.DatabaseConnection;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import java.text.Normalizer;
import java.util.Locale;

import org.springframework.security.web.DefaultRedirectStrategy;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;


@Configuration
public class SecurityConfig implements WebMvcConfigurer {

    @Value("${shms.staff.username}")
    private String staffUsername;

    @Value("${shms.staff.password}")
    private String staffPassword;

    // Password hashing
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // Create the staff account
    @Bean
    public UserDetailsService userDetailsService(
            PasswordEncoder passwordEncoder) {

        if (staffPassword == null || staffPassword.isBlank()) {
            throw new IllegalStateException(
                    "Staff password must be configured.");
        }

        UserDetails staff = User.builder()
                .username(staffUsername)
                .password(passwordEncoder.encode(staffPassword))
                .roles("ADMIN")
                .build();

        return username -> {

            // First, check the staff account
            if (normalize(username).equals(normalize(staffUsername))) {
                return staff;
            }

            // Then, check the guest account in the database
            String sql = """
                SELECT ga.password_hash
                FROM guest_accounts ga
                JOIN guests g ON ga.guest_id = g.guest_id
                WHERE LOWER(g.email) = LOWER(?)
                """;

            try (Connection connection =
                         DatabaseConnection.getConnection();
                 PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setString(1, username);

                try (ResultSet resultSet = statement.executeQuery()) {

                    if (resultSet.next()) {

                        String passwordHash =
                                resultSet.getString("password_hash");

                        return User.builder()
                                .username(username)
                                .password(passwordHash)
                                .roles("GUEST")
                                .build();
                    }
                }

            } catch (SQLException e) {
                throw new UsernameNotFoundException(
                        "Could not authenticate user.", e);
            }

            throw new UsernameNotFoundException(
                    "User not found.");
        };
    }

    // Configure access to website pages
    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        http
                .authorizeHttpRequests(auth -> auth

                        // Public pages
                        .requestMatchers(
                                "/",
                                "/rooms",
                                "/rooms/**",
                                "/booking/**",
                                "/payment/**",
                                "/room-service",
                                "/room-service/**",
                                "/contact",
                                "/staff/login",
                                "/css/**",
                                "/js/**",
                                "/images/**",
                                "/webjars/**",
                                "/favicon.ico",

                                // Anonymous cancellation verification
                                "/booking/cancel/request-code",
                                "/booking/cancel/verify-code",
                                "/booking/cancel/verified"
                        ).permitAll()

                        // Staff pages
                        .requestMatchers("/admin", "/admin/**")
                        .hasRole("ADMIN")

                        // Guest personal account
                        .requestMatchers("/account", "/account/**")
                        .hasRole("GUEST")

                        .anyRequest().permitAll()
                )

                // Login
                .formLogin(form -> form
                        .loginPage("/staff/login")
                        .loginProcessingUrl("/staff/login")
                        .successHandler((request, response, authentication) -> {

                            boolean isGuest = authentication.getAuthorities()
                                    .stream()
                                    .anyMatch(authority ->
                                            authority.getAuthority()
                                                    .equals("ROLE_GUEST"));

                            if (isGuest) {
                                new DefaultRedirectStrategy()
                                        .sendRedirect(request, response, "/account");
                            } else {
                                new DefaultRedirectStrategy()
                                        .sendRedirect(request, response, "/admin");
                            }
                        })
                        .failureUrl("/staff/login?error")
                        .permitAll()
                )

                // Logout
                .logout(logout -> logout
                        .logoutUrl("/staff/logout")
                        .logoutSuccessUrl("/staff/login?logout")
                        .permitAll()
                );

        return http.build();
    }

    // Connect login URL with Thymeleaf page
    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addViewController("/staff/login")
                .setViewName("staff-login");
    }
    // Unicode-safe comparison helper
    @SuppressFBWarnings(
            value = "IMPROPER_UNICODE",
            justification = "Input is normalized with NFKC and lower-cased with Locale.ROOT")
    private static String normalize(String value) {
        return Normalizer.normalize(value, Normalizer.Form.NFKC)
                .toLowerCase(Locale.ROOT);
    }
}


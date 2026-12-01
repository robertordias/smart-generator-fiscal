package br.com.fiscal.config;

import br.com.fiscal.security.RequestAuditFilter;
import br.com.fiscal.security.SessionAuthenticationFilter;
import br.com.fiscal.service.LoginSessionService;
import br.com.fiscal.service.SecurityAuditService;
import br.com.fiscal.service.UserService;

import org.springframework.boot.sql.init.dependency.DependsOnDatabaseInitialization;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;

@Configuration
@org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity
public class SecurityConfig {

    @Bean
    @DependsOnDatabaseInitialization
    public UserDetailsService users(Environment env, UserService users) {
        users.initializeFirstUser(env);
        return users::loadByEmail;
    }

    @Bean
    public BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public java.time.Clock clock() {
        return java.time.Clock.systemUTC();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config)
            throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    @org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(
            name = "APP_AUTH_MODE",
            havingValue = "legacy",
            matchIfMissing = true)
    public SecurityFilterChain chain(
            HttpSecurity http,
            LoginSessionService sessions,
            SecurityAuditService audit,
            br.com.fiscal.security.RequestLimits limits,
            UserService userService)
            throws Exception {
        br.com.fiscal.security.SecurityHeaders.apply(http);
        return http.csrf(csrf -> csrf.disable()) // Cookie-session CSRF is checked by
                // SessionAuthenticationFilter.
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(
                        a ->
                                a.requestMatchers("/api/auth/login", "/api/auth/config", "/health")
                                        .permitAll()
                                        .anyRequest()
                                        .authenticated())
                .addFilterBefore(
                        new SessionAuthenticationFilter(sessions, userService),
                        BasicAuthenticationFilter.class)
                .addFilterBefore(
                        new RequestAuditFilter(audit),
                        org.springframework.security.web.context.SecurityContextHolderFilter.class)
                .addFilterAfter(
                        new br.com.fiscal.security.RateLimitFilter(limits, true),
                        BasicAuthenticationFilter.class)
                .addFilterAfter(
                        new br.com.fiscal.security.RateLimitFilter(limits, false),
                        RequestAuditFilter.class)
                .exceptionHandling(
                        e ->
                                e.authenticationEntryPoint(
                                                (req, res, ex) -> {
                                                    res.setStatus(401);
                                                    res.setContentType("application/json");
                                                    res.getWriter()
                                                            .write(
                                                                    "{\"error\":\"Autenticação"
                                                                            + " necessária\"}");
                                                })
                                        .accessDeniedHandler(
                                                (req, res, ex) -> {
                                                    res.setStatus(403);
                                                    res.setContentType("application/json");
                                                    res.getWriter()
                                                            .write("{\"error\":\"Acesso negado\"}");
                                                }))
                .httpBasic(Customizer.withDefaults())
                .build();
    }
}

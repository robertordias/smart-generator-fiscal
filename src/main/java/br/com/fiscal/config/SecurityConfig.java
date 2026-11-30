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
    public SecurityFilterChain chain(
            HttpSecurity http, LoginSessionService sessions, SecurityAuditService audit)
            throws Exception {
        return http.csrf(csrf -> csrf.disable()) // Cookie-session CSRF is checked by
                // SessionAuthenticationFilter.
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(
                        a ->
                                a.requestMatchers("/api/auth/login", "/health")
                                        .permitAll()
                                        .anyRequest()
                                        .authenticated())
                .addFilterBefore(
                        new SessionAuthenticationFilter(sessions), BasicAuthenticationFilter.class)
                .addFilterBefore(new RequestAuditFilter(audit), SessionAuthenticationFilter.class)
                .httpBasic(Customizer.withDefaults())
                .build();
    }
}

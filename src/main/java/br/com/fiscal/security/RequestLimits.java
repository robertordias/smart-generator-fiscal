package br.com.fiscal.security;

import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.time.*;
import java.util.*;

/** Bounded single-instance limiter. Keycloak adds its own distributed brute-force protection. */
@Component
public class RequestLimits {
    private record Window(Instant until, int count) {}

    private final Map<String, Window> windows = new HashMap<>();
    private final Clock clock;
    private final Environment env;

    public RequestLimits(Clock clock, Environment env) {
        this.clock = clock;
        this.env = env;
    }

    public synchronized boolean allow(String key, int limit) {
        if (!env.getProperty("APP_RATE_LIMIT_ENABLED", Boolean.class, true)) return true;
        Instant now = clock.instant();
        windows.entrySet().removeIf(e -> !e.getValue().until().isAfter(now));
        if (windows.size() >= 10000 && !windows.containsKey(key)) return false;
        var current = windows.getOrDefault(key, new Window(now.plusSeconds(60), 0));
        if (current.count() >= limit) return false;
        windows.put(key, new Window(current.until(), current.count() + 1));
        return true;
    }
}

package br.com.fiscal.dto.response;

import java.time.Instant;

public record SessionResponse(UserResponse user, Instant expiresAt, String csrfToken) {
    @Override
    public String toString() {
        return "SessionResponse[user="
                + user
                + ", expiresAt="
                + expiresAt
                + ", csrfToken=[PROTECTED]]";
    }
}

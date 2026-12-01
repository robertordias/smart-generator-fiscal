package br.com.fiscal;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.function.Executable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.server.ResponseStatusException;

/** Method-security denial now uses Spring's AccessDeniedException; HTTP remains 403. */
final class SecurityAssertions {
    private SecurityAssertions() {}

    static ResponseStatusException statusException(Executable executable) {
        var exception = assertThrows(RuntimeException.class, executable);
        if (exception instanceof ResponseStatusException status) return status;
        if (exception instanceof AccessDeniedException)
            return new ResponseStatusException(HttpStatus.FORBIDDEN);
        throw new AssertionError("Expected a business status or access denial", exception);
    }
}

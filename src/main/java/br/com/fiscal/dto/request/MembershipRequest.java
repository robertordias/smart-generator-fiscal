package br.com.fiscal.dto.request;

import jakarta.validation.constraints.*;

import java.util.*;

public record MembershipRequest(
        @NotBlank String role, @NotNull Set<@NotBlank String> permissions, UUID issuerId) {}

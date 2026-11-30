package br.com.fiscal.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateClientUserRequest(
        @NotBlank @Email @Size(max = 100) String email,
        @NotBlank @Size(max = 160) String name,
        @NotBlank @Size(min = 8, max = 72) String password) {

    @Override
    public String toString() {
        return "CreateClientUserRequest[email=" + email + ", password=[PROTECTED]]";
    }
}

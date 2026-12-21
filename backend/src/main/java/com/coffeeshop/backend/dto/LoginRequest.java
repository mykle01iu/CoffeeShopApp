package com.coffeeshop.backend.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class LoginRequest {
    private String identifier;
    private String email;

    @NotBlank(message = "Mat khau khong duoc de trong")
    private String password;

    @AssertTrue(message = "Can cung cap identifier hoac email")
    public boolean isIdentifierProvided() {
        return (identifier != null && !identifier.isBlank())
                || (email != null && !email.isBlank());
    }
}

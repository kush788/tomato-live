package com.tomato.live.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record LoginRequest(

    @NotBlank
    @Pattern(regexp = "CUSTOMER|RESTAURANT|RIDER|ADMIN")
    String role,

    @NotBlank
    @Size(max = 20)
    String phone,

    @NotBlank
    @Size(min = 8, max = 100)
    String password

) {
}
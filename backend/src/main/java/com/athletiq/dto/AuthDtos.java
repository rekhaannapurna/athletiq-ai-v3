package com.athletiq.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class AuthDtos {

    public record RegisterRequest(
            @NotBlank @Size(min = 2, max = 150) String fullName,
            @NotBlank @Email String email,
            @NotBlank @Size(min = 6, max = 100) String password,
            @NotBlank String role, // ATHLETE, COACH, ADMIN
            String preferredSport,
            String experienceLevel,
            String dominantHand,
            String specialization,
            String qualification
    ) {}

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password
    ) {}

    public record ProfileUpdateRequest(
            String fullName,
            Integer age,
            String preferredSport,
            String experienceLevel,
            String dominantHand,
            Integer heightCm,
            String specialization,
            String qualification,
            Boolean consentGiven
    ) {}
}

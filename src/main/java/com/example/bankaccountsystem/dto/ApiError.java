package com.example.bankaccountsystem.dto;

import java.time.LocalDateTime;

// The JSON body returned when something goes wrong
public record ApiError(
        LocalDateTime timestamp,
        int status,
        String error,
        String message
) {
}

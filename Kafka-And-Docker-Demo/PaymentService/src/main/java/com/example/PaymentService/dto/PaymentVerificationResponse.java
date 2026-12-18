package com.example.PaymentService.dto;

public record PaymentVerificationResponse(

        boolean verified,
        String message

) {
}

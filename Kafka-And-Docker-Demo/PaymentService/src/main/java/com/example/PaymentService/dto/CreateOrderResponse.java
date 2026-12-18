package com.example.PaymentService.dto;

public record CreateOrderResponse(

       String keyId,
       String orderId,
       int amtInPaise,
       String currency,
       String courseId,
       String courseTitle,
       String studentName,
       String email

) {
}

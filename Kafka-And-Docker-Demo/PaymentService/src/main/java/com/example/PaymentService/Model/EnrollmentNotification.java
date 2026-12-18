package com.example.PaymentService.Model;

public record EnrollmentNotification(

        String studentName,
        String email,
        String courseId,
        String courseTitle,
        int amtInPaise,
        String razorpayOrderId,
        String razorpayPaymentId

) {
}

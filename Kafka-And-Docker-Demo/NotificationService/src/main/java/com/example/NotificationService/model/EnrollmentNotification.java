package com.example.NotificationService.model;

import java.time.Instant;

public record EnrollmentNotification(

        String studentName,
        String email,
        String courseId,
        String courseTitle,
        int amtInPaise,
        String razorpayOrderId,
        String razorpayPaymentId,
        Instant paidAt

) {
}

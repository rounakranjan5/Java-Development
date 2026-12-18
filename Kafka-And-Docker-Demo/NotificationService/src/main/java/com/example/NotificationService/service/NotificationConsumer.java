package com.example.NotificationService.service;

import com.example.NotificationService.model.EnrollmentNotification;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
public class NotificationConsumer {

    private final EmailService emailService;

    public NotificationConsumer(EmailService emailService){
        this.emailService=emailService;
    }

    @KafkaListener(topics = "${app.kafka.topic}" , groupId = "notificationservice")
    public void consume(EnrollmentNotification notification){
        System.out.println("Kafka message received: " + notification);
        System.out.println("Sending email to: " + notification.email());

        emailService.sendEnrollmentEmail(notification);

        System.out.println("Email service execution completed");
    }

}

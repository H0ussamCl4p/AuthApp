package com.example.AuthApp.service;

import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private final JavaMailSender mailSender;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void sendOtpEmail(String to, String otp) {
        String subject = "Your OTP Code";
        String body = "Your OTP is: " + otp + "\nIt will expire in 5 minutes.";
        sendEmail(to, subject, body);
    }

    public void sendEmail(String to, String subject, String body) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(to);
        message.setSubject(subject);
        message.setText(body);
        mailSender.send(message);
    }

    public void sendPasswordChangedNotification(String toEmail, String username) {
        String subject = "Your password has been changed";
        String body = "Hello " + username + ",\n\n"
                + "This is a confirmation that your password was successfully changed.\n\n"
                + "If you did not perform this action, please reset your password immediately or contact support.\n\n"
                + "Best regards,\n"
                + "Your AuthApp Team";

        sendEmail(toEmail, subject, body);
    }
}

package com.example.AuthApp.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private final JavaMailSender mailSender;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void sendOtpEmail(String to, String otp) {
        String subject = "Your OTP Code";
        String body = "<html><body>" +
                "<h2>Email Verification</h2>" +
                "<p>Your OTP is:</p>" +
                "<h3 style='color:blue;'>" + otp + "</h3>" +
                "<p>It will expire in <b>5 minutes</b>.</p>" +
                "<br><p>Thank you,<br><i>AuthApp Team</i></p>" +
                "</body></html>";
        sendHtmlEmail(to, subject, body);
    }

    public void sendPasswordChangedNotification(String toEmail, String username) {
        String subject = "Your password has been changed";
        String body = "<html><body>" +
                "<p>Hello <b>" + username + "</b>,</p>" +
                "<p>This is a confirmation that your password was successfully changed.</p>" +
                "<p>If you did not perform this action, please reset your password immediately or contact support.</p>" +
                "<br><p>Best regards,<br><i>AuthApp Team</i></p>" +
                "</body></html>";
        sendHtmlEmail(toEmail, subject, body);
    }

    public void sendHtmlEmail(String to, String subject, String htmlContent) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlContent, true); // true = HTML

            mailSender.send(message);
        } catch (MessagingException e) {
            throw new RuntimeException("Failed to send email: " + e.getMessage(), e);
        }
    }
}

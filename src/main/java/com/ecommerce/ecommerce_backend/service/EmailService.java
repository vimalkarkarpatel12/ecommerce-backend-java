package com.ecommerce.ecommerce_backend.service;

import lombok.RequiredArgsConstructor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    public void sendRegistrationEmail(String toEmail, String name){


        SimpleMailMessage message = new SimpleMailMessage();

        message.setTo(toEmail);
        message.setSubject("Welcome to Our E-Commerce App ");
        message.setText(
                "Hi " + name + ",\n\n" +
                        "Thank you for registering with our platform.\n" +
                        "We are excited to have you onboard!\n\n" +
                        "Happy Shopping 🛍️\n" +
                        "Team E-Commerce"
        );

        mailSender.send(message);


    }
}

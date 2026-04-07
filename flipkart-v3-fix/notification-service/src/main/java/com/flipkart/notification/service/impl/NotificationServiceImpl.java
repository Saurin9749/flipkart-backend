package com.flipkart.notification.service.impl;

import com.flipkart.common.constant.KafkaTopics;
import com.flipkart.common.dto.PagedResponse;
import com.flipkart.common.event.NotificationEvent;
import com.flipkart.notification.config.TwilioConfig;
import com.flipkart.notification.entity.*;
import com.flipkart.notification.repository.NotificationRepository;
import com.flipkart.notification.service.NotificationService;
import com.twilio.rest.api.v2010.account.Message;
import com.twilio.type.PhoneNumber;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final JavaMailSender mailSender;
    private final TwilioConfig twilioConfig;
    @KafkaListener(topics = KafkaTopics.NOTIFICATION_EMAIL, groupId = "notification-service-group")
    public void consumeEmailNotification(NotificationEvent event) {
        log.info("Received email notification: template={} userId={}", event.getTemplate(), event.getUserId());
        String subject = resolveSubject(event.getTemplate());
        String content = resolveContent(event.getTemplate(), event.getPayload());
        sendEmail(event.getUserId(), event.getEmail(), subject, content, event.getTemplate());
    }

    @KafkaListener(topics = KafkaTopics.NOTIFICATION_SMS, groupId = "notification-service-group")
    public void consumeSmsNotification(NotificationEvent event) {
        log.info("Received SMS notification: template={}", event.getTemplate());
        sendSms(event.getUserId(), event.getPhoneNumber(), event.getTemplate(), event.getPayload());
    }

    @KafkaListener(topics = KafkaTopics.USER_REGISTERED, groupId = "notification-service-group")
    public void consumeUserRegistered(NotificationEvent event) {
        String subject = resolveSubject("USER_REGISTERED");
        String content = resolveContent("USER_REGISTERED", event.getPayload());
        sendEmail(event.getUserId(), event.getEmail(), subject, content, "USER_REGISTERED");
    }

    @KafkaListener(topics = KafkaTopics.ORDER_SHIPPED, groupId = "notification-service-group")
    public void consumeOrderShipped(NotificationEvent event) {
        String subject = resolveSubject("ORDER_SHIPPED");
        String content = resolveContent("ORDER_SHIPPED", event.getPayload());
        sendEmail(event.getUserId(), event.getEmail(), subject, content, "ORDER_SHIPPED");
    }

    @KafkaListener(topics = KafkaTopics.ORDER_DELIVERED, groupId = "notification-service-group")
    public void consumeOrderDelivered(NotificationEvent event) {
        String subject = resolveSubject("ORDER_DELIVERED");
        String content = resolveContent("ORDER_DELIVERED", event.getPayload());
        sendEmail(event.getUserId(), event.getEmail(), subject, content, "ORDER_DELIVERED");
    }

    public void sendEmail(String userId, String email, String subject, String htmlContent, String template) {
        if (email == null || email.isBlank()) {
            log.warn("Cannot send email: email address is null for userId={}", userId);
            return;
        }

        Notification notification = Notification.builder()
                .userId(userId)
                .email(email)
                .type(NotificationType.EMAIL)
                .template(template)
                .subject(subject)
                .content(htmlContent)
                .status(NotificationStatus.PENDING)
                .retryCount(0)
                .build();
        notificationRepository.save(notification);

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom("noreply@flipkart.com", "Flipkart");
            helper.setTo(email);
            helper.setSubject(subject);
            helper.setText(htmlContent, true);
            mailSender.send(message);

            notification.setStatus(NotificationStatus.SENT);
            notification.setSentAt(LocalDateTime.now());
            notificationRepository.save(notification);
            log.info("Email sent to {} template={}", email, template);

        } catch (Exception e) {
            log.error("Failed to send email to {}: {}", email, e.getMessage());
            notification.setStatus(NotificationStatus.FAILED);
            notification.setErrorMessage(e.getMessage());
            notificationRepository.save(notification);
        }
    }
    public void sendSms(String userId, String phone, String template, Object payload) {
        if (phone == null || phone.isBlank()) return;
        // BUG FIX 9b: Skip silently if Twilio is not configured
        if (!twilioConfig.isConfigured()) {
            log.warn("Twilio not configured — skipping SMS to userId={}", userId);
            return;
        }

        String content = resolveSmsContent(template, payload);

        Notification notification = Notification.builder()
                .userId(userId)
                .phoneNumber(phone)
                .type(NotificationType.SMS)
                .template(template)
                .content(content)
                .status(NotificationStatus.PENDING)
                .retryCount(0)
                .build();
        notificationRepository.save(notification);

        try {
            Message message = Message.creator(
                    new PhoneNumber(phone),
                    new PhoneNumber(twilioConfig.getPhoneNumber()),
                    content
            ).create();

            log.info("SMS sent SID={} to={}", message.getSid(), phone);

            notification.setStatus(NotificationStatus.SENT);
            notification.setSentAt(LocalDateTime.now());
            notificationRepository.save(notification);

        } catch (Exception e) {
            log.error("Failed to send SMS to {}: {}", phone, e.getMessage());
            notification.setStatus(NotificationStatus.FAILED);
            notification.setErrorMessage(e.getMessage());
            notificationRepository.save(notification);
        }
    }

    @Override
    public PagedResponse<Notification> getUserNotifications(String userId, Pageable pageable) {
        Page<Notification> page = notificationRepository.findByUserId(userId, pageable);
        return PagedResponse.<Notification>builder()
                .content(page.getContent())
                .pageNumber(page.getNumber())
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .last(page.isLast())
                .first(page.isFirst())
                .build();
    }

    @Override
    public PagedResponse<Notification> getAllNotifications(Pageable pageable) {
        Page<Notification> page = notificationRepository.findAll(pageable);
        return PagedResponse.<Notification>builder()
                .content(page.getContent())
                .pageNumber(page.getNumber())
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .last(page.isLast())
                .first(page.isFirst())
                .build();
    }

    @Override
    public Object getNotificationStats() {
        return Map.of(
                "total", notificationRepository.count(),
                "sent", notificationRepository.countByStatus(NotificationStatus.SENT),
                "failed", notificationRepository.countByStatus(NotificationStatus.FAILED),
                "pending", notificationRepository.countByStatus(NotificationStatus.PENDING)
        );
    }

    private String resolveSubject(String template) {
        return switch (template) {
            case "USER_REGISTERED"    -> "Welcome to Flipkart!";
            case "EMAIL_VERIFICATION" -> "Verify your Flipkart email";
            case "PASSWORD_RESET"     -> "Reset your Flipkart password";
            case "ORDER_CONFIRMED"    -> "Order Confirmed!";
            case "PAYMENT_SUCCESS"    -> "Payment Successful";
            case "PAYMENT_FAILED"     -> "Payment Failed - Please retry";
            case "ORDER_SHIPPED"      -> "Your order has been shipped!";
            case "ORDER_DELIVERED"    -> "Order Delivered! Rate your experience";
            case "OTP"                -> "Your Flipkart OTP";
            default                   -> "Flipkart Notification";
        };
    }

    // BUG FIX 9: payload.toString() was injected into HTML unescaped — XSS vulnerability.
    // An attacker controlling any payload field (e.g. order number containing <script>)
    // could execute arbitrary JavaScript in the recipient's email client.
    private String resolveContent(String template, Object payload) {
        String safePayload  = escapeHtml(payload  != null ? payload.toString()  : "");
        String safeTemplate = escapeHtml(template != null ? template : "");
        return "<html><body>" +
                "<h2 style='color:#2874f0;'>Flipkart</h2>" +
                "<p>Template: <strong>" + safeTemplate + "</strong></p>" +
                "<p>Details: " + safePayload + "</p>" +
                "<p>Thank you for shopping with Flipkart!</p>" +
                "</body></html>";
    }

    private String resolveSmsContent(String template, Object payload) {
        // Strip newlines to prevent SMS header injection
        String safe = payload != null ? payload.toString().replaceAll("[\r\n]", " ") : "";
        return "Flipkart: " + template + " - " + safe;
    }

    /** Minimal HTML escaping to prevent XSS. */
    private String escapeHtml(String input) {
        if (input == null) return "";
        return input
                .replace("&",  "&amp;")
                .replace("<",  "&lt;")
                .replace(">",  "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#x27;");
    }
}
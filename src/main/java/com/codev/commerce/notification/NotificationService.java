package com.codev.commerce.notification;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Transactional
    public NotificationLog sendEmail(String recipient, String subject, String body, String referenceType, String referenceId) {
        NotificationLog log = new NotificationLog();
        log.setRecipient(recipient);
        log.setChannel(NotificationChannel.EMAIL);
        log.setSubject(subject);
        log.setBody(body);
        log.setReferenceType(referenceType);
        log.setReferenceId(referenceId);
        return notificationRepository.save(log);
    }

    @Transactional(readOnly = true)
    public List<NotificationLog> getNotifications(String referenceType, String referenceId) {
        return notificationRepository.findByReferenceTypeAndReferenceId(referenceType, referenceId);
    }
}

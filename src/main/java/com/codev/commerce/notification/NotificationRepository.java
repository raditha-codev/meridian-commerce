package com.codev.commerce.notification;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<NotificationLog, Long> {

    List<NotificationLog> findByReferenceTypeAndReferenceId(String referenceType, String referenceId);
}

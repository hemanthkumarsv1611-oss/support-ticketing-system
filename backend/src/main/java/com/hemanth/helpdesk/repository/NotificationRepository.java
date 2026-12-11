package com.hemanth.helpdesk.repository;

import com.hemanth.helpdesk.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findTop50ByRecipientEmailOrderByCreatedAtDescIdDesc(String recipientEmail);
}

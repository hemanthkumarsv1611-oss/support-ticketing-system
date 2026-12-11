package com.hemanth.helpdesk.event;

import com.hemanth.helpdesk.entity.Notification;
import com.hemanth.helpdesk.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDateTime;

/**
 * Listens for ticket events and stores an in-app notification. A real system would also send
 * an email here; this version logs it instead. Because it runs in the same transaction as the
 * change that caused it, a rolled-back change never leaves a stray notification behind.
 */
@Component
public class NotificationListener {

    private static final Logger log = LoggerFactory.getLogger(NotificationListener.class);

    private final NotificationRepository notificationRepository;
    private final Clock clock;

    public NotificationListener(NotificationRepository notificationRepository, Clock clock) {
        this.notificationRepository = notificationRepository;
        this.clock = clock;
    }

    @EventListener
    public void onTicketEvent(TicketNotificationEvent event) {
        if (event.recipientEmail() == null) {
            return;
        }
        notificationRepository.save(new Notification(event.recipientEmail(), event.message(), event.ticketId(),
                LocalDateTime.now(clock)));
        log.info("[email] to={} ticket=#{} message={}", event.recipientEmail(), event.ticketId(), event.message());
    }
}

package com.yassine.notificationservice.services;

import com.yassine.notificationservice.entities.Notification;
import com.yassine.notificationservice.events.CreditRequestEvent;
import com.yassine.notificationservice.repositories.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * @author pc
 **/
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;

    @Transactional
    public void processCreditRequestEvent(CreditRequestEvent event) {

        // Ne traiter que les événements de décision.
        if (!"DECIDED".equals(event.getEventType())) {
            return;
        }

        // Éviter les doublons en cas de rejeu Kafka.
        if (notificationRepository.existsByEventId(event.getEventId())) {
            System.out.println(
                    "Notification déjà traitée : " + event.getEventId()
            );
            return;
        }

        String message;

        if ("ACCEPTED".equals(event.getStatus())) {
            message = "Votre demande de crédit " + event.getReference()
                    + " a été acceptée.";
        } else if ("REJECTED".equals(event.getStatus())) {
            message = "Votre demande de crédit " + event.getReference()
                    + " a été rejetée. Motif : "
                    + event.getDecisionReason();
        } else {
            return;
        }

        Notification notification = Notification.builder()
                .eventId(event.getEventId())
                .customerId(event.getCustomerId())
                .reference(event.getReference())
                .message(message)
                .status(event.getStatus())
                .createdAt(LocalDateTime.now())
                .isRead(false)
                .build();

        notificationRepository.save(notification);

        System.out.println(
                "Notification enregistrée pour le client "
                        + event.getCustomerId()
        );
    }

    @Transactional
    public void markAsRead(Long notificationId, Long customerId) {

        Notification notification = notificationRepository
                .findById(notificationId)
                .orElseThrow(() ->
                        new RuntimeException("Notification introuvable"));

        if (!notification.getCustomerId().equals(customerId)) {
            throw new RuntimeException("Accès interdit à cette notification");
        }

        notification.setRead(true);
        notificationRepository.save(notification);
    }
}
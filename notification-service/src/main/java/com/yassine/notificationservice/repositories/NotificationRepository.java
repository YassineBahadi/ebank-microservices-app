package com.yassine.notificationservice.repositories;

import com.yassine.notificationservice.entities.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * @author pc
 **/

public interface NotificationRepository
        extends JpaRepository<Notification, Long> {

    boolean existsByEventId(String eventId);

    List<Notification> findByCustomerIdOrderByCreatedAtDesc(Long customerId);

    List<Notification> findByCustomerIdAndIsReadFalseOrderByCreatedAtDesc(
            Long customerId
    );
}
package com.yassine.notificationservice.controllers;

import com.yassine.notificationservice.clients.CustomerClient;
import com.yassine.notificationservice.entities.Notification;
import com.yassine.notificationservice.repositories.NotificationRepository;
import com.yassine.notificationservice.services.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * @author pc
 **/
@RestController
@RequestMapping("/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationRepository notificationRepository;
    private final CustomerClient customerClient;
    private final NotificationService notificationService;

    @GetMapping("/me")
    @PreAuthorize("hasRole('CLIENT')")
    public List<Notification> getMyNotifications(
            JwtAuthenticationToken authentication) {

        String token = authentication.getToken().getTokenValue();

        Long customerId = customerClient
                .getCurrentCustomer("Bearer " + token)
                .getId();

        return notificationRepository
                .findByCustomerIdOrderByCreatedAtDesc(customerId);
    }

    @PatchMapping("/{id}/read")
    @PreAuthorize("hasRole('CLIENT')")
    public void markAsRead(
            @PathVariable Long id,
            JwtAuthenticationToken authentication) {

        String token = authentication.getToken().getTokenValue();

        Long customerId = customerClient
                .getCurrentCustomer("Bearer " + token)
                .getId();

        notificationService.markAsRead(id, customerId);
    }
}
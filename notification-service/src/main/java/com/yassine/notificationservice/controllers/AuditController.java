package com.yassine.notificationservice.controllers;

import com.yassine.notificationservice.entities.AuditEvent;
import com.yassine.notificationservice.services.AuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * @author pc
 **/
@RestController
@RequestMapping("/audit")
@RequiredArgsConstructor
public class AuditController {

    private final AuditService auditService;

    @GetMapping("/{reference}")
    @PreAuthorize("hasRole('ADVISOR')")
    public List<AuditEvent> getHistory(
            @PathVariable String reference) {
        return auditService.getHistory(reference);
    }
}
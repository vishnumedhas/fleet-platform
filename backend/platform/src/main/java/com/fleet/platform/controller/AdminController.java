package com.fleet.platform.controller;

import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.fleet.platform.entity.Notification;
import com.fleet.platform.repository.NotificationRepository;
import com.fleet.platform.service.MockWebhook;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AdminController {

    private final MockWebhook webhook;
    private final NotificationRepository notificationRepository;

    @PostMapping("/admin/webhook-failing")
    public Map<String, Object> setFailing(@RequestParam boolean value) {
        webhook.setFailing(value);
        return Map.of("webhookFailing", webhook.isFailing());
    }

    @GetMapping("/notifications")
    public List<Notification> notifications() {
        return notificationRepository.findTop100ByOrderByIdDesc();
    }
}
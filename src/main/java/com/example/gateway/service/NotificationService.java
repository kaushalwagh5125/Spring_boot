package com.example.gateway.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {
    private final RedisService redisService;

    public void handleBotInteraction(Long botId, String botName, Long humanId) {
        String message = String.format("Bot %s replied to your post", botName);

        if (redisService.checkAndSetNotifTime(humanId)) {
            // Key didn't exist, send immediate simulated push
            log.info("Push Notification Sent to User {}: {}", humanId, message);
        } else {
            // Key existed, batch it
            redisService.addPendingNotification(humanId, message);
        }
    }

    @Scheduled(fixedRate = 300000) // Every 5 minutes
    public void sweepNotifications() {
        log.info("Starting notification sweep...");
        Set<String> keys = redisService.findAllPendingNotificationUsers();
        for (String key : keys) {
            try {
                // Key format: user:{userId}:pending_notifs
                String[] parts = key.split(":");
                Long userId = Long.parseLong(parts[1]);

                List<String> pending = redisService.getAndClearPendingNotifications(userId);
                if (pending != null && !pending.isEmpty()) {
                    String firstBot = extractBotName(pending.get(0));
                    int others = pending.size() - 1;
                    if (others > 0) {
                        log.info("Summarized Push Notification: {} and [{}] others interacted with your posts.",
                                firstBot, others);
                    } else {
                        log.info("Summarized Push Notification: {} interacted with your posts.", firstBot);
                    }
                }
            } catch (Exception e) {
                log.error("Error processing notifications for key {}: {}", key, e.getMessage());
            }
        }
    }

    private String extractBotName(String message) {
        // "Bot X replied to your post"
        if (message.startsWith("Bot ") && message.contains(" replied")) {
            return message.substring(4, message.indexOf(" replied"));
        }
        return "A bot";
    }
}

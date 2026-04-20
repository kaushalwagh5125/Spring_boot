package com.example.gateway.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class RedisService {
    private final StringRedisTemplate redisTemplate;

    private static final String VIRALITY_KEY = "post:%d:virality_score";
    private static final String BOT_COUNT_KEY = "post:%d:bot_count";
    private static final String COOLDOWN_KEY = "cooldown:bot_%d:human_%d";
    private static final String LAST_NOTIF_KEY = "user:%d:last_notif_time";
    private static final String PENDING_NOTIFS_KEY = "user:%d:pending_notifs";

    public void incrementVirality(Long postId, int points) {
        String key = String.format(VIRALITY_KEY, postId);
        redisTemplate.opsForValue().increment(key, points);
    }

    public long getBotCount(Long postId) {
        String key = String.format(BOT_COUNT_KEY, postId);
        String val = redisTemplate.opsForValue().get(key);
        return val == null ? 0 : Long.parseLong(val);
    }

    public long incrementBotCount(Long postId) {
        String key = String.format(BOT_COUNT_KEY, postId);
        return redisTemplate.opsForValue().increment(key);
    }

    public boolean checkAndSetCooldown(Long botId, Long humanId) {
        String key = String.format(COOLDOWN_KEY, botId, humanId);
        Boolean success = redisTemplate.opsForValue().setIfAbsent(key, "locked", Duration.ofMinutes(10));
        return success != null && success;
    }

    public boolean checkCooldown(Long botId, Long humanId) {
        String key = String.format(COOLDOWN_KEY, botId, humanId);
        return Boolean.TRUE.equals(redisTemplate.hasKey(key));
    }

    public boolean checkAndSetNotifTime(Long userId) {
        String key = String.format(LAST_NOTIF_KEY, userId);
        Boolean success = redisTemplate.opsForValue().setIfAbsent(key, "sent", Duration.ofMinutes(15));
        return success != null && success;
    }

    public void addPendingNotification(Long userId, String message) {
        String key = String.format(PENDING_NOTIFS_KEY, userId);
        redisTemplate.opsForList().rightPush(key, message);
    }

    public List<String> getAndClearPendingNotifications(Long userId) {
        String key = String.format(PENDING_NOTIFS_KEY, userId);
        List<String> notifs = redisTemplate.opsForList().range(key, 0, -1);
        redisTemplate.delete(key);
        return notifs;
    }

    public Set<String> findAllPendingNotificationUsers() {
        return redisTemplate.keys("user:*:pending_notifs");
    }
}

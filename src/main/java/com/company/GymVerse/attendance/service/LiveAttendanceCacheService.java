package com.company.GymVerse.attendance.service;

import com.company.GymVerse.attendance.dto.LiveRosterEntry;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Tenant-scoped Redis Hash store for currently checked-in members.
 * Keys follow {@code gymverse:live:attendance:{tenantDbName}} with member IDs as hash fields
 * so check-in writes are idempotent and live counts ({@code HLEN}) never drift.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LiveAttendanceCacheService {

    private final RedisTemplate<String, String> redisTemplate;
    private final ObjectMapper objectMapper;

    @Value("${gymverse.redis.live-attendance.prefix:gymverse:live:attendance:}")
    private String keyPrefix;

    public String buildKey(final String tenantDbName) {
        return keyPrefix + tenantDbName;
    }

    public void recordCheckIn(final String tenantDbName, final LiveRosterEntry entry) {
        if (isInvalidTenantOrMember(tenantDbName, entry != null ? entry.getMemberId() : null)) {
            return;
        }
        try {
            String key = buildKey(tenantDbName);
            String json = objectMapper.writeValueAsString(entry);
            redisTemplate.opsForHash().put(key, String.valueOf(entry.getMemberId()), json);
        } catch (Exception ex) {
            log.warn("Failed to record live check-in in Redis for tenant={} memberId={}: {}",
                    tenantDbName, entry.getMemberId(), ex.getMessage());
        }
    }

    public void recordCheckOut(final String tenantDbName, final Long memberId) {
        if (isInvalidTenantOrMember(tenantDbName, memberId)) {
            return;
        }
        try {
            redisTemplate.opsForHash().delete(buildKey(tenantDbName), String.valueOf(memberId));
        } catch (Exception ex) {
            log.warn("Failed to remove live member from Redis for tenant={} memberId={}: {}",
                    tenantDbName, memberId, ex.getMessage());
        }
    }

    public long getLiveCount(final String tenantDbName) {
        if (tenantDbName == null || tenantDbName.isBlank()) {
            return 0L;
        }
        try {
            Long size = redisTemplate.opsForHash().size(buildKey(tenantDbName));
            return size != null ? size : 0L;
        } catch (Exception ex) {
            log.warn("Failed to read live count from Redis for tenant={}: {}", tenantDbName, ex.getMessage());
            return 0L;
        }
    }

    public Optional<List<LiveRosterEntry>> getLiveEntriesIfPresent(final String tenantDbName) {
        if (tenantDbName == null || tenantDbName.isBlank()) {
            return Optional.empty();
        }
        try {
            String key = buildKey(tenantDbName);
            Boolean exists = redisTemplate.hasKey(key);
            if (!Boolean.TRUE.equals(exists)) {
                return Optional.empty();
            }
            List<Object> rawValues = redisTemplate.opsForHash().values(key);
            if (rawValues == null || rawValues.isEmpty()) {
                return Optional.of(Collections.emptyList());
            }
            List<LiveRosterEntry> entries = new ArrayList<>(rawValues.size());
            for (Object raw : rawValues) {
                if (raw != null) {
                    entries.add(objectMapper.readValue(raw.toString(), LiveRosterEntry.class));
                }
            }
            return Optional.of(entries);
        } catch (Exception ex) {
            log.warn("Failed to read live entries from Redis for tenant={}: {}", tenantDbName, ex.getMessage());
            return Optional.empty();
        }
    }

    public void warmUp(final String tenantDbName, final Collection<LiveRosterEntry> entries) {
        if (tenantDbName == null || tenantDbName.isBlank() || entries == null || entries.isEmpty()) {
            return;
        }
        try {
            Map<String, String> payload = new LinkedHashMap<>();
            for (LiveRosterEntry entry : entries) {
                if (entry != null && entry.getMemberId() != null) {
                    payload.put(String.valueOf(entry.getMemberId()), objectMapper.writeValueAsString(entry));
                }
            }
            if (!payload.isEmpty()) {
                redisTemplate.opsForHash().putAll(buildKey(tenantDbName), payload);
            }
        } catch (Exception ex) {
            log.warn("Failed to warm up live entries in Redis for tenant={}: {}", tenantDbName, ex.getMessage());
        }
    }

    private boolean isInvalidTenantOrMember(final String tenantDbName, final Long memberId) {
        return tenantDbName == null || tenantDbName.isBlank() || memberId == null;
    }
}

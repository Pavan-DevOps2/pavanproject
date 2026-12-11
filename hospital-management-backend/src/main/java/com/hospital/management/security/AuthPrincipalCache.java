package com.hospital.management.security;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Short-TTL in-memory cache of active user principal & role permissions.
 * Eliminates repeated DB queries per request in JwtAuthenticationFilter under 100+ concurrent users,
 * while ensuring user/role updates evict affected entries immediately.
 */
public class AuthPrincipalCache {

    private static final long DEFAULT_TTL_MS = 60_000L;

    public record Entry(
        AuthenticatedUserPrincipal principal,
        boolean allowed,
        long expiresAtMs
    ) {}

    private final ConcurrentHashMap<Long, Entry> cache = new ConcurrentHashMap<>();
    private final long ttlMs;

    public AuthPrincipalCache() {
        this(DEFAULT_TTL_MS);
    }

    public AuthPrincipalCache(long ttlMs) {
        this.ttlMs = ttlMs;
    }

    public Entry get(Long userId) {
        if (userId == null) return null;
        Entry entry = cache.get(userId);
        if (entry == null) return null;
        if (System.currentTimeMillis() > entry.expiresAtMs()) {
            cache.remove(userId, entry);
            return null;
        }
        return entry;
    }

    public void putAllowed(Long userId, AuthenticatedUserPrincipal principal) {
        if (userId == null || principal == null) return;
        cache.put(userId, new Entry(principal, true, System.currentTimeMillis() + ttlMs));
    }

    public void putDenied(Long userId) {
        if (userId == null) return;
        cache.put(userId, new Entry(
            new AuthenticatedUserPrincipal(userId, "", "", "", "", List.of()),
            false,
            System.currentTimeMillis() + 15_000L
        ));
    }

    public void evict(Long userId) {
        if (userId != null) {
            cache.remove(userId);
        }
    }

    public void evictAll() {
        cache.clear();
    }
}

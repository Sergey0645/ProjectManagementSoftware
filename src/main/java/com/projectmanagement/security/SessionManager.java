// Створює та перевіряє токени сеансів користувачів, контролює їхній термін дії та завершення.
package com.projectmanagement.security;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.OptionalInt;
import java.util.concurrent.ConcurrentHashMap;

public class SessionManager {

    private static final Duration SESSION_LIFETIME =
            Duration.ofHours(8);

    private static final SecureRandom RANDOM =
            new SecureRandom();

    private final Map<String, Session> sessions =
            new ConcurrentHashMap<>();

    private record Session(
            int userId,
            Instant expiresAt
    ) {
    }

    public String create(int userId) {

        if (userId <= 0) {
            throw new IllegalArgumentException(
                    "Некоректний ID користувача"
            );
        }

        removeExpiredSessions();

        Session session = new Session(
                userId,
                Instant.now().plus(SESSION_LIFETIME)
        );

        String token;

        do {

            byte[] bytes = new byte[32];
            RANDOM.nextBytes(bytes);

            token = Base64.getUrlEncoder()
                    .withoutPadding()
                    .encodeToString(bytes);

        } while (sessions.putIfAbsent(token, session) != null);

        return token;
    }

    public OptionalInt findUserId(String token) {

        if (token == null || token.length() != 43) {
            return OptionalInt.empty();
        }

        Session session = sessions.get(token);

        if (session == null) {
            return OptionalInt.empty();
        }

        if (!session.expiresAt().isAfter(Instant.now())) {

            sessions.remove(token, session);

            return OptionalInt.empty();
        }

        return OptionalInt.of(session.userId());
    }

    public void invalidate(String token) {

        if (token != null) {
            sessions.remove(token);
        }
    }

    public void invalidateUser(int userId) {

        sessions.entrySet().removeIf(
                entry -> entry.getValue().userId() == userId
        );
    }

    private void removeExpiredSessions() {

        Instant now = Instant.now();

        sessions.entrySet().removeIf(
                entry -> !entry.getValue()
                        .expiresAt().isAfter(now)
        );
    }
}
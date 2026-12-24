package com.flashsale.common.event;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * The standard wrapper around every event published to Kafka.
 *
 * <p>Every service reads and writes the same envelope, so consumers can always:
 * <ul>
 *   <li>de-duplicate with {@code eventId} (Kafka delivers at-least-once),</li>
 *   <li>route and evolve safely with {@code eventType} + {@code schemaVersion},</li>
 *   <li>follow one checkout across services with {@code correlationId} (also used in logs and traces),</li>
 *   <li>tell which service produced it with {@code source}.</li>
 * </ul>
 *
 * @param <T> the business payload, e.g. an OrderPlaced record
 */
public record EventEnvelope<T>(
        UUID eventId,
        String eventType,
        int schemaVersion,
        Instant occurredAt,
        String correlationId,
        String source,
        T payload) {

    public EventEnvelope {
        Objects.requireNonNull(eventId, "eventId");
        requireText(eventType, "eventType");
        requireText(correlationId, "correlationId");
        requireText(source, "source");
        Objects.requireNonNull(occurredAt, "occurredAt");
        Objects.requireNonNull(payload, "payload");
        if (schemaVersion < 1) {
            throw new IllegalArgumentException("schemaVersion must be >= 1");
        }
    }

    public static <T> EventEnvelope<T> of(String eventType, String correlationId, String source, T payload) {
        return of(eventType, 1, correlationId, source, payload, Clock.systemUTC());
    }

    public static <T> EventEnvelope<T> of(String eventType, int schemaVersion, String correlationId,
                                          String source, T payload, Clock clock) {
        return new EventEnvelope<>(UUID.randomUUID(), eventType, schemaVersion, clock.instant(),
                correlationId, source, payload);
    }

    private static void requireText(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
    }
}

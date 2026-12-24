package com.flashsale.common.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class EventEnvelopeTest {

    record OrderPlaced(String orderId) {
    }

    @Test
    void wrapsPayloadWithMetadata() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-24T12:00:00Z"), ZoneOffset.UTC);

        EventEnvelope<OrderPlaced> event =
                EventEnvelope.of("order.placed", 1, "corr-123", "order-service", new OrderPlaced("o-1"), clock);

        assertThat(event.eventId()).isNotNull();
        assertThat(event.occurredAt()).isEqualTo(Instant.parse("2026-12-24T12:00:00Z"));
        assertThat(event.payload().orderId()).isEqualTo("o-1");
    }

    @Test
    void everyEventGetsAUniqueId() {
        var a = EventEnvelope.of("order.placed", "c", "order-service", new OrderPlaced("o-1"));
        var b = EventEnvelope.of("order.placed", "c", "order-service", new OrderPlaced("o-1"));
        assertThat(a.eventId()).isNotEqualTo(b.eventId());
    }

    @Test
    void requiresCorrelationId() {
        assertThatThrownBy(() -> EventEnvelope.of("order.placed", " ", "order-service", new OrderPlaced("o-1")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("correlationId");
    }
}

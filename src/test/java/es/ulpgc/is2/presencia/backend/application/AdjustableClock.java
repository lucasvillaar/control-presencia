package es.ulpgc.is2.presencia.backend.application;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;

/** Clock that only moves when the test says so. */
class AdjustableClock extends Clock {
    private LocalDateTime now;

    AdjustableClock(LocalDateTime now) {
        this.now = now;
    }

    void moveTo(LocalDateTime newNow) {
        now = newNow;
    }

    @Override
    public Instant instant() {
        return now.toInstant(ZoneOffset.UTC);
    }

    @Override
    public ZoneId getZone() {
        return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        return Clock.fixed(instant(), zone);
    }
}

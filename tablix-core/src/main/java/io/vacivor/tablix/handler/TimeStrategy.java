package io.vacivor.tablix.handler;

import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Objects;

public final class TimeStrategy {
    private final LocalDateTimeStorageStrategy localDateTimeStorageStrategy;
    private final ZoneId localDateTimeZoneId;

    private TimeStrategy(LocalDateTimeStorageStrategy localDateTimeStorageStrategy, ZoneId localDateTimeZoneId) {
        this.localDateTimeStorageStrategy = Objects.requireNonNull(localDateTimeStorageStrategy, "localDateTimeStorageStrategy");
        this.localDateTimeZoneId = Objects.requireNonNull(localDateTimeZoneId, "localDateTimeZoneId");
    }

    public static TimeStrategy defaultStrategy() {
        return isoString();
    }

    public static TimeStrategy isoString() {
        return new TimeStrategy(LocalDateTimeStorageStrategy.ISO_STRING, ZoneOffset.UTC);
    }

    public static TimeStrategy epochMillis(ZoneId zoneId) {
        return new TimeStrategy(LocalDateTimeStorageStrategy.EPOCH_MILLIS, zoneId);
    }

    public LocalDateTimeStorageStrategy getLocalDateTimeStorageStrategy() {
        return localDateTimeStorageStrategy;
    }

    public ZoneId getLocalDateTimeZoneId() {
        return localDateTimeZoneId;
    }
}

package io.vacivor.tablix.handler;

import com.alicloud.openservices.tablestore.model.ColumnValue;
import com.alicloud.openservices.tablestore.model.PrimaryKeyValue;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Objects;

public final class LocalDateTimeAsEpochMillisTypeHandler implements TypeHandler<LocalDateTime> {
    private final ZoneId zoneId;

    public LocalDateTimeAsEpochMillisTypeHandler(ZoneId zoneId) {
        this.zoneId = Objects.requireNonNull(zoneId, "zoneId");
    }

    @Override
    public ColumnValue toColumnValue(LocalDateTime value) {
        return ColumnValue.fromLong(value.atZone(zoneId).toInstant().toEpochMilli());
    }

    @Override
    public LocalDateTime fromColumnValue(ColumnValue value) {
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(value.asLong()), zoneId);
    }

    @Override
    public PrimaryKeyValue toPrimaryKeyValue(LocalDateTime value) {
        return PrimaryKeyValue.fromLong(value.atZone(zoneId).toInstant().toEpochMilli());
    }

    @Override
    public LocalDateTime fromPrimaryKeyValue(PrimaryKeyValue value) {
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(value.asLong()), zoneId);
    }

    public ZoneId getZoneId() {
        return zoneId;
    }
}

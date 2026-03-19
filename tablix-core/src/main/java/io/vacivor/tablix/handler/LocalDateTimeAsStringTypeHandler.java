package io.vacivor.tablix.handler;

import com.alicloud.openservices.tablestore.model.ColumnValue;
import com.alicloud.openservices.tablestore.model.PrimaryKeyValue;

import java.time.LocalDateTime;

public final class LocalDateTimeAsStringTypeHandler implements TypeHandler<LocalDateTime> {
    @Override
    public ColumnValue toColumnValue(LocalDateTime value) {
        return ColumnValue.fromString(value.toString());
    }

    @Override
    public LocalDateTime fromColumnValue(ColumnValue value) {
        return LocalDateTime.parse(value.asString());
    }

    @Override
    public PrimaryKeyValue toPrimaryKeyValue(LocalDateTime value) {
        return PrimaryKeyValue.fromString(value.toString());
    }

    @Override
    public LocalDateTime fromPrimaryKeyValue(PrimaryKeyValue value) {
        return LocalDateTime.parse(value.asString());
    }
}

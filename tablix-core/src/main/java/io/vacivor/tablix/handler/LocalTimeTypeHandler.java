package io.vacivor.tablix.handler;

import com.alicloud.openservices.tablestore.model.ColumnValue;
import com.alicloud.openservices.tablestore.model.PrimaryKeyValue;

import java.time.LocalTime;

public final class LocalTimeTypeHandler implements TypeHandler<LocalTime> {
    @Override
    public ColumnValue toColumnValue(LocalTime value) {
        return ColumnValue.fromString(value.toString());
    }

    @Override
    public LocalTime fromColumnValue(ColumnValue value) {
        return LocalTime.parse(value.asString());
    }

    @Override
    public PrimaryKeyValue toPrimaryKeyValue(LocalTime value) {
        return PrimaryKeyValue.fromString(value.toString());
    }

    @Override
    public LocalTime fromPrimaryKeyValue(PrimaryKeyValue value) {
        return LocalTime.parse(value.asString());
    }
}

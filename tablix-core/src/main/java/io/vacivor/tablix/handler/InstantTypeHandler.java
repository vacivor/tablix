package io.vacivor.tablix.handler;

import com.alicloud.openservices.tablestore.model.ColumnValue;
import com.alicloud.openservices.tablestore.model.PrimaryKeyValue;

import java.time.Instant;

public final class InstantTypeHandler implements TypeHandler<Instant> {
    @Override
    public ColumnValue toColumnValue(Instant value) {
        return ColumnValue.fromLong(value.toEpochMilli());
    }

    @Override
    public Instant fromColumnValue(ColumnValue value) {
        return Instant.ofEpochMilli(value.asLong());
    }

    @Override
    public PrimaryKeyValue toPrimaryKeyValue(Instant value) {
        return PrimaryKeyValue.fromLong(value.toEpochMilli());
    }

    @Override
    public Instant fromPrimaryKeyValue(PrimaryKeyValue value) {
        return Instant.ofEpochMilli(value.asLong());
    }
}

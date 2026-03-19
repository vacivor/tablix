package io.vacivor.tablix.handler;

import com.alicloud.openservices.tablestore.model.ColumnValue;
import com.alicloud.openservices.tablestore.model.PrimaryKeyValue;

import java.time.OffsetDateTime;

public final class OffsetDateTimeTypeHandler implements TypeHandler<OffsetDateTime> {
    @Override
    public ColumnValue toColumnValue(OffsetDateTime value) {
        return ColumnValue.fromString(value.toString());
    }

    @Override
    public OffsetDateTime fromColumnValue(ColumnValue value) {
        return OffsetDateTime.parse(value.asString());
    }

    @Override
    public PrimaryKeyValue toPrimaryKeyValue(OffsetDateTime value) {
        return PrimaryKeyValue.fromString(value.toString());
    }

    @Override
    public OffsetDateTime fromPrimaryKeyValue(PrimaryKeyValue value) {
        return OffsetDateTime.parse(value.asString());
    }
}

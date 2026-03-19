package io.vacivor.tablix.handler;

import com.alicloud.openservices.tablestore.model.ColumnValue;
import com.alicloud.openservices.tablestore.model.PrimaryKeyValue;

import java.time.LocalDate;

public final class LocalDateTypeHandler implements TypeHandler<LocalDate> {
    @Override
    public ColumnValue toColumnValue(LocalDate value) {
        return ColumnValue.fromString(value.toString());
    }

    @Override
    public LocalDate fromColumnValue(ColumnValue value) {
        return LocalDate.parse(value.asString());
    }

    @Override
    public PrimaryKeyValue toPrimaryKeyValue(LocalDate value) {
        return PrimaryKeyValue.fromString(value.toString());
    }

    @Override
    public LocalDate fromPrimaryKeyValue(PrimaryKeyValue value) {
        return LocalDate.parse(value.asString());
    }
}

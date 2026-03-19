package io.vacivor.tablix.handler;

import com.alicloud.openservices.tablestore.model.ColumnValue;

public final class BooleanTypeHandler extends AbstractTypeHandler<Boolean> {
    @Override
    public ColumnValue toColumnValue(Boolean value) {
        return ColumnValue.fromBoolean(value);
    }

    @Override
    public Boolean fromColumnValue(ColumnValue value) {
        return value.asBoolean();
    }
}

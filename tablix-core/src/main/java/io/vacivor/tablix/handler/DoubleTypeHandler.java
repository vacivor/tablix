package io.vacivor.tablix.handler;

import com.alicloud.openservices.tablestore.model.ColumnValue;

public final class DoubleTypeHandler extends AbstractTypeHandler<Double> {
    @Override
    public ColumnValue toColumnValue(Double value) {
        return ColumnValue.fromDouble(value);
    }

    @Override
    public Double fromColumnValue(ColumnValue value) {
        return value.asDouble();
    }
}

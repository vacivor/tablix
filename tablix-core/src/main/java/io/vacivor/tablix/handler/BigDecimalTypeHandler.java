package io.vacivor.tablix.handler;

import com.alicloud.openservices.tablestore.model.ColumnValue;
import com.alicloud.openservices.tablestore.model.PrimaryKeyValue;

import java.math.BigDecimal;

public final class BigDecimalTypeHandler implements TypeHandler<BigDecimal> {
    @Override
    public ColumnValue toColumnValue(BigDecimal value) {
        return ColumnValue.fromString(value.toPlainString());
    }

    @Override
    public BigDecimal fromColumnValue(ColumnValue value) {
        return new BigDecimal(value.asString());
    }

    @Override
    public PrimaryKeyValue toPrimaryKeyValue(BigDecimal value) {
        return PrimaryKeyValue.fromString(value.toPlainString());
    }

    @Override
    public BigDecimal fromPrimaryKeyValue(PrimaryKeyValue value) {
        return new BigDecimal(value.asString());
    }
}

package io.vacivor.tablix.handler;

import com.alicloud.openservices.tablestore.model.ColumnValue;
import com.alicloud.openservices.tablestore.model.PrimaryKeyValue;

import java.math.BigInteger;

public final class BigIntegerTypeHandler implements TypeHandler<BigInteger> {
    @Override
    public ColumnValue toColumnValue(BigInteger value) {
        return ColumnValue.fromString(value.toString());
    }

    @Override
    public BigInteger fromColumnValue(ColumnValue value) {
        return new BigInteger(value.asString());
    }

    @Override
    public PrimaryKeyValue toPrimaryKeyValue(BigInteger value) {
        return PrimaryKeyValue.fromString(value.toString());
    }

    @Override
    public BigInteger fromPrimaryKeyValue(PrimaryKeyValue value) {
        return new BigInteger(value.asString());
    }
}

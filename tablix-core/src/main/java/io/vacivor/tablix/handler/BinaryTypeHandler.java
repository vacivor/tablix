package io.vacivor.tablix.handler;

import com.alicloud.openservices.tablestore.model.ColumnValue;
import com.alicloud.openservices.tablestore.model.PrimaryKeyValue;

public final class BinaryTypeHandler implements TypeHandler<byte[]> {
    @Override
    public ColumnValue toColumnValue(byte[] value) {
        return ColumnValue.fromBinary(value);
    }

    @Override
    public byte[] fromColumnValue(ColumnValue value) {
        return value.asBinary();
    }

    @Override
    public PrimaryKeyValue toPrimaryKeyValue(byte[] value) {
        return PrimaryKeyValue.fromBinary(value);
    }

    @Override
    public byte[] fromPrimaryKeyValue(PrimaryKeyValue value) {
        return value.asBinary();
    }
}

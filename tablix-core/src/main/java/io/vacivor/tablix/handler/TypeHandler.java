package io.vacivor.tablix.handler;

import com.alicloud.openservices.tablestore.model.ColumnValue;
import com.alicloud.openservices.tablestore.model.PrimaryKeyValue;

public interface TypeHandler<T> {
    ColumnValue toColumnValue(T value);

    T fromColumnValue(ColumnValue value);

    PrimaryKeyValue toPrimaryKeyValue(T value);

    T fromPrimaryKeyValue(PrimaryKeyValue value);
}

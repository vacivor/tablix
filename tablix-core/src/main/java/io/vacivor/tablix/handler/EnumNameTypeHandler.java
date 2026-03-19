package io.vacivor.tablix.handler;

import com.alicloud.openservices.tablestore.model.ColumnValue;
import com.alicloud.openservices.tablestore.model.PrimaryKeyValue;
import io.vacivor.tablix.exception.TableStoreMappingException;

@SuppressWarnings({"unchecked", "rawtypes"})
public final class EnumNameTypeHandler implements TypeHandler<Enum<?>> {
    private final Class<? extends Enum> enumType;

    public EnumNameTypeHandler(Class<?> enumType) {
        if (!Enum.class.isAssignableFrom(enumType)) {
            throw new TableStoreMappingException("Type is not an enum: " + enumType.getName());
        }
        this.enumType = (Class<? extends Enum>) enumType;
    }

    @Override
    public ColumnValue toColumnValue(Enum<?> value) {
        return ColumnValue.fromString(value.name());
    }

    @Override
    public Enum<?> fromColumnValue(ColumnValue value) {
        return Enum.valueOf(this.enumType, value.asString());
    }

    @Override
    public PrimaryKeyValue toPrimaryKeyValue(Enum<?> value) {
        return PrimaryKeyValue.fromString(value.name());
    }

    @Override
    public Enum<?> fromPrimaryKeyValue(PrimaryKeyValue value) {
        return Enum.valueOf(this.enumType, value.asString());
    }
}

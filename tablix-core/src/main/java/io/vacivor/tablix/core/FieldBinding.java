package io.vacivor.tablix.core;

import io.vacivor.tablix.handler.TypeHandler;

import java.lang.reflect.Field;

final class FieldBinding {
    enum Kind {
        PRIMARY_KEY,
        COLUMN
    }

    private final Field field;
    private final String name;
    private final Kind kind;
    private final TypeHandler<Object> typeHandler;
    private final boolean includeNull;
    private final boolean autoIncrement;
    private final int primaryKeyOrder;

    FieldBinding(
            Field field,
            String name,
            Kind kind,
            TypeHandler<Object> typeHandler,
            boolean includeNull,
            boolean autoIncrement,
            int primaryKeyOrder
    ) {
        this.field = field;
        this.field.setAccessible(true);
        this.name = name;
        this.kind = kind;
        this.typeHandler = typeHandler;
        this.includeNull = includeNull;
        this.autoIncrement = autoIncrement;
        this.primaryKeyOrder = primaryKeyOrder;
    }

    Field field() {
        return field;
    }

    String name() {
        return name;
    }

    Kind kind() {
        return kind;
    }

    TypeHandler<Object> typeHandler() {
        return typeHandler;
    }

    boolean includeNull() {
        return includeNull;
    }

    boolean autoIncrement() {
        return autoIncrement;
    }

    int primaryKeyOrder() {
        return primaryKeyOrder;
    }
}

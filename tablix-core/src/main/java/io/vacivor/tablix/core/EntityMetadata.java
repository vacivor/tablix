package io.vacivor.tablix.core;

import io.vacivor.tablix.annotation.Column;
import io.vacivor.tablix.annotation.Ignore;
import io.vacivor.tablix.annotation.PrimaryKey;
import io.vacivor.tablix.annotation.Table;
import io.vacivor.tablix.exception.TableStoreMappingException;
import io.vacivor.tablix.handler.TypeHandler;
import io.vacivor.tablix.handler.TypeHandlerRegistry;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

final class EntityMetadata<T> {
    private final Class<T> entityType;
    private final String tableName;
    private final Constructor<T> constructor;
    private final List<FieldBinding> primaryKeys;
    private final List<FieldBinding> columns;

    private EntityMetadata(
            Class<T> entityType,
            String tableName,
            Constructor<T> constructor,
            List<FieldBinding> primaryKeys,
            List<FieldBinding> columns
    ) {
        this.entityType = entityType;
        this.tableName = tableName;
        this.constructor = constructor;
        this.primaryKeys = List.copyOf(primaryKeys);
        this.columns = List.copyOf(columns);
    }

    static <T> EntityMetadata<T> from(Class<T> entityType, TypeHandlerRegistry registry) {
        Table table = entityType.getAnnotation(Table.class);
        if (table == null || table.value().isBlank()) {
            throw new TableStoreMappingException("Entity must declare @Table with a non-blank value: " + entityType.getName());
        }

        Constructor<T> constructor = resolveConstructor(entityType);
        List<FieldBinding> primaryKeys = new ArrayList<>();
        List<FieldBinding> columns = new ArrayList<>();

        for (Field field : entityType.getDeclaredFields()) {
            if (field.isAnnotationPresent(Ignore.class)) {
                continue;
            }

            PrimaryKey primaryKey = field.getAnnotation(PrimaryKey.class);
            Column column = field.getAnnotation(Column.class);
            if (primaryKey != null && column != null) {
                throw new TableStoreMappingException("Field cannot declare both @PrimaryKey and @Column: " + field);
            }

            if (primaryKey != null) {
                primaryKeys.add(new FieldBinding(
                        field,
                        resolveName(field.getName(), primaryKey.value()),
                        FieldBinding.Kind.PRIMARY_KEY,
                        resolveHandler(registry, field.getType(), primaryKey.typeHandler()),
                        false,
                        primaryKey.autoIncrement(),
                        primaryKey.order()
                ));
                continue;
            }

            if (column != null) {
                columns.add(new FieldBinding(
                        field,
                        resolveName(field.getName(), column.value()),
                        FieldBinding.Kind.COLUMN,
                        resolveHandler(registry, field.getType(), column.typeHandler()),
                        column.includeNull(),
                        false,
                        Integer.MAX_VALUE
                ));
            }
        }

        if (primaryKeys.isEmpty()) {
            throw new TableStoreMappingException("Entity must declare at least one @PrimaryKey field: " + entityType.getName());
        }

        primaryKeys.sort(Comparator.comparingInt(FieldBinding::primaryKeyOrder));
        validatePrimaryKeyOrders(primaryKeys, entityType);
        return new EntityMetadata<>(entityType, table.value(), constructor, primaryKeys, columns);
    }

    T newInstance() {
        try {
            return constructor.newInstance();
        } catch (ReflectiveOperationException ex) {
            throw new TableStoreMappingException("Cannot create entity instance: " + entityType.getName(), ex);
        }
    }

    String tableName() {
        return tableName;
    }

    List<FieldBinding> primaryKeys() {
        return primaryKeys;
    }

    List<FieldBinding> columns() {
        return columns;
    }

    private static <T> Constructor<T> resolveConstructor(Class<T> entityType) {
        try {
            Constructor<T> constructor = entityType.getDeclaredConstructor();
            constructor.setAccessible(true);
            return constructor;
        } catch (NoSuchMethodException ex) {
            throw new TableStoreMappingException("Entity must expose a no-arg constructor: " + entityType.getName(), ex);
        }
    }

    @SuppressWarnings("unchecked")
    private static TypeHandler<Object> resolveHandler(
            TypeHandlerRegistry registry,
            Class<?> fieldType,
            Class<? extends TypeHandler<?>> handlerType
    ) {
        return (TypeHandler<Object>) registry.resolve((Class<Object>) fieldType, handlerType);
    }

    private static String resolveName(String defaultName, String annotatedName) {
        return annotatedName == null || annotatedName.isBlank() ? defaultName : annotatedName;
    }

    private static void validatePrimaryKeyOrders(List<FieldBinding> primaryKeys, Class<?> entityType) {
        int previous = Integer.MIN_VALUE;
        for (FieldBinding binding : primaryKeys) {
            if (binding.primaryKeyOrder() <= previous) {
                throw new TableStoreMappingException("Primary key order must be strictly increasing in " + entityType.getName());
            }
            previous = binding.primaryKeyOrder();
        }
    }
}

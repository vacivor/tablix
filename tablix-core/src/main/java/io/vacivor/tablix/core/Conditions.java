package io.vacivor.tablix.core;

import com.alicloud.openservices.tablestore.model.ColumnValue;
import com.alicloud.openservices.tablestore.model.Condition;
import com.alicloud.openservices.tablestore.model.RowExistenceExpectation;
import com.alicloud.openservices.tablestore.model.condition.ColumnCondition;
import com.alicloud.openservices.tablestore.model.condition.CompositeColumnValueCondition;
import com.alicloud.openservices.tablestore.model.condition.SingleColumnValueCondition;
import io.vacivor.tablix.exception.TableStoreMappingException;
import io.vacivor.tablix.handler.TypeHandlerRegistry;

import java.util.Objects;

public final class Conditions {
    private static final TypeHandlerRegistry TYPE_HANDLER_REGISTRY = new TypeHandlerRegistry();

    private Conditions() {
    }

    public static Condition ignore() {
        return new Condition(RowExistenceExpectation.IGNORE);
    }

    public static Condition expectExist() {
        return new Condition(RowExistenceExpectation.EXPECT_EXIST);
    }

    public static Condition expectNotExist() {
        return new Condition(RowExistenceExpectation.EXPECT_NOT_EXIST);
    }

    public static Condition of(RowExistenceExpectation expectation, ColumnCondition columnCondition) {
        Condition condition = new Condition(expectation);
        condition.setColumnCondition(columnCondition);
        return condition;
    }

    public static SingleColumnValueCondition eq(String columnName, Object value) {
        return compare(columnName, SingleColumnValueCondition.CompareOperator.EQUAL, value);
    }

    public static SingleColumnValueCondition eq(String columnName, Object value, ConditionOptions options) {
        return compare(columnName, SingleColumnValueCondition.CompareOperator.EQUAL, value, options);
    }

    public static SingleColumnValueCondition ne(String columnName, Object value) {
        return compare(columnName, SingleColumnValueCondition.CompareOperator.NOT_EQUAL, value);
    }

    public static SingleColumnValueCondition ne(String columnName, Object value, ConditionOptions options) {
        return compare(columnName, SingleColumnValueCondition.CompareOperator.NOT_EQUAL, value, options);
    }

    public static SingleColumnValueCondition gt(String columnName, Object value) {
        return compare(columnName, SingleColumnValueCondition.CompareOperator.GREATER_THAN, value);
    }

    public static SingleColumnValueCondition gt(String columnName, Object value, ConditionOptions options) {
        return compare(columnName, SingleColumnValueCondition.CompareOperator.GREATER_THAN, value, options);
    }

    public static SingleColumnValueCondition ge(String columnName, Object value) {
        return compare(columnName, SingleColumnValueCondition.CompareOperator.GREATER_EQUAL, value);
    }

    public static SingleColumnValueCondition ge(String columnName, Object value, ConditionOptions options) {
        return compare(columnName, SingleColumnValueCondition.CompareOperator.GREATER_EQUAL, value, options);
    }

    public static SingleColumnValueCondition lt(String columnName, Object value) {
        return compare(columnName, SingleColumnValueCondition.CompareOperator.LESS_THAN, value);
    }

    public static SingleColumnValueCondition lt(String columnName, Object value, ConditionOptions options) {
        return compare(columnName, SingleColumnValueCondition.CompareOperator.LESS_THAN, value, options);
    }

    public static SingleColumnValueCondition le(String columnName, Object value) {
        return compare(columnName, SingleColumnValueCondition.CompareOperator.LESS_EQUAL, value);
    }

    public static SingleColumnValueCondition le(String columnName, Object value, ConditionOptions options) {
        return compare(columnName, SingleColumnValueCondition.CompareOperator.LESS_EQUAL, value, options);
    }

    public static CompositeColumnValueCondition and(ColumnCondition... conditions) {
        return composite(CompositeColumnValueCondition.LogicOperator.AND, conditions);
    }

    public static CompositeColumnValueCondition or(ColumnCondition... conditions) {
        return composite(CompositeColumnValueCondition.LogicOperator.OR, conditions);
    }

    public static CompositeColumnValueCondition not(ColumnCondition condition) {
        return composite(CompositeColumnValueCondition.LogicOperator.NOT, condition);
    }

    public static SingleColumnValueCondition compare(
            String columnName,
            SingleColumnValueCondition.CompareOperator operator,
            Object value
    ) {
        return compare(columnName, operator, value, ConditionOptions.defaults());
    }

    public static SingleColumnValueCondition compare(
            String columnName,
            SingleColumnValueCondition.CompareOperator operator,
            Object value,
            ConditionOptions options
    ) {
        Objects.requireNonNull(columnName, "columnName");
        Objects.requireNonNull(operator, "operator");
        Objects.requireNonNull(options, "options");
        if (value == null) {
            throw new TableStoreMappingException("Condition value cannot be null for column " + columnName);
        }
        SingleColumnValueCondition condition = new SingleColumnValueCondition(columnName, operator, toColumnValue(value));
        condition.setPassIfMissing(options.isPassIfMissing());
        condition.setLatestVersionsOnly(options.isLatestVersionsOnly());
        return condition;
    }

    private static CompositeColumnValueCondition composite(
            CompositeColumnValueCondition.LogicOperator logicOperator,
            ColumnCondition... conditions
    ) {
        Objects.requireNonNull(logicOperator, "logicOperator");
        if (conditions == null || conditions.length == 0) {
            throw new TableStoreMappingException("Composite condition requires at least one sub-condition.");
        }
        CompositeColumnValueCondition composite = new CompositeColumnValueCondition(logicOperator);
        for (ColumnCondition condition : conditions) {
            if (condition == null) {
                throw new TableStoreMappingException("Composite condition cannot contain null sub-conditions.");
            }
            composite.addCondition(condition);
        }
        return composite;
    }

    @SuppressWarnings("unchecked")
    private static ColumnValue toColumnValue(Object value) {
        return TYPE_HANDLER_REGISTRY.resolve((Class<Object>) value.getClass()).toColumnValue(value);
    }
}

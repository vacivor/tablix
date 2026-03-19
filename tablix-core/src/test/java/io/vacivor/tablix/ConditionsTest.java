package io.vacivor.tablix;

import com.alicloud.openservices.tablestore.model.ColumnValue;
import com.alicloud.openservices.tablestore.model.RowExistenceExpectation;
import com.alicloud.openservices.tablestore.model.condition.CompositeColumnValueCondition;
import com.alicloud.openservices.tablestore.model.condition.SingleColumnValueCondition;
import io.vacivor.tablix.core.ConditionOptions;
import io.vacivor.tablix.core.Conditions;
import io.vacivor.tablix.exception.TableStoreMappingException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConditionsTest {
    @Test
    void shouldBuildExistenceConditions() {
        assertSame(RowExistenceExpectation.IGNORE, Conditions.ignore().getRowExistenceExpectation());
        assertSame(RowExistenceExpectation.EXPECT_EXIST, Conditions.expectExist().getRowExistenceExpectation());
        assertSame(RowExistenceExpectation.EXPECT_NOT_EXIST, Conditions.expectNotExist().getRowExistenceExpectation());
    }

    @Test
    void shouldBuildSingleColumnConditionsWithDefaultTypeHandlers() {
        SingleColumnValueCondition amount = Conditions.ge("amount", new BigDecimal("12.50"));
        SingleColumnValueCondition createdAt = Conditions.lt("createdAt", LocalDateTime.of(2026, 3, 19, 10, 20, 30));
        SingleColumnValueCondition offset = Conditions.eq("offsetAt", OffsetDateTime.of(2026, 3, 19, 10, 20, 30, 0, ZoneOffset.UTC));

        assertEquals("amount", amount.getColumnName());
        assertSame(SingleColumnValueCondition.CompareOperator.GREATER_EQUAL, amount.getOperator());
        assertEquals("12.50", amount.getColumnValue().asString());
        assertFalse(amount.isPassIfMissing());
        assertTrue(amount.isLatestVersionsOnly());

        assertEquals("2026-03-19T10:20:30", createdAt.getColumnValue().asString());
        assertEquals("2026-03-19T10:20:30Z", offset.getColumnValue().asString());
    }

    @Test
    void shouldBuildCompositeConditions() {
        CompositeColumnValueCondition and = Conditions.and(
                Conditions.eq("status", "PAID"),
                Conditions.gt("amount", 10L)
        );
        CompositeColumnValueCondition not = Conditions.not(Conditions.eq("deleted", true));

        assertSame(CompositeColumnValueCondition.LogicOperator.AND, and.getOperationType());
        assertEquals(2, and.getSubConditions().size());
        assertSame(CompositeColumnValueCondition.LogicOperator.NOT, not.getOperationType());
        assertEquals(1, not.getSubConditions().size());
    }

    @Test
    void shouldApplyAdvancedSingleColumnOptions() {
        SingleColumnValueCondition passIfMissing = Conditions.eq(
                "status",
                "PAID",
                ConditionOptions.passIfMissing()
        );
        SingleColumnValueCondition allVersions = Conditions.eq(
                "status",
                "PAID",
                ConditionOptions.allVersions()
        );
        SingleColumnValueCondition custom = Conditions.eq(
                "status",
                "PAID",
                ConditionOptions.of(true, false)
        );

        assertTrue(passIfMissing.isPassIfMissing());
        assertTrue(passIfMissing.isLatestVersionsOnly());

        assertFalse(allVersions.isPassIfMissing());
        assertFalse(allVersions.isLatestVersionsOnly());

        assertTrue(custom.isPassIfMissing());
        assertFalse(custom.isLatestVersionsOnly());
    }

    @Test
    void shouldBuildFullConditionWithExistenceAndColumnCondition() {
        var condition = Conditions.of(
                RowExistenceExpectation.EXPECT_EXIST,
                Conditions.and(
                        Conditions.eq("status", "PAID"),
                        Conditions.ge("amount", 100L)
                )
        );

        assertSame(RowExistenceExpectation.EXPECT_EXIST, condition.getRowExistenceExpectation());
        assertSame(com.alicloud.openservices.tablestore.model.condition.ColumnConditionType.COMPOSITE_COLUMN_VALUE_CONDITION,
                condition.getColumnCondition().getConditionType());
    }

    @Test
    void shouldRejectNullConditionValueAndEmptyComposite() {
        assertThrows(TableStoreMappingException.class, () -> Conditions.eq("amount", null));
        assertThrows(TableStoreMappingException.class, Conditions::and);
    }
}

package io.vacivor.tablix;

import com.alicloud.openservices.tablestore.model.BatchGetRowRequest;
import com.alicloud.openservices.tablestore.model.BatchGetRowResponse;
import com.alicloud.openservices.tablestore.model.BatchWriteRowRequest;
import com.alicloud.openservices.tablestore.model.BatchWriteRowResponse;
import com.alicloud.openservices.tablestore.model.ColumnValue;
import com.alicloud.openservices.tablestore.model.Condition;
import com.alicloud.openservices.tablestore.model.Direction;
import com.alicloud.openservices.tablestore.model.GetRangeRequest;
import com.alicloud.openservices.tablestore.model.GetRangeResponse;
import com.alicloud.openservices.tablestore.model.GetRowRequest;
import com.alicloud.openservices.tablestore.model.PrimaryKeyColumn;
import com.alicloud.openservices.tablestore.model.PrimaryKeyValue;
import com.alicloud.openservices.tablestore.model.RangeRowQueryCriteria;
import com.alicloud.openservices.tablestore.model.Row;
import com.alicloud.openservices.tablestore.model.RowPutChange;
import com.alicloud.openservices.tablestore.model.RowUpdateChange;
import com.alicloud.openservices.tablestore.model.RowExistenceExpectation;
import io.vacivor.tablix.annotation.Ignore;
import io.vacivor.tablix.annotation.Table;
import io.vacivor.tablix.core.BatchGetResult;
import io.vacivor.tablix.core.BatchWriteResult;
import io.vacivor.tablix.core.RangeQueryResult;
import io.vacivor.tablix.core.TableStoreMapper;
import io.vacivor.tablix.core.TableStoreRepository;
import io.vacivor.tablix.exception.TableStoreMappingException;
import io.vacivor.tablix.handler.AbstractTypeHandler;
import io.vacivor.tablix.handler.TimeStrategy;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.Instant;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TableStoreMapperTest {
    private final TableStoreMapper mapper = new TableStoreMapper();

    @Test
    void shouldConvertEntityToRowPutChange() {
        OrderEntity entity = new OrderEntity();
        entity.id = "o-1";
        entity.partition = 7L;
        entity.amount = 99;
        entity.paid = true;
        entity.score = 9.5d;
        entity.payload = new byte[]{1, 2, 3};
        entity.createdAt = Instant.ofEpochMilli(123456L);

        RowPutChange change = mapper.toRowPutChange(entity);

        assertEquals("orders", change.getTableName());
        assertEquals("o-1", change.getPrimaryKey().getPrimaryKeyColumn("order_id").getValue().asString());
        assertEquals(7L, change.getPrimaryKey().getPrimaryKeyColumn("partition").getValue().asLong());
        assertEquals(99L, change.getColumnsToPut("amount").get(0).getValue().asLong());
        assertTrue(change.getColumnsToPut("paid").get(0).getValue().asBoolean());
        assertEquals(9.5d, change.getColumnsToPut("score").get(0).getValue().asDouble());
        assertArrayEquals(new byte[]{1, 2, 3}, change.getColumnsToPut("payload").get(0).getValue().asBinary());
        assertEquals(123456L, change.getColumnsToPut("createdAt").get(0).getValue().asLong());
        assertFalse(change.has("ignored"));
    }

    @Test
    void shouldConvertRowToEntity() {
        com.alicloud.openservices.tablestore.model.PrimaryKey primaryKey = new com.alicloud.openservices.tablestore.model.PrimaryKey(new PrimaryKeyColumn[]{
                new PrimaryKeyColumn("order_id", PrimaryKeyValue.fromString("o-2")),
                new PrimaryKeyColumn("partition", PrimaryKeyValue.fromLong(9L))
        });
        Row row = new Row(primaryKey, new com.alicloud.openservices.tablestore.model.Column[]{
                new com.alicloud.openservices.tablestore.model.Column("amount", ColumnValue.fromLong(88)),
                new com.alicloud.openservices.tablestore.model.Column("status", ColumnValue.fromString("PAID")),
                new com.alicloud.openservices.tablestore.model.Column("paid", ColumnValue.fromBoolean(true)),
                new com.alicloud.openservices.tablestore.model.Column("score", ColumnValue.fromDouble(7.25d)),
                new com.alicloud.openservices.tablestore.model.Column("payload", ColumnValue.fromBinary(new byte[]{9, 8})),
                new com.alicloud.openservices.tablestore.model.Column("createdAt", ColumnValue.fromLong(500L)),
                new com.alicloud.openservices.tablestore.model.Column("note", ColumnValue.INTERNAL_NULL_VALUE)
        });

        OrderEntity entity = mapper.fromRow(row, OrderEntity.class);

        assertEquals("o-2", entity.id);
        assertEquals(9L, entity.partition);
        assertEquals(88, entity.amount);
        assertEquals(Status.PAID, entity.status);
        assertTrue(entity.paid);
        assertEquals(7.25d, entity.score);
        assertArrayEquals(new byte[]{9, 8}, entity.payload);
        assertEquals(Instant.ofEpochMilli(500L), entity.createdAt);
        assertNull(entity.note);
    }

    @Test
    void shouldBuildPrimaryKeyFromDedicatedKeyObject() {
        OrderKey key = new OrderKey();
        key.id = "o-9";
        key.partition = 3L;

        com.alicloud.openservices.tablestore.model.PrimaryKey primaryKey = mapper.toPrimaryKey(OrderEntity.class, key);

        assertEquals("o-9", primaryKey.getPrimaryKeyColumn("order_id").getValue().asString());
        assertEquals(3L, primaryKey.getPrimaryKeyColumn("partition").getValue().asLong());
    }

    @Test
    void shouldUseAutoIncrementPlaceholderForNullPrimaryKey() {
        AutoIncrementEntity entity = new AutoIncrementEntity();
        entity.scope = "global";

        com.alicloud.openservices.tablestore.model.PrimaryKey primaryKey = mapper.toPrimaryKey(entity);

        assertSame(PrimaryKeyValue.AUTO_INCREMENT, primaryKey.getPrimaryKeyColumn("id").getValue());
        assertEquals("global", primaryKey.getPrimaryKeyColumn("scope").getValue().asString());
    }

    @Test
    void shouldSkipNullColumnByDefaultAndKeepIncludedNull() {
        NullColumnEntity entity = new NullColumnEntity();
        entity.id = "n-1";
        entity.hidden = null;
        entity.visible = null;

        RowPutChange change = mapper.toRowPutChange(entity);

        assertFalse(change.has("hidden"));
        assertTrue(change.has("visible"));
        assertSame(ColumnValue.INTERNAL_NULL_VALUE, change.getColumnsToPut("visible").get(0).getValue());
    }

    @Test
    void shouldBuildRowUpdateChange() {
        OrderEntity entity = new OrderEntity();
        entity.id = "o-3";
        entity.partition = 11L;
        entity.amount = 66;
        entity.status = Status.CREATED;
        entity.note = null;

        RowUpdateChange change = mapper.toRowUpdateChange(entity);

        assertEquals("orders", change.getTableName());
        assertEquals("o-3", change.getPrimaryKey().getPrimaryKeyColumn("order_id").getValue().asString());
        assertEquals(11L, change.getPrimaryKey().getPrimaryKeyColumn("partition").getValue().asLong());
        assertEquals(3, change.getColumnsToUpdate().size());
        assertTrue(change.getColumnsToUpdate().stream().anyMatch(pair -> "amount".equals(pair.getFirst().getName())));
        assertTrue(change.getColumnsToUpdate().stream().anyMatch(pair -> "status".equals(pair.getFirst().getName())));
        assertTrue(change.getColumnsToUpdate().stream().anyMatch(pair -> "note".equals(pair.getFirst().getName())));
    }

    @Test
    void shouldSupportBigDecimalAndJavaTimeStringHandlers() {
        RichTypeEntity entity = new RichTypeEntity();
        entity.id = "r-1";
        entity.amount = new BigDecimal("1234567890.123400");
        entity.bigInteger = new BigInteger("98765432101234567890");
        entity.localDateTime = LocalDateTime.of(2026, 3, 19, 12, 34, 56, 123_000_000);
        entity.localDate = LocalDate.of(2026, 3, 19);
        entity.localTime = LocalTime.of(12, 34, 56, 123_000_000);
        entity.offsetDateTime = OffsetDateTime.of(2026, 3, 19, 12, 34, 56, 123_000_000, ZoneOffset.ofHours(8));

        RowPutChange change = mapper.toRowPutChange(entity);

        assertEquals("1234567890.123400", change.getColumnsToPut("amount").get(0).getValue().asString());
        assertEquals("98765432101234567890", change.getColumnsToPut("bigInteger").get(0).getValue().asString());
        assertEquals("2026-03-19T12:34:56.123", change.getColumnsToPut("localDateTime").get(0).getValue().asString());
        assertEquals("2026-03-19", change.getColumnsToPut("localDate").get(0).getValue().asString());
        assertEquals("12:34:56.123", change.getColumnsToPut("localTime").get(0).getValue().asString());
        assertEquals("2026-03-19T12:34:56.123+08:00", change.getColumnsToPut("offsetDateTime").get(0).getValue().asString());

        Row row = new Row(
                new com.alicloud.openservices.tablestore.model.PrimaryKey(new PrimaryKeyColumn[]{
                        new PrimaryKeyColumn("id", PrimaryKeyValue.fromString("r-1"))
                }),
                new com.alicloud.openservices.tablestore.model.Column[]{
                        new com.alicloud.openservices.tablestore.model.Column("amount", ColumnValue.fromString("1234567890.123400")),
                        new com.alicloud.openservices.tablestore.model.Column("bigInteger", ColumnValue.fromString("98765432101234567890")),
                        new com.alicloud.openservices.tablestore.model.Column("localDateTime", ColumnValue.fromString("2026-03-19T12:34:56.123")),
                        new com.alicloud.openservices.tablestore.model.Column("localDate", ColumnValue.fromString("2026-03-19")),
                        new com.alicloud.openservices.tablestore.model.Column("localTime", ColumnValue.fromString("12:34:56.123")),
                        new com.alicloud.openservices.tablestore.model.Column("offsetDateTime", ColumnValue.fromString("2026-03-19T12:34:56.123+08:00"))
                }
        );

        RichTypeEntity mapped = mapper.fromRow(row, RichTypeEntity.class);

        assertEquals(new BigDecimal("1234567890.123400"), mapped.amount);
        assertEquals(new BigInteger("98765432101234567890"), mapped.bigInteger);
        assertEquals(LocalDateTime.of(2026, 3, 19, 12, 34, 56, 123_000_000), mapped.localDateTime);
        assertEquals(LocalDate.of(2026, 3, 19), mapped.localDate);
        assertEquals(LocalTime.of(12, 34, 56, 123_000_000), mapped.localTime);
        assertEquals(OffsetDateTime.of(2026, 3, 19, 12, 34, 56, 123_000_000, ZoneOffset.ofHours(8)), mapped.offsetDateTime);
    }

    @Test
    void shouldSupportLocalDateTimeEpochMillisStrategy() {
        TableStoreMapper epochMapper = new TableStoreMapper(TimeStrategy.epochMillis(ZoneOffset.ofHours(8)));
        RichTypeEntity entity = new RichTypeEntity();
        entity.id = "r-epoch";
        entity.localDateTime = LocalDateTime.of(2026, 3, 19, 12, 34, 56, 123_000_000);

        RowPutChange change = epochMapper.toRowPutChange(entity);

        long expectedEpochMillis = entity.localDateTime.atZone(ZoneOffset.ofHours(8)).toInstant().toEpochMilli();
        assertEquals(expectedEpochMillis, change.getColumnsToPut("localDateTime").get(0).getValue().asLong());

        Row row = new Row(
                new com.alicloud.openservices.tablestore.model.PrimaryKey(new PrimaryKeyColumn[]{
                        new PrimaryKeyColumn("id", PrimaryKeyValue.fromString("r-epoch"))
                }),
                new com.alicloud.openservices.tablestore.model.Column[]{
                        new com.alicloud.openservices.tablestore.model.Column("localDateTime", ColumnValue.fromLong(expectedEpochMillis))
                }
        );

        RichTypeEntity mapped = epochMapper.fromRow(row, RichTypeEntity.class);
        assertEquals(entity.localDateTime, mapped.localDateTime);
    }

    @Test
    void shouldProvideRepositoryFacade() {
        com.alicloud.openservices.tablestore.SyncClientInterface client =
                (com.alicloud.openservices.tablestore.SyncClientInterface) Proxy.newProxyInstance(
                        getClass().getClassLoader(),
                        new Class[]{com.alicloud.openservices.tablestore.SyncClientInterface.class},
                        (proxy, method, args) -> null
                );

        TableStoreRepository<OrderEntity, OrderKey> repository = new TableStoreRepository<>(OrderEntity.class, client, mapper);

        assertEquals(OrderEntity.class, repository.getEntityType());
        assertSame(mapper, repository.getMapper());
        assertNotNull(repository);
    }

    @Test
    void shouldBuildConditionalRequestsAndBatchRequests() {
        Condition condition = new Condition(RowExistenceExpectation.EXPECT_EXIST);
        OrderEntity first = newOrder("b-1", 1L, 10);
        OrderEntity second = newOrder("b-2", 2L, 20);

        assertSame(condition, mapper.toPutRowRequest(first, condition).getRowChange().getCondition());
        assertSame(condition, mapper.toUpdateRowRequest(first, condition).getRowChange().getCondition());
        assertSame(condition, mapper.toDeleteRowRequest(OrderEntity.class, newKey("b-1", 1L), condition).getRowChange().getCondition());

        BatchWriteRowRequest batchPutRequest = mapper.toBatchPutRowRequest(List.of(first, second), condition, true);
        assertTrue(batchPutRequest.isAtomic());
        assertEquals(2, batchPutRequest.getRowsCount());

        BatchWriteRowRequest batchDeleteRequest = mapper.toBatchDeleteRowRequest(
                OrderEntity.class,
                List.of(newKey("b-1", 1L), newKey("b-2", 2L)),
                condition,
                false
        );
        assertEquals(2, batchDeleteRequest.getRowsCount());

        BatchGetRowRequest batchGetRowRequest = mapper.toBatchGetRowRequest(
                OrderEntity.class,
                List.of(newKey("b-1", 1L), newKey("b-2", 2L))
        );
        assertEquals(2, batchGetRowRequest.getCriteria("orders").size());
    }

    @Test
    void shouldMapBatchGetResponseByIndexOrder() {
        BatchGetRowResponse response = new BatchGetRowResponse(new com.alicloud.openservices.tablestore.model.Response());
        response.addResult(new BatchGetRowResponse.RowResult("orders", orderRow("o-2", 2L, 22), null, 1));
        response.addResult(new BatchGetRowResponse.RowResult("orders", orderRow("o-1", 1L, 11), null, 0));

        List<OrderEntity> entities = mapper.fromBatchGetRowResponse(response, OrderEntity.class);

        assertEquals(2, entities.size());
        assertEquals("o-1", entities.get(0).id);
        assertEquals("o-2", entities.get(1).id);
    }

    @Test
    void shouldFailWhenBatchGetContainsFailedRows() {
        BatchGetRowResponse response = new BatchGetRowResponse(new com.alicloud.openservices.tablestore.model.Response());
        response.addResult(new BatchGetRowResponse.RowResult("orders", new com.alicloud.openservices.tablestore.model.Error("OTSConditionCheckFail", "failed"), 0));

        assertThrows(TableStoreMappingException.class, () -> mapper.fromBatchGetRowResponse(response, OrderEntity.class));
    }

    @Test
    void shouldExposePartialBatchGetResultWithoutThrowing() {
        BatchGetRowResponse response = new BatchGetRowResponse(new com.alicloud.openservices.tablestore.model.Response());
        response.addResult(new BatchGetRowResponse.RowResult("orders", orderRow("o-1", 1L, 11), null, 0));
        response.addResult(new BatchGetRowResponse.RowResult("orders", new com.alicloud.openservices.tablestore.model.Error("OTSConditionCheckFail", "failed"), 1));

        BatchGetResult<OrderEntity> result = mapper.toBatchGetResult(response, OrderEntity.class);

        assertEquals(1, result.getSucceeded().size());
        assertEquals("o-1", result.getSucceeded().get(0).id);
        assertEquals(1, result.getFailed().size());
        assertEquals(1, result.getFailed().get(0).index());
        assertFalse(result.isAllSucceeded());
    }

    @Test
    void shouldMapRangeResponseAndKeepPaginationState() {
        GetRangeResponse response = new GetRangeResponse(
                new com.alicloud.openservices.tablestore.model.Response(),
                new com.alicloud.openservices.tablestore.model.ConsumedCapacity(new com.alicloud.openservices.tablestore.model.CapacityUnit())
        );
        response.setRows(List.of(orderRow("o-1", 1L, 11), orderRow("o-2", 1L, 12)));
        response.setNextStartPrimaryKey(new com.alicloud.openservices.tablestore.model.PrimaryKey(new PrimaryKeyColumn[]{
                new PrimaryKeyColumn("order_id", PrimaryKeyValue.fromString("o-3")),
                new PrimaryKeyColumn("partition", PrimaryKeyValue.fromLong(1L))
        }));
        response.setNextToken(new byte[]{1, 2, 3});

        RangeQueryResult<OrderEntity> result = mapper.toRangeQueryResult(response, OrderEntity.class);

        assertEquals(2, result.getRows().size());
        assertEquals("o-1", result.getRows().get(0).id);
        assertEquals("o-2", result.getRows().get(1).id);
        assertEquals("o-3", result.getNextStartPrimaryKey().getPrimaryKeyColumn("order_id").getValue().asString());
        assertArrayEquals(new byte[]{1, 2, 3}, result.getNextToken());
        assertTrue(result.hasMore());
    }

    @Test
    void shouldMapSearchRowsAndSqlResultSet() {
        com.alicloud.openservices.tablestore.model.search.SearchResponse searchResponse =
                new com.alicloud.openservices.tablestore.model.search.SearchResponse(new com.alicloud.openservices.tablestore.model.Response());
        searchResponse.setRows(List.of(orderRow("s-1", 1L, 21), orderRow("s-2", 2L, 22)));

        List<OrderEntity> searched = mapper.fromSearchResponse(searchResponse, OrderEntity.class);

        assertEquals(2, searched.size());
        assertEquals("s-1", searched.get(0).id);
        assertEquals("s-2", searched.get(1).id);

        com.alicloud.openservices.tablestore.model.sql.SQLResultSet resultSet = new FakeSqlResultSet(
                List.of(
                        new FakeSqlRow(Map.of("id", "sql-1", "amount", 31L)),
                        new FakeSqlRow(Map.of("id", "sql-2", "amount", 32L))
                )
        );

        List<String> sqlRows = mapper.fromSqlResultSet(resultSet, row -> row.getString("id") + ":" + row.getLong("amount"));

        assertEquals(List.of("sql-1:31", "sql-2:32"), sqlRows);
    }

    @Test
    void shouldExposeBatchWriteResult() {
        BatchWriteRowResponse response = new BatchWriteRowResponse(new com.alicloud.openservices.tablestore.model.Response());
        response.addRowResult(new BatchWriteRowResponse.RowResult("orders", orderRow("o-1", 1L, 11), (com.alicloud.openservices.tablestore.model.ConsumedCapacity) null, 0));
        response.addRowResult(new BatchWriteRowResponse.RowResult("orders", null, new com.alicloud.openservices.tablestore.model.Error("OTSConditionCheckFail", "failed"), 1));

        BatchWriteResult result = mapper.toBatchWriteResult(response);

        assertEquals(1, result.getSucceeded().size());
        assertEquals(1, result.getFailed().size());
        assertEquals(1, result.getFailed().get(0).index());
        assertFalse(result.isAllSucceeded());
    }

    @Test
    void shouldSupportRepositoryBatchOperationsAndConditionalWrites() {
        AtomicReference<Object> capturedRequest = new AtomicReference<>();
        com.alicloud.openservices.tablestore.SyncClientInterface client =
                (com.alicloud.openservices.tablestore.SyncClientInterface) Proxy.newProxyInstance(
                        getClass().getClassLoader(),
                        new Class[]{com.alicloud.openservices.tablestore.SyncClientInterface.class},
                        (proxy, method, args) -> {
                            if ("putRow".equals(method.getName())) {
                                capturedRequest.set(args[0]);
                                return new com.alicloud.openservices.tablestore.model.PutRowResponse(
                                        new com.alicloud.openservices.tablestore.model.Response(),
                                        orderRow("x-1", 1L, 7),
                                        new com.alicloud.openservices.tablestore.model.ConsumedCapacity(
                                                new com.alicloud.openservices.tablestore.model.CapacityUnit()
                                        )
                                );
                            }
                            if ("updateRow".equals(method.getName())) {
                                capturedRequest.set(args[0]);
                                return new com.alicloud.openservices.tablestore.model.UpdateRowResponse(
                                        new com.alicloud.openservices.tablestore.model.Response(),
                                        orderRow("x-1", 1L, 9),
                                        new com.alicloud.openservices.tablestore.model.ConsumedCapacity(
                                                new com.alicloud.openservices.tablestore.model.CapacityUnit()
                                        )
                                );
                            }
                            if ("deleteRow".equals(method.getName())) {
                                capturedRequest.set(args[0]);
                                return new com.alicloud.openservices.tablestore.model.DeleteRowResponse(
                                        new com.alicloud.openservices.tablestore.model.Response(),
                                        orderRow("x-1", 1L, 9),
                                        new com.alicloud.openservices.tablestore.model.ConsumedCapacity(
                                                new com.alicloud.openservices.tablestore.model.CapacityUnit()
                                        )
                                );
                            }
                            if ("batchWriteRow".equals(method.getName())) {
                                capturedRequest.set(args[0]);
                                return new BatchWriteRowResponse(new com.alicloud.openservices.tablestore.model.Response());
                            }
                            if ("batchGetRow".equals(method.getName())) {
                                capturedRequest.set(args[0]);
                                BatchGetRowResponse response = new BatchGetRowResponse(new com.alicloud.openservices.tablestore.model.Response());
                                response.addResult(new BatchGetRowResponse.RowResult("orders", orderRow("x-1", 1L, 7), null, 0));
                                response.addResult(new BatchGetRowResponse.RowResult("orders", orderRow("x-2", 2L, 8), null, 1));
                                return response;
                            }
                            if ("getRange".equals(method.getName())) {
                                capturedRequest.set(args[0]);
                                GetRangeResponse response = new GetRangeResponse(
                                        new com.alicloud.openservices.tablestore.model.Response(),
                                        new com.alicloud.openservices.tablestore.model.ConsumedCapacity(
                                                new com.alicloud.openservices.tablestore.model.CapacityUnit()
                                        )
                                );
                                response.setRows(List.of(orderRow("x-3", 3L, 10)));
                                response.setNextStartPrimaryKey(new com.alicloud.openservices.tablestore.model.PrimaryKey(new PrimaryKeyColumn[]{
                                        new PrimaryKeyColumn("order_id", PrimaryKeyValue.fromString("x-4")),
                                        new PrimaryKeyColumn("partition", PrimaryKeyValue.fromLong(3L))
                                }));
                                response.setNextToken(new byte[]{9, 9});
                                return response;
                            }
                            if ("getRow".equals(method.getName())) {
                                capturedRequest.set(args[0]);
                                return new com.alicloud.openservices.tablestore.model.GetRowResponse(
                                        new com.alicloud.openservices.tablestore.model.Response(),
                                        orderRow("x-9", 9L, 19),
                                        new com.alicloud.openservices.tablestore.model.ConsumedCapacity(
                                                new com.alicloud.openservices.tablestore.model.CapacityUnit()
                                        )
                                    );
                            }
                            if ("search".equals(method.getName())) {
                                capturedRequest.set(args[0]);
                                com.alicloud.openservices.tablestore.model.search.SearchResponse response =
                                        new com.alicloud.openservices.tablestore.model.search.SearchResponse(
                                                new com.alicloud.openservices.tablestore.model.Response()
                                        );
                                response.setRows(List.of(orderRow("x-5", 5L, 15)));
                                response.setNextToken(new byte[]{5});
                                return response;
                            }
                            if ("sqlQuery".equals(method.getName())) {
                                capturedRequest.set(args[0]);
                                return new com.alicloud.openservices.tablestore.model.sql.SQLQueryResponse(
                                        new com.alicloud.openservices.tablestore.model.Response(),
                                        java.util.Map.of(),
                                        com.alicloud.openservices.tablestore.model.sql.SQLPayloadVersion.SQL_FLAT_BUFFERS,
                                        com.alicloud.openservices.tablestore.model.sql.SQLStatementType.SQL_SELECT,
                                        com.aliyun.ots.thirdparty.com.google.protobuf.ByteString.EMPTY
                                ) {
                                    @Override
                                    public com.alicloud.openservices.tablestore.model.sql.SQLResultSet getSQLResultSet() {
                                        return new FakeSqlResultSet(
                                                List.of(new FakeSqlRow(Map.of("id", "sql-1", "amount", 41L)))
                                        );
                                    }
                                };
                            }
                            return null;
                        }
                );

        TableStoreRepository<OrderEntity, OrderKey> repository = new TableStoreRepository<>(OrderEntity.class, client, mapper);
        Condition condition = new Condition(RowExistenceExpectation.EXPECT_EXIST);

        repository.save(newOrder("x-1", 1L, 7), condition);
        assertSame(condition, ((com.alicloud.openservices.tablestore.model.PutRowRequest) capturedRequest.get()).getRowChange().getCondition());

        repository.update(newOrder("x-1", 1L, 9), condition);
        assertSame(condition, ((com.alicloud.openservices.tablestore.model.UpdateRowRequest) capturedRequest.get()).getRowChange().getCondition());

        repository.delete(newKey("x-1", 1L), condition);
        assertSame(condition, ((com.alicloud.openservices.tablestore.model.DeleteRowRequest) capturedRequest.get()).getRowChange().getCondition());

        repository.saveAll(List.of(newOrder("x-1", 1L, 7), newOrder("x-2", 2L, 8)), condition, true);
        assertInstanceOf(BatchWriteRowRequest.class, capturedRequest.get());
        assertTrue(((BatchWriteRowRequest) capturedRequest.get()).isAtomic());

        List<OrderEntity> entities = repository.findAll(List.of(newKey("x-1", 1L), newKey("x-2", 2L)));
        assertEquals(2, entities.size());
        assertEquals("x-1", entities.get(0).id);
        assertEquals("x-2", entities.get(1).id);
        assertInstanceOf(BatchGetRowRequest.class, capturedRequest.get());

        BatchGetResult<OrderEntity> getResult = repository.findAllResult(List.of(newKey("x-1", 1L), newKey("x-2", 2L)));
        assertTrue(getResult.isAllSucceeded());
        assertEquals(2, getResult.getSucceeded().size());

        GetRowRequest getRowRequest = mapper.toGetRowRequest(OrderEntity.class, newKey("x-9", 9L));
        OrderEntity loaded = repository.find(getRowRequest);
        assertEquals("x-9", loaded.id);
        assertInstanceOf(GetRowRequest.class, capturedRequest.get());

        BatchGetRowRequest batchGetRowRequest = mapper.toBatchGetRowRequest(OrderEntity.class, List.of(newKey("x-1", 1L), newKey("x-2", 2L)));
        List<OrderEntity> entitiesByRequest = repository.findAll(batchGetRowRequest);
        assertEquals(2, entitiesByRequest.size());
        assertInstanceOf(BatchGetRowRequest.class, capturedRequest.get());

        BatchGetResult<OrderEntity> getResultByRequest = repository.findAllResult(batchGetRowRequest);
        assertTrue(getResultByRequest.isAllSucceeded());
        assertEquals(2, getResultByRequest.getSucceeded().size());

        GetRangeRequest getRangeRequest = new GetRangeRequest(rangeCriteria());
        RangeQueryResult<OrderEntity> rangeResult = repository.findRange(getRangeRequest);
        assertEquals(1, rangeResult.getRows().size());
        assertEquals("x-3", rangeResult.getRows().get(0).id);
        assertTrue(rangeResult.hasMore());
        assertInstanceOf(GetRangeRequest.class, capturedRequest.get());

        com.alicloud.openservices.tablestore.model.search.SearchRequest searchRequest =
                new com.alicloud.openservices.tablestore.model.search.SearchRequest();
        List<OrderEntity> searched = repository.searchRows(searchRequest);
        assertEquals(1, searched.size());
        assertEquals("x-5", searched.get(0).id);

        com.alicloud.openservices.tablestore.model.sql.SQLQueryRequest sqlQueryRequest =
                new com.alicloud.openservices.tablestore.model.sql.SQLQueryRequest("select * from orders");
        List<String> sqlMapped = repository.sqlQuery(sqlQueryRequest, row -> row.getString("id") + ":" + row.getLong("amount"));
        assertEquals(List.of("sql-1:41"), sqlMapped);

        BatchWriteResult writeResult = repository.saveAllResult(List.of(newOrder("x-1", 1L, 7)), condition, true);
        assertTrue(writeResult.isAllSucceeded());
    }

    private static RangeRowQueryCriteria rangeCriteria() {
        RangeRowQueryCriteria criteria = new RangeRowQueryCriteria("orders");
        criteria.setDirection(Direction.FORWARD);
        criteria.setInclusiveStartPrimaryKey(new com.alicloud.openservices.tablestore.model.PrimaryKey(new PrimaryKeyColumn[]{
                new PrimaryKeyColumn("order_id", PrimaryKeyValue.fromString("x-1")),
                new PrimaryKeyColumn("partition", PrimaryKeyValue.fromLong(1L))
        }));
        criteria.setExclusiveEndPrimaryKey(new com.alicloud.openservices.tablestore.model.PrimaryKey(new PrimaryKeyColumn[]{
                new PrimaryKeyColumn("order_id", PrimaryKeyValue.fromString("x-9")),
                new PrimaryKeyColumn("partition", PrimaryKeyValue.fromLong(9L))
        }));
        criteria.setLimit(10);
        return criteria;
    }

    @Table("orders")
    static class OrderEntity {
        @io.vacivor.tablix.annotation.PrimaryKey(value = "order_id", order = 1)
        private String id;

        @io.vacivor.tablix.annotation.PrimaryKey(order = 2)
        private Long partition;

        @io.vacivor.tablix.annotation.Column
        private Integer amount;

        @io.vacivor.tablix.annotation.Column(typeHandler = StatusTypeHandler.class)
        private Status status;

        @io.vacivor.tablix.annotation.Column
        private Boolean paid;

        @io.vacivor.tablix.annotation.Column
        private Double score;

        @io.vacivor.tablix.annotation.Column
        private byte[] payload;

        @io.vacivor.tablix.annotation.Column
        private Instant createdAt;

        @io.vacivor.tablix.annotation.Column(includeNull = true)
        private String note;

        @Ignore
        private String ignored;
    }

    static class OrderKey {
        private String id;
        private Long partition;
    }

    @Table("auto_orders")
    static class AutoIncrementEntity {
        @io.vacivor.tablix.annotation.PrimaryKey(order = 1, autoIncrement = true)
        private Long id;

        @io.vacivor.tablix.annotation.PrimaryKey(order = 2)
        private String scope;
    }

    @Table("null_columns")
    static class NullColumnEntity {
        @io.vacivor.tablix.annotation.PrimaryKey(order = 1)
        private String id;

        @io.vacivor.tablix.annotation.Column
        private String hidden;

        @io.vacivor.tablix.annotation.Column(includeNull = true)
        private String visible;
    }

    enum Status {
        CREATED,
        PAID
    }

    @Table("rich_types")
    static class RichTypeEntity {
        @io.vacivor.tablix.annotation.PrimaryKey(order = 1)
        private String id;

        @io.vacivor.tablix.annotation.Column
        private BigDecimal amount;

        @io.vacivor.tablix.annotation.Column
        private BigInteger bigInteger;

        @io.vacivor.tablix.annotation.Column
        private LocalDateTime localDateTime;

        @io.vacivor.tablix.annotation.Column
        private LocalDate localDate;

        @io.vacivor.tablix.annotation.Column
        private LocalTime localTime;

        @io.vacivor.tablix.annotation.Column
        private OffsetDateTime offsetDateTime;
    }

    public static class StatusTypeHandler extends AbstractTypeHandler<Status> {
        @Override
        public ColumnValue toColumnValue(Status value) {
            return ColumnValue.fromString(value.name().toLowerCase());
        }

        @Override
        public Status fromColumnValue(ColumnValue value) {
            return Status.valueOf(value.asString().toUpperCase());
        }
    }

    private static OrderEntity newOrder(String id, Long partition, Integer amount) {
        OrderEntity entity = new OrderEntity();
        entity.id = id;
        entity.partition = partition;
        entity.amount = amount;
        return entity;
    }

    private static OrderKey newKey(String id, Long partition) {
        OrderKey key = new OrderKey();
        key.id = id;
        key.partition = partition;
        return key;
    }

    private static Row orderRow(String id, Long partition, Integer amount) {
        return new Row(
                new com.alicloud.openservices.tablestore.model.PrimaryKey(new PrimaryKeyColumn[]{
                        new PrimaryKeyColumn("order_id", PrimaryKeyValue.fromString(id)),
                        new PrimaryKeyColumn("partition", PrimaryKeyValue.fromLong(partition))
                }),
                new com.alicloud.openservices.tablestore.model.Column[]{
                        new com.alicloud.openservices.tablestore.model.Column("amount", ColumnValue.fromLong(amount))
                }
        );
    }

    private static final class FakeSqlResultSet implements com.alicloud.openservices.tablestore.model.sql.SQLResultSet {
        private final List<com.alicloud.openservices.tablestore.model.sql.SQLRow> rows;
        private int index;

        private FakeSqlResultSet(List<com.alicloud.openservices.tablestore.model.sql.SQLRow> rows) {
            this.rows = rows;
        }

        @Override
        public com.alicloud.openservices.tablestore.model.sql.SQLTableMeta getSQLTableMeta() {
            return null;
        }

        @Override
        public boolean hasNext() {
            return index < rows.size();
        }

        @Override
        public com.alicloud.openservices.tablestore.model.sql.SQLRow next() {
            return rows.get(index++);
        }

        @Override
        public long rowCount() {
            return rows.size();
        }

        @Override
        public boolean absolute(int rowIndex) {
            if (rowIndex < 0 || rowIndex >= rows.size()) {
                return false;
            }
            index = rowIndex;
            return true;
        }
    }

    private static final class FakeSqlRow implements com.alicloud.openservices.tablestore.model.sql.SQLRow {
        private final Map<String, Object> values;

        private FakeSqlRow(Map<String, Object> values) {
            this.values = values;
        }

        @Override
        public Object get(int columnIndex) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Object get(String name) {
            return values.get(name);
        }

        @Override
        public String getString(int columnIndex) {
            throw new UnsupportedOperationException();
        }

        @Override
        public String getString(String name) {
            return (String) values.get(name);
        }

        @Override
        public Long getLong(int columnIndex) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Long getLong(String name) {
            return (Long) values.get(name);
        }

        @Override
        public Boolean getBoolean(int columnIndex) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Boolean getBoolean(String name) {
            return (Boolean) values.get(name);
        }

        @Override
        public Double getDouble(int columnIndex) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Double getDouble(String name) {
            return (Double) values.get(name);
        }

        @Override
        public java.time.ZonedDateTime getDateTime(int columnIndex) {
            throw new UnsupportedOperationException();
        }

        @Override
        public java.time.ZonedDateTime getDateTime(String name) {
            return (java.time.ZonedDateTime) values.get(name);
        }

        @Override
        public java.time.Duration getTime(int columnIndex) {
            throw new UnsupportedOperationException();
        }

        @Override
        public java.time.Duration getTime(String name) {
            return (java.time.Duration) values.get(name);
        }

        @Override
        public LocalDate getDate(int columnIndex) {
            throw new UnsupportedOperationException();
        }

        @Override
        public LocalDate getDate(String name) {
            return (LocalDate) values.get(name);
        }

        @Override
        public ByteBuffer getBinary(int columnIndex) {
            throw new UnsupportedOperationException();
        }

        @Override
        public ByteBuffer getBinary(String name) {
            return (ByteBuffer) values.get(name);
        }

        @Override
        public String toDebugString() {
            return values.toString();
        }
    }
}

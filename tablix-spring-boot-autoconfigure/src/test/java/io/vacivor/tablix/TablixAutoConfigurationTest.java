package io.vacivor.tablix;

import com.alicloud.openservices.tablestore.model.BatchGetRowRequest;
import com.alicloud.openservices.tablestore.model.BatchGetRowResponse;
import com.alicloud.openservices.tablestore.model.BatchWriteRowResponse;
import com.alicloud.openservices.tablestore.model.Condition;
import com.alicloud.openservices.tablestore.model.Direction;
import com.alicloud.openservices.tablestore.model.GetRangeRequest;
import com.alicloud.openservices.tablestore.model.GetRangeResponse;
import com.alicloud.openservices.tablestore.model.GetRowRequest;
import com.alicloud.openservices.tablestore.model.PrimaryKey;
import com.alicloud.openservices.tablestore.model.PrimaryKeyColumn;
import com.alicloud.openservices.tablestore.model.PrimaryKeyValue;
import com.alicloud.openservices.tablestore.model.RangeRowQueryCriteria;
import com.alicloud.openservices.tablestore.model.Row;
import com.alicloud.openservices.tablestore.model.RowExistenceExpectation;
import com.alicloud.openservices.tablestore.SyncClientInterface;
import com.alicloud.openservices.tablestore.model.search.SearchRequest;
import com.alicloud.openservices.tablestore.model.search.SearchResponse;
import com.alicloud.openservices.tablestore.model.sql.SQLPayloadVersion;
import com.alicloud.openservices.tablestore.model.sql.SQLQueryRequest;
import com.alicloud.openservices.tablestore.model.sql.SQLQueryResponse;
import com.alicloud.openservices.tablestore.model.sql.SQLResultSet;
import com.alicloud.openservices.tablestore.model.sql.SQLRow;
import com.alicloud.openservices.tablestore.model.sql.SQLStatementType;
import io.vacivor.tablix.core.BatchGetResult;
import io.vacivor.tablix.core.BatchWriteResult;
import io.vacivor.tablix.core.RangeQueryResult;
import io.vacivor.tablix.core.TableStoreMapper;
import io.vacivor.tablix.core.TableStoreRepository;
import io.vacivor.tablix.core.TableStoreRepositoryFactory;
import io.vacivor.tablix.handler.LocalDateTimeAsEpochMillisTypeHandler;
import io.vacivor.tablix.handler.LocalDateTimeStorageStrategy;
import io.vacivor.tablix.handler.TypeHandlerRegistry;
import io.vacivor.tablix.spring.EnableTablixRepositories;
import io.vacivor.tablix.spring.TablixAutoConfiguration;
import io.vacivor.tablix.spring.TablixRepository;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TablixAutoConfigurationTest {
    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(TestClientConfiguration.class)
            .withConfiguration(org.springframework.boot.autoconfigure.AutoConfigurations.of(TablixAutoConfiguration.class));

    @Test
    void shouldAutoConfigureMapperAndRepositoryFactory() {
        contextRunner.run(context -> {
            TableStoreMapper mapper = context.getBean(TableStoreMapper.class);
            TableStoreRepositoryFactory factory = context.getBean(TableStoreRepositoryFactory.class);
            SyncClientInterface client = context.getBean(SyncClientInterface.class);

            assertSame(mapper, factory.getMapper());
            assertSame(client, factory.getClient());

            TableStoreRepository<TestEntity, TestKey> repository = factory.getRepository(TestEntity.class);
            assertEquals(TestEntity.class, repository.getEntityType());
            assertSame(mapper, repository.getMapper());
        });
    }

    @Test
    void shouldConfigureEpochMillisTimeStrategyFromProperties() {
        contextRunner
                .withPropertyValues(
                        "tablix.time.local-date-time-storage=EPOCH_MILLIS",
                        "tablix.time.local-date-time-zone-id=Asia/Shanghai"
                )
                .run(context -> {
                    TypeHandlerRegistry registry = context.getBean(TypeHandlerRegistry.class);

                    assertEquals(LocalDateTimeStorageStrategy.EPOCH_MILLIS, registry.getTimeStrategy().getLocalDateTimeStorageStrategy());
                    assertEquals(ZoneId.of("Asia/Shanghai"), registry.getTimeStrategy().getLocalDateTimeZoneId());
                    assertInstanceOf(LocalDateTimeAsEpochMillisTypeHandler.class, registry.resolve(LocalDateTime.class));
                });
    }

    @Test
    void shouldScanAndRegisterRepositoryInterfaces() {
        new ApplicationContextRunner()
                .withUserConfiguration(TestClientConfiguration.class, TestRepositoryConfiguration.class)
                .withConfiguration(org.springframework.boot.autoconfigure.AutoConfigurations.of(TablixAutoConfiguration.class))
                .run(context -> {
                    TestEntityRepository repository = context.getBean(TestEntityRepository.class);
                    TableStoreRepositoryFactory factory = context.getBean(TableStoreRepositoryFactory.class);

                    assertNotNull(repository);
                    assertNotNull(factory);
                    assertEquals(TestEntityRepository.class.getName() + " proxy", repository.toString());
                });
    }

    @Test
    void shouldExposeBatchAndConditionalMethodsOnScannedRepository() {
        Condition condition = new Condition(RowExistenceExpectation.EXPECT_EXIST);

        new ApplicationContextRunner()
                .withUserConfiguration(AdvancedClientConfiguration.class, TestRepositoryConfiguration.class)
                .withConfiguration(org.springframework.boot.autoconfigure.AutoConfigurations.of(TablixAutoConfiguration.class))
                .run(context -> {
                    TestEntityRepository repository = context.getBean(TestEntityRepository.class);
                    TestEntity entity = new TestEntity();
                    entity.id = "single-id";
                    TestKey key = new TestKey();
                    key.id = "single-id";
                    TestKey key2 = new TestKey();
                    key2.id = "batch-id";

                    repository.save(entity, condition);
                    repository.update(entity, condition);
                    repository.delete(key, condition);
                    repository.saveAll(List.of(entity), condition, true);
                    repository.updateAll(List.of(entity), condition, true);
                    repository.deleteAll(List.of(key), condition, true);
                    List<TestEntity> entities = repository.findAll(List.of(key, key2));
                    BatchGetResult<TestEntity> getResult = repository.findAllResult(List.of(key, key2));
                    TestEntity byRequest = repository.find(new GetRowRequest(new com.alicloud.openservices.tablestore.model.SingleRowQueryCriteria("boot_test")));
                    List<TestEntity> entitiesByRequest = repository.findAll(batchGetRequest("batch-id"));
                    BatchGetResult<TestEntity> getResultByRequest = repository.findAllResult(batchGetRequest("batch-id"));
                    RangeQueryResult<TestEntity> rangeResult = repository.findRange(rangeRequest());
                    SearchResponse searchResponse = repository.search(new SearchRequest());
                    List<TestEntity> searchRows = repository.searchRows(new SearchRequest());
                    SQLQueryResponse sqlResponse = repository.sqlQuery(new SQLQueryRequest("select * from boot_test"));
                    List<String> sqlRows = repository.sqlQuery(new SQLQueryRequest("select id from boot_test"), row -> row.getString("id"));
                    BatchWriteResult saveResult = repository.saveAllResult(List.of(entity), condition, true);
                    BatchWriteResult updateResult = repository.updateAllResult(List.of(entity), condition, true);
                    BatchWriteResult deleteResult = repository.deleteAllResult(List.of(key), condition, true);
                    TestEntity loaded = repository.findRequired(key);

                    assertEquals(1, entities.size());
                    assertEquals("batch-id", entities.get(0).id);
                    assertEquals(1, getResult.getSucceeded().size());
                    assertTrue(getResult.isAllSucceeded());
                    assertEquals("batch-id", byRequest.id);
                    assertEquals(1, entitiesByRequest.size());
                    assertEquals(1, getResultByRequest.getSucceeded().size());
                    assertEquals(1, rangeResult.getRows().size());
                    assertTrue(rangeResult.hasMore());
                    assertEquals(1, searchResponse.getRows().size());
                    assertEquals(1, searchRows.size());
                    assertEquals("search-id", searchRows.get(0).id);
                    assertEquals(SQLStatementType.SQL_SELECT, sqlResponse.getSQLStatementType());
                    assertEquals(List.of("sql-id"), sqlRows);
                    assertTrue(saveResult.isAllSucceeded());
                    assertTrue(updateResult.isAllSucceeded());
                    assertTrue(deleteResult.isAllSucceeded());
                    assertEquals("batch-id", loaded.id);
                });
    }

    @org.springframework.context.annotation.Configuration(proxyBeanMethods = false)
    static class TestClientConfiguration {
        @org.springframework.context.annotation.Bean
        SyncClientInterface syncClientInterface() {
            return (SyncClientInterface) java.lang.reflect.Proxy.newProxyInstance(
                    getClass().getClassLoader(),
                    new Class[]{SyncClientInterface.class},
                    (proxy, method, args) -> {
                        if ("toString".equals(method.getName())) {
                            return "testSyncClient";
                        }
                        if ("hashCode".equals(method.getName())) {
                            return System.identityHashCode(proxy);
                        }
                        if ("equals".equals(method.getName())) {
                            return proxy == args[0];
                        }
                        return null;
                    }
            );
        }
    }

    @org.springframework.context.annotation.Configuration(proxyBeanMethods = false)
    @EnableTablixRepositories(basePackageClasses = TestEntityRepository.class)
    static class TestRepositoryConfiguration {
    }

    @org.springframework.context.annotation.Configuration(proxyBeanMethods = false)
    static class AdvancedClientConfiguration {
        @org.springframework.context.annotation.Bean
        SyncClientInterface syncClientInterface() {
            return (SyncClientInterface) java.lang.reflect.Proxy.newProxyInstance(
                    getClass().getClassLoader(),
                    new Class[]{SyncClientInterface.class},
                    (proxy, method, args) -> {
                        if ("batchGetRow".equals(method.getName())) {
                            BatchGetRowResponse response = new BatchGetRowResponse(new com.alicloud.openservices.tablestore.model.Response());
                            response.addResult(new BatchGetRowResponse.RowResult("boot_test", row("batch-id"), null, 0));
                            return response;
                        }
                        if ("getRow".equals(method.getName())) {
                            return new com.alicloud.openservices.tablestore.model.GetRowResponse(
                                    new com.alicloud.openservices.tablestore.model.Response(),
                                    row("batch-id"),
                                    new com.alicloud.openservices.tablestore.model.ConsumedCapacity(
                                            new com.alicloud.openservices.tablestore.model.CapacityUnit()
                                    )
                            );
                        }
                        if ("batchWriteRow".equals(method.getName())) {
                            return new BatchWriteRowResponse(new com.alicloud.openservices.tablestore.model.Response());
                        }
                        if ("getRange".equals(method.getName())) {
                            GetRangeResponse response = new GetRangeResponse(
                                    new com.alicloud.openservices.tablestore.model.Response(),
                                    new com.alicloud.openservices.tablestore.model.ConsumedCapacity(
                                            new com.alicloud.openservices.tablestore.model.CapacityUnit()
                                    )
                            );
                            response.setRows(List.of(row("range-id")));
                            response.setNextStartPrimaryKey(new PrimaryKey(new PrimaryKeyColumn[]{
                                    new PrimaryKeyColumn("id", PrimaryKeyValue.fromString("range-next"))
                            }));
                            response.setNextToken(new byte[]{7});
                            return response;
                        }
                        if ("search".equals(method.getName())) {
                            SearchResponse response = new SearchResponse(new com.alicloud.openservices.tablestore.model.Response());
                            response.setRows(List.of(row("search-id")));
                            response.setNextToken(new byte[]{3});
                            return response;
                        }
                        if ("sqlQuery".equals(method.getName())) {
                            return new SQLQueryResponse(
                                    new com.alicloud.openservices.tablestore.model.Response(),
                                    Map.of(),
                                    SQLPayloadVersion.SQL_FLAT_BUFFERS,
                                    SQLStatementType.SQL_SELECT,
                                    com.aliyun.ots.thirdparty.com.google.protobuf.ByteString.EMPTY
                            ) {
                                @Override
                                public SQLResultSet getSQLResultSet() {
                                    return new SQLResultSet() {
                                        private int index;

                                        @Override
                                        public com.alicloud.openservices.tablestore.model.sql.SQLTableMeta getSQLTableMeta() {
                                            return null;
                                        }

                                        @Override
                                        public boolean hasNext() {
                                            return index == 0;
                                        }

                                        @Override
                                        public SQLRow next() {
                                            index++;
                                            return new SQLRow() {
                                                @Override
                                                public Object get(int columnIndex) {
                                                    throw new UnsupportedOperationException();
                                                }

                                                @Override
                                                public Object get(String name) {
                                                    return "sql-id";
                                                }

                                                @Override
                                                public String getString(int columnIndex) {
                                                    throw new UnsupportedOperationException();
                                                }

                                                @Override
                                                public String getString(String name) {
                                                    return "sql-id";
                                                }

                                                @Override
                                                public Long getLong(int columnIndex) {
                                                    throw new UnsupportedOperationException();
                                                }

                                                @Override
                                                public Long getLong(String name) {
                                                    return null;
                                                }

                                                @Override
                                                public Boolean getBoolean(int columnIndex) {
                                                    throw new UnsupportedOperationException();
                                                }

                                                @Override
                                                public Boolean getBoolean(String name) {
                                                    return null;
                                                }

                                                @Override
                                                public Double getDouble(int columnIndex) {
                                                    throw new UnsupportedOperationException();
                                                }

                                                @Override
                                                public Double getDouble(String name) {
                                                    return null;
                                                }

                                                @Override
                                                public java.time.ZonedDateTime getDateTime(int columnIndex) {
                                                    throw new UnsupportedOperationException();
                                                }

                                                @Override
                                                public java.time.ZonedDateTime getDateTime(String name) {
                                                    return null;
                                                }

                                                @Override
                                                public java.time.Duration getTime(int columnIndex) {
                                                    throw new UnsupportedOperationException();
                                                }

                                                @Override
                                                public java.time.Duration getTime(String name) {
                                                    return null;
                                                }

                                                @Override
                                                public java.time.LocalDate getDate(int columnIndex) {
                                                    throw new UnsupportedOperationException();
                                                }

                                                @Override
                                                public java.time.LocalDate getDate(String name) {
                                                    return null;
                                                }

                                                @Override
                                                public java.nio.ByteBuffer getBinary(int columnIndex) {
                                                    throw new UnsupportedOperationException();
                                                }

                                                @Override
                                                public java.nio.ByteBuffer getBinary(String name) {
                                                    return null;
                                                }

                                                @Override
                                                public String toDebugString() {
                                                    return "sql-id";
                                                }
                                            };
                                        }

                                        @Override
                                        public long rowCount() {
                                            return 1;
                                        }

                                        @Override
                                        public boolean absolute(int rowIndex) {
                                            index = rowIndex;
                                            return rowIndex == 0;
                                        }
                                    };
                                }
                            };
                        }
                        if ("putRow".equals(method.getName())) {
                            return new com.alicloud.openservices.tablestore.model.PutRowResponse(
                                    new com.alicloud.openservices.tablestore.model.Response(),
                                    row("single-id"),
                                    new com.alicloud.openservices.tablestore.model.ConsumedCapacity(
                                            new com.alicloud.openservices.tablestore.model.CapacityUnit()
                                    )
                            );
                        }
                        if ("updateRow".equals(method.getName())) {
                            return new com.alicloud.openservices.tablestore.model.UpdateRowResponse(
                                    new com.alicloud.openservices.tablestore.model.Response(),
                                    row("single-id"),
                                    new com.alicloud.openservices.tablestore.model.ConsumedCapacity(
                                            new com.alicloud.openservices.tablestore.model.CapacityUnit()
                                    )
                            );
                        }
                        if ("deleteRow".equals(method.getName())) {
                            return new com.alicloud.openservices.tablestore.model.DeleteRowResponse(
                                    new com.alicloud.openservices.tablestore.model.Response(),
                                    row("single-id"),
                                    new com.alicloud.openservices.tablestore.model.ConsumedCapacity(
                                            new com.alicloud.openservices.tablestore.model.CapacityUnit()
                                    )
                            );
                        }
                        if ("toString".equals(method.getName())) {
                            return "advancedTestSyncClient";
                        }
                        if ("hashCode".equals(method.getName())) {
                            return System.identityHashCode(proxy);
                        }
                        if ("equals".equals(method.getName())) {
                            return proxy == args[0];
                        }
                        return null;
                    }
            );
        }
    }

    @io.vacivor.tablix.annotation.Table("boot_test")
    static class TestEntity {
        @io.vacivor.tablix.annotation.PrimaryKey(order = 1)
        private String id;
    }

    static class TestKey {
        private String id;
    }

    interface TestEntityRepository extends TablixRepository<TestEntity, TestKey> {
        default TestEntity findRequired(TestKey key) {
            TestEntity entity = find(key);
            if (entity == null) {
                throw new IllegalStateException("Entity not found");
            }
            return entity;
        }
    }

    private static Row row(String id) {
        return new Row(
                new PrimaryKey(new PrimaryKeyColumn[]{
                        new PrimaryKeyColumn("id", PrimaryKeyValue.fromString(id))
                }),
                new com.alicloud.openservices.tablestore.model.Column[0]
        );
    }

    private static BatchGetRowRequest batchGetRequest(String id) {
        BatchGetRowRequest request = new BatchGetRowRequest();
        com.alicloud.openservices.tablestore.model.MultiRowQueryCriteria criteria =
                new com.alicloud.openservices.tablestore.model.MultiRowQueryCriteria("boot_test");
        criteria.addRow(new PrimaryKey(new PrimaryKeyColumn[]{
                new PrimaryKeyColumn("id", PrimaryKeyValue.fromString(id))
        }));
        request.addMultiRowQueryCriteria(criteria);
        return request;
    }

    private static GetRangeRequest rangeRequest() {
        RangeRowQueryCriteria criteria = new RangeRowQueryCriteria("boot_test");
        criteria.setDirection(Direction.FORWARD);
        criteria.setInclusiveStartPrimaryKey(new PrimaryKey(new PrimaryKeyColumn[]{
                new PrimaryKeyColumn("id", PrimaryKeyValue.fromString("a"))
        }));
        criteria.setExclusiveEndPrimaryKey(new PrimaryKey(new PrimaryKeyColumn[]{
                new PrimaryKeyColumn("id", PrimaryKeyValue.fromString("z"))
        }));
        criteria.setLimit(10);
        return new GetRangeRequest(criteria);
    }
}

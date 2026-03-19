# Tablix

一个基于阿里云 TableStore Java SDK 的轻量对象映射层。

它的定位不是 ORM，而是在尽量复用 TableStore SDK 原生请求/响应模型的前提下，补上一层可维护的实体映射、`TypeHandler` 扩展和 Spring Boot 集成。

## 目录

- [特性概览](#特性概览)
- [模块结构](#模块结构)
- [快速开始](#快速开始)
- [查询与写入模型](#查询与写入模型)
- [注解说明](#注解说明)
- [TypeHandler 设计](#typehandler-设计)
- [时间策略](#时间策略)
- [自定义 TypeHandler](#自定义-typehandler)
- [直接使用 Mapper](#直接使用-mapper)
- [Spring Boot 自动装配](#spring-boot-自动装配)
- [Key 对象约定](#key-对象约定)
- [当前映射行为](#当前映射行为)
- [主要类](#主要类)
- [限制与注意事项](#限制与注意事项)
- [发布说明](#发布说明)
- [License](#license)
- [测试](#测试)

## 特性概览

- 使用 `@Table`、`@PrimaryKey`、`@Column`、`@Ignore` 声明映射
- 使用 `TypeHandler` 处理 Java 类型与 TableStore 值类型之间的转换
- 支持单行和批量 `put` / `update` / `get` / `delete`
- 支持条件写入和批量结果对象
- 支持 `GetRowRequest`、`BatchGetRowRequest`、`GetRangeRequest` 这类 SDK 原生请求直通
- 支持 `SearchRequest`、`SQLQueryRequest` 的薄封装
- 支持字段级自定义 `TypeHandler`
- 支持主键自增占位符
- 支持 Spring Boot 自动装配、repository 工厂、repository 扫描注册

## 模块结构

项目现在是标准 starter 多模块结构：

- [tablix-core](/Users/valurno/Temporary/tablix/tablix-core)
- [tablix-examples](/Users/valurno/Temporary/tablix/tablix-examples)
- [tablix-spring-boot-autoconfigure](/Users/valurno/Temporary/tablix/tablix-spring-boot-autoconfigure)
- [tablix-spring-boot-starter](/Users/valurno/Temporary/tablix/tablix-spring-boot-starter)

模块职责：

- `tablix-core`：纯映射能力，不依赖 Spring
- `tablix-examples`：示例实体和示例用法
- `tablix-spring-boot-autoconfigure`：自动配置、properties、repository 扫描注册
- `tablix-spring-boot-starter`：给业务项目引入的聚合依赖，包含一个最小 marker 类 [TablixStarterMarker.java](/Users/valurno/Temporary/tablix/tablix-spring-boot-starter/src/main/java/io/vacivor/tablix/starter/TablixStarterMarker.java)

典型发布坐标会是：

- `io.vacivor:tablix-core`
- `io.vacivor:tablix-examples`
- `io.vacivor:tablix-spring-boot-autoconfigure`
- `io.vacivor:tablix-spring-boot-starter`

业务项目通常只需要引入 starter。

## 快速开始

### 1. 定义实体

```java
import io.vacivor.tablix.annotation.Column;
import io.vacivor.tablix.annotation.PrimaryKey;
import io.vacivor.tablix.annotation.Table;

import java.time.Instant;

@Table("orders")
public class OrderEntity {
    @PrimaryKey(value = "order_id", order = 1)
    private String orderId;

    @PrimaryKey(order = 2)
    private Long partitionKey;

    @Column
    private Integer amount;

    @Column
    private Instant createdAt;

    @Column(includeNull = true)
    private String note;

    public OrderEntity() {
    }
}
```

### 2. 创建 `TableStoreRepository`

```java
import com.alicloud.openservices.tablestore.SyncClient;
import io.vacivor.tablix.core.TableStoreRepository;

SyncClient client = new SyncClient(
        endpoint,
        accessKeyId,
        accessKeySecret,
        instanceName
);

TableStoreRepository<OrderEntity, OrderKey> repository =
        new TableStoreRepository<>(OrderEntity.class, client);
```

如果你在 Spring Boot 里使用，也可以直接注入 repository 工厂，见下面的 “Spring Boot 自动装配”。

如果你要让 `LocalDateTime` 按 epoch millis 存储，可以显式创建 mapper：

```java
import io.vacivor.tablix.core.TableStoreMapper;
import io.vacivor.tablix.handler.TimeStrategy;

TableStoreMapper mapper = new TableStoreMapper(
        TimeStrategy.epochMillis(ZoneId.of("Asia/Shanghai"))
);
```

### 3. 保存

```java
OrderEntity entity = new OrderEntity();
entity.setOrderId("o-1001");
entity.setPartitionKey(1L);
entity.setAmount(199);
entity.setCreatedAt(Instant.now());

repository.save(entity);
```

### 4. 查询

```java
OrderKey key = new OrderKey("o-1001", 1L);
OrderEntity entity = repository.find(key);
```

### 5. 更新

```java
OrderEntity entity = new OrderEntity();
entity.setOrderId("o-1001");
entity.setPartitionKey(1L);
entity.setAmount(299);
entity.setNote(null);

repository.update(entity);
```

### 6. 删除

```java
repository.delete(new OrderKey("o-1001", 1L));
```

## 查询与写入模型

当前这套库的设计原则是：

- 写入侧提供实体映射和 repository 风格 API
- 查询侧尽量复用 SDK 原生请求对象
- 不重复发明一套 TableStore 查询语言

因此推荐这样理解：

- `save` / `update` / `delete`：业务友好的实体写入入口
- `find(key)` / `findAll(keys)`：主键查询快捷入口
- `find(GetRowRequest)` / `findAll(BatchGetRowRequest)` / `findRange(GetRangeRequest)`：SDK request 直通入口
- `search(SearchRequest)` / `sqlQuery(SQLQueryRequest)`：保留 SDK 自己的响应模型

## 条件写入

```java
import com.alicloud.openservices.tablestore.model.Condition;
import io.vacivor.tablix.core.Conditions;

Condition expectExist = Conditions.expectExist();
repository.update(entity, expectExist);
repository.delete(key, expectExist);
```

也可以直接用 DSL 组合列条件：

```java
import com.alicloud.openservices.tablestore.model.RowExistenceExpectation;
import io.vacivor.tablix.core.ConditionOptions;
import io.vacivor.tablix.core.Conditions;

Condition condition = Conditions.of(
        RowExistenceExpectation.EXPECT_EXIST,
        Conditions.and(
                Conditions.eq("status", "PAID"),
                Conditions.ge("amount", 100L)
        )
);

repository.update(entity, condition);
```

如果你需要控制 `passIfMissing` 或 `latestVersionsOnly`：

```java
SingleColumnValueCondition statusCondition = Conditions.eq(
        "status",
        "PAID",
        ConditionOptions.of(true, false)
);
```

可用快捷项：

- `ConditionOptions.defaults()`
- `ConditionOptions.passIfMissing()`
- `ConditionOptions.allVersions()`

## 批量操作

```java
List<OrderEntity> entities = repository.findAll(List.of(
        new OrderKey("o-1001", 1L),
        new OrderKey("o-1002", 1L)
));

repository.saveAll(List.of(entity1, entity2));
repository.updateAll(List.of(entity1, entity2), expectExist, true);
repository.deleteAll(List.of(key1, key2));
```

批量语义：

- `findAll` 走 `BatchGetRow`
- `saveAll` / `updateAll` / `deleteAll` 走 `BatchWriteRow`
- `atomic = true` 时会把 `BatchWriteRowRequest` 标成原子批写
- `findAll` 是严格模式，只要有失败行就抛异常

如果你需要保留部分成功/失败明细，可以使用结果对象接口：

```java
BatchGetResult<OrderEntity> getResult = repository.findAllResult(List.of(key1, key2));
BatchWriteResult writeResult = repository.saveAllResult(List.of(entity1, entity2), condition, true);
```

相关类型：

- [BatchGetResult.java](/Users/valurno/Temporary/tablix/tablix-core/src/main/java/io/vacivor/tablix/core/BatchGetResult.java)
- [BatchWriteResult.java](/Users/valurno/Temporary/tablix/tablix-core/src/main/java/io/vacivor/tablix/core/BatchWriteResult.java)
- [RangeQueryResult.java](/Users/valurno/Temporary/tablix/tablix-core/src/main/java/io/vacivor/tablix/core/RangeQueryResult.java)

## 注解说明

### `@Table`

标记实体对应的 TableStore 表名。

```java
@Table("orders")
public class OrderEntity {
}
```

规则：

- 必填
- 不能为空字符串
- 只能标在类上

定义位置：[@Table](/Users/valurno/Temporary/tablix/tablix-core/src/main/java/io/vacivor/tablix/annotation/Table.java)

### `@PrimaryKey`

标记主键字段。

```java
@PrimaryKey(value = "order_id", order = 1)
private String orderId;
```

参数：

- `value`: TableStore 主键列名，默认使用字段名
- `order`: 主键顺序，必填，必须严格递增
- `autoIncrement`: 当字段值为 `null` 时，写入 `PrimaryKeyValue.AUTO_INCREMENT`
- `typeHandler`: 指定字段级 `TypeHandler`

规则：

- 每个实体至少要有一个 `@PrimaryKey`
- 不能与 `@Column` 同时标在同一个字段上
- `autoIncrement = true` 仅影响写入主键时的 `null` 值处理

定义位置：[@PrimaryKey](/Users/valurno/Temporary/tablix/tablix-core/src/main/java/io/vacivor/tablix/annotation/PrimaryKey.java)

### `@Column`

标记普通属性列。

```java
@Column(includeNull = true)
private String note;
```

参数：

- `value`: TableStore 列名，默认使用字段名
- `includeNull`: 是否显式处理 `null`
- `typeHandler`: 指定字段级 `TypeHandler`

规则：

- 未标注 `@Column` 的普通字段不会参与映射
- `put` 时，`includeNull = true` 且值为 `null` 会写入 `ColumnValue.INTERNAL_NULL_VALUE`
- `update` 时，`includeNull = true` 且值为 `null` 会删除该列

定义位置：[@Column](/Users/valurno/Temporary/tablix/tablix-core/src/main/java/io/vacivor/tablix/annotation/Column.java)

### `@Ignore`

显式忽略字段。

```java
@Ignore
private String transientField;
```

定义位置：[@Ignore](/Users/valurno/Temporary/tablix/tablix-core/src/main/java/io/vacivor/tablix/annotation/Ignore.java)

## TypeHandler 设计

核心接口：[@TypeHandler](/Users/valurno/Temporary/tablix/tablix-core/src/main/java/io/vacivor/tablix/handler/TypeHandler.java)

```java
public interface TypeHandler<T> {
    ColumnValue toColumnValue(T value);

    T fromColumnValue(ColumnValue value);

    PrimaryKeyValue toPrimaryKeyValue(T value);

    T fromPrimaryKeyValue(PrimaryKeyValue value);
}
```

设计思路：

- 主键和普通列共用一套类型转换扩展点
- 字段可以单独指定 handler
- 没指定时由 `TypeHandlerRegistry` 按 Java 类型解析默认 handler

默认注册类型见 [TypeHandlerRegistry.java](/Users/valurno/Temporary/tablix/tablix-core/src/main/java/io/vacivor/tablix/handler/TypeHandlerRegistry.java)：

- `String`
- `BigDecimal`
- `BigInteger`
- `Long` / `long`
- `Integer` / `int`
- `Boolean` / `boolean`
- `Double` / `double`
- `byte[]`
- `LocalDateTime`
- `LocalDate`
- `LocalTime`
- `OffsetDateTime`
- `Instant`
- `Enum`

当前默认序列化策略：

- `BigDecimal` 使用十进制字符串存储，避免精度损失
- `BigInteger` 使用十进制字符串存储
- `LocalDateTime` 默认使用 ISO-8601 字符串存储，避免引入时区猜测
- `LocalDate` / `LocalTime` 使用 ISO-8601 字符串存储
- `OffsetDateTime` 使用带偏移量的 ISO-8601 字符串存储，保留 offset 信息
- `Instant` 使用 epoch millis 的 `long` 存储

## 时间策略

`LocalDateTime` 支持两种默认存储策略：

- `ISO_STRING`
- `EPOCH_MILLIS`

相关类型定义：

- [TimeStrategy.java](/Users/valurno/Temporary/tablix/tablix-core/src/main/java/io/vacivor/tablix/handler/TimeStrategy.java)
- [LocalDateTimeStorageStrategy.java](/Users/valurno/Temporary/tablix/tablix-core/src/main/java/io/vacivor/tablix/handler/LocalDateTimeStorageStrategy.java)

默认行为：

- `TypeHandlerRegistry()` 使用 `TimeStrategy.defaultStrategy()`
- 默认策略等价于 `TimeStrategy.isoString()`
- 也就是 `LocalDateTime` 默认按字符串存储

配置 epoch 毫秒策略：

```java
import io.vacivor.tablix.core.TableStoreMapper;
import io.vacivor.tablix.handler.TimeStrategy;

TableStoreMapper mapper = new TableStoreMapper(
        TimeStrategy.epochMillis(ZoneId.of("Asia/Shanghai"))
);
```

epoch 策略的重要语义：

- `LocalDateTime` 本身没有时区
- 转成 epoch millis 时，必须先绑定一个 `ZoneId`
- 读回 `LocalDateTime` 时，也会使用同一个 `ZoneId`

所以如果你启用 `EPOCH_MILLIS`，需要把 `ZoneId` 当成数据协议的一部分固定下来。

## 自定义 TypeHandler

例如把枚举按小写字符串写入：

```java
import com.alicloud.openservices.tablestore.model.ColumnValue;
import io.vacivor.tablix.handler.AbstractTypeHandler;

public class OrderStatusTypeHandler extends AbstractTypeHandler<OrderStatus> {
    @Override
    public ColumnValue toColumnValue(OrderStatus value) {
        return ColumnValue.fromString(value.name().toLowerCase());
    }

    @Override
    public OrderStatus fromColumnValue(ColumnValue value) {
        return OrderStatus.valueOf(value.asString().toUpperCase());
    }
}
```

然后标在字段上：

```java
@Column(typeHandler = OrderStatusTypeHandler.class)
private OrderStatus status;
```

相关代码可参考 [OrderExample.java](/Users/valurno/Temporary/tablix/tablix-examples/src/main/java/io/vacivor/tablix/example/OrderExample.java)。

## 直接使用 Mapper

如果你不想走 repository，也可以直接用 `TableStoreMapper`。

```java
TableStoreMapper mapper = new TableStoreMapper();

PutRowRequest putRequest = mapper.toPutRowRequest(entity);
UpdateRowRequest updateRequest = mapper.toUpdateRowRequest(entity);
GetRowRequest getRequest = mapper.toGetRowRequest(OrderEntity.class, key);
DeleteRowRequest deleteRequest = mapper.toDeleteRowRequest(OrderEntity.class, key);
```

常用入口见 [TableStoreMapper.java](/Users/valurno/Temporary/tablix/tablix-core/src/main/java/io/vacivor/tablix/core/TableStoreMapper.java)。

你也可以直接使用 mapper 级别的批量和查询入口：

- `toBatchGetRowRequest`
- `toBatchPutRowRequest`
- `toBatchUpdateRowRequest`
- `toBatchDeleteRowRequest`
- `fromBatchGetRowResponse`
- `toRangeQueryResult`
- `fromSearchResponse`
- `fromSqlQueryResponse`

## Spring Boot 自动装配

已经提供 Spring Boot 自动配置：

- [TablixAutoConfiguration.java](/Users/valurno/Temporary/tablix/tablix-spring-boot-autoconfigure/src/main/java/io/vacivor/tablix/spring/TablixAutoConfiguration.java)
- [TablixProperties.java](/Users/valurno/Temporary/tablix/tablix-spring-boot-autoconfigure/src/main/java/io/vacivor/tablix/spring/TablixProperties.java)
- [EnableTablixRepositories.java](/Users/valurno/Temporary/tablix/tablix-spring-boot-autoconfigure/src/main/java/io/vacivor/tablix/spring/EnableTablixRepositories.java)
- [TablixRepository.java](/Users/valurno/Temporary/tablix/tablix-spring-boot-autoconfigure/src/main/java/io/vacivor/tablix/spring/TablixRepository.java)
- [TableStoreRepositoryFactory.java](/Users/valurno/Temporary/tablix/tablix-core/src/main/java/io/vacivor/tablix/core/TableStoreRepositoryFactory.java)

前提：

- Spring 容器里已经有一个 `SyncClientInterface` bean

自动配置会注册这些 bean：

- `TypeHandlerRegistry`
- `TableStoreMapper`
- `TableStoreRepositoryFactory`

如果你希望 repository 接口被自动扫描注册，可以启用：

```java
@Configuration
@EnableTablixRepositories(basePackageClasses = OrderRepository.class)
class TablixRepositoryConfiguration {
}
```

接口定义：

```java
public interface OrderRepository extends TablixRepository<OrderEntity, OrderKey> {
}
```

当前自动扫描注册支持 `TablixRepository<T, K>` 上这些方法：

- `save`
- `update`
- `find`
- `delete`
- `save(entity, condition)`
- `update(entity, condition)`
- `delete(key, condition)`
- `findAll`
- `findAllResult`
- `find(GetRowRequest request)`
- `findAll(BatchGetRowRequest request)`
- `findAllResult(BatchGetRowRequest request)`
- `findRange(GetRangeRequest request)`
- `search(SearchRequest)`
- `searchRows(SearchRequest)`
- `sqlQuery(SQLQueryRequest)`
- `sqlQuery(SQLQueryRequest, Function<SQLRow, R>)`
- `saveAll`
- `saveAllResult`
- `updateAll`
- `updateAllResult`
- `deleteAll`
- `deleteAllResult`

额外自定义抽象方法暂未实现，调用时会抛出 `UnsupportedOperationException`。

但 Java 接口 `default method` 是支持的，你可以在 repository 接口里写组合逻辑，例如：

```java
public interface OrderRepository extends TablixRepository<OrderEntity, OrderKey> {
    default OrderEntity findRequired(OrderKey key) {
        OrderEntity entity = find(key);
        if (entity == null) {
            throw new IllegalStateException("Order not found");
        }
        return entity;
    }
}
```

使用方式：

```java
@Service
public class OrderService {
    private final OrderRepository repository;

    public OrderService(OrderRepository repository) {
        this.repository = repository;
    }
}
```

如果你想尽量复用 SDK 原生查询对象，也可以直接把请求对象交给 repository：

```java
GetRowRequest getRowRequest = mapper.toGetRowRequest(OrderEntity.class, key);
OrderEntity entity = repository.find(getRowRequest);

BatchGetRowRequest batchGetRowRequest = mapper.toBatchGetRowRequest(OrderEntity.class, List.of(key1, key2));
BatchGetResult<OrderEntity> batchResult = repository.findAllResult(batchGetRowRequest);

RangeRowQueryCriteria criteria = new RangeRowQueryCriteria("orders");
criteria.setInclusiveStartPrimaryKey(startPrimaryKey);
criteria.setExclusiveEndPrimaryKey(endPrimaryKey);
criteria.setLimit(100);

RangeQueryResult<OrderEntity> rangeResult = repository.findRange(new GetRangeRequest(criteria));
List<OrderEntity> rows = rangeResult.getRows();
PrimaryKey nextStartPrimaryKey = rangeResult.getNextStartPrimaryKey();
byte[] nextToken = rangeResult.getNextToken();
```

Search 和 SQL 也尽量复用了 SDK 自己的请求对象：

```java
SearchResponse searchResponse = repository.search(searchRequest);
List<OrderEntity> searchRows = repository.searchRows(searchRequest);

SQLQueryResponse sqlResponse = repository.sqlQuery(new SQLQueryRequest("select * from orders"));
List<String> orderIds = repository.sqlQuery(
        new SQLQueryRequest("select order_id from orders"),
        row -> row.getString("order_id")
);
```

这里的边界是：

- `search(SearchRequest)` / `sqlQuery(SQLQueryRequest)` 返回 SDK 原生 response
- `searchRows(SearchRequest)` 只负责把 `SearchResponse#getRows()` 映射成实体
- `sqlQuery(SQLQueryRequest, Function<SQLRow, R>)` 只负责遍历 `SQLResultSet` 并交给你自己的 row mapper

### Spring Boot 配置项

```yaml
tablix:
  time:
    local-date-time-storage: EPOCH_MILLIS
    local-date-time-zone-id: Asia/Shanghai
```

配置说明：

- `tablix.time.local-date-time-storage`
  可选值：`ISO_STRING`、`EPOCH_MILLIS`
- `tablix.time.local-date-time-zone-id`
  仅在 `EPOCH_MILLIS` 下生效，用来定义 `LocalDateTime` 和 epoch 之间的转换时区

## Key 对象约定

`find` / `delete` / `toGetRowRequest` / `toPrimaryKey(Class<T>, Object keyObject)` 这些入口支持传一个单独的 key 对象。

例如：

```java
public class OrderKey {
    private String orderId;
    private Long partitionKey;

    public OrderKey() {
    }

    public OrderKey(String orderId, Long partitionKey) {
        this.orderId = orderId;
        this.partitionKey = partitionKey;
    }
}
```

注意当前约束：

- key 对象的字段名必须和实体里的主键字段名一致
- 这里匹配的是 Java 字段名，不是 `@PrimaryKey(value = "...")` 对应的 TableStore 列名
- key 对象字段值不能为 `null`

## 当前映射行为

### 写入 `put`

- 主键字段按 `order` 顺序组装 `PrimaryKey`
- 普通列默认跳过 `null`
- `@Column(includeNull = true)` 的 `null` 会写为 `ColumnValue.INTERNAL_NULL_VALUE`
- `@PrimaryKey(autoIncrement = true)` 的 `null` 会写为 `PrimaryKeyValue.AUTO_INCREMENT`

### 更新 `update`

- 使用 `RowUpdateChange`
- 非空列执行 `put`
- `includeNull = true` 且值为 `null` 的列执行 `deleteColumns`
- 其他 `null` 列忽略

### 读取 `get`

- 主键列按实体字段回填
- 普通列取 `latestColumn`
- 如果列值是 `ColumnValue.INTERNAL_NULL_VALUE`，则回填 `null`

## 主要类

- [TableStoreMapper.java](/Users/valurno/Temporary/tablix/tablix-core/src/main/java/io/vacivor/tablix/core/TableStoreMapper.java)
  负责实体与 SDK 请求/响应对象之间的转换
- [TableStoreEntityClient.java](/Users/valurno/Temporary/tablix/tablix-core/src/main/java/io/vacivor/tablix/core/TableStoreEntityClient.java)
  对 `SyncClientInterface` 的轻量封装
- [TableStoreRepository.java](/Users/valurno/Temporary/tablix/tablix-core/src/main/java/io/vacivor/tablix/core/TableStoreRepository.java)
  面向业务代码的简单 repository 风格 API
- [TablixRepositoryFactoryBean.java](/Users/valurno/Temporary/tablix/tablix-spring-boot-autoconfigure/src/main/java/io/vacivor/tablix/spring/TablixRepositoryFactoryBean.java)
  把 `TablixRepository` 接口代理成 Spring bean

## 限制与注意事项

当前实现是“简单对象映射”，不是完整 ORM。已知边界如下：

- 只支持字段反射，不支持 getter/setter 映射
- 实体必须有无参构造器
- 只扫描当前类声明的字段，不处理父类字段
- `find/delete` 的 key 对象按字段名反射，不支持独立 key 注解模型
- SQL 目前只提供 `Function<SQLRow, R>` 级别的结果映射，不做自动对象映射
- Search 目前只映射 `SearchResponse#getRows()`，不额外包装聚合、高亮、group by
- 还没有真实 TableStore 环境下的端到端集成测试
- 公开 API 的 Javadoc 还不完整

## 发布说明

当前构建已经具备基础发布结构：

- 每个模块都启用了 `maven-publish`
- 每个模块都会生成主 jar、sources jar、javadoc jar
- 公共 POM 元数据在根项目 [build.gradle.kts](/Users/valurno/Temporary/tablix/build.gradle.kts) 里统一配置

默认会写入：

- `name`
- `description`
- Apache 2.0 license

如果你要发布到私服或公共仓库，可以通过 Gradle properties 补充真实元数据：

- `pomUrl`
- `pomScmUrl`
- `pomScmConnection`
- `pomScmDeveloperConnection`
- `pomDeveloperId`
- `pomDeveloperName`
- `pomDeveloperEmail`

例如：

```bash
./gradlew publishToMavenLocal \
  -PpomUrl=https://your.repo/project \
  -PpomScmUrl=https://your.repo/project \
  -PpomScmConnection=scm:git:https://your.repo/project.git \
  -PpomScmDeveloperConnection=scm:git:ssh://git@your.repo/project.git \
  -PpomDeveloperId=your-id \
  -PpomDeveloperName="Your Name" \
  -PpomDeveloperEmail=you@example.com
```

## License

项目使用 Apache License 2.0，许可证文件见 [LICENSE](/Users/valurno/Temporary/tablix/LICENSE)。

## 测试

运行：

```bash
./gradlew test
```

当前回归测试见 [TableStoreMapperTest.java](/Users/valurno/Temporary/tablix/tablix-core/src/test/java/io/vacivor/tablix/TableStoreMapperTest.java) 和 [TablixAutoConfigurationTest.java](/Users/valurno/Temporary/tablix/tablix-spring-boot-autoconfigure/src/test/java/io/vacivor/tablix/TablixAutoConfigurationTest.java)。

package io.vacivor.tablix.example;

import com.alicloud.openservices.tablestore.SyncClientInterface;
import io.vacivor.tablix.annotation.Column;
import io.vacivor.tablix.annotation.PrimaryKey;
import io.vacivor.tablix.annotation.Table;
import io.vacivor.tablix.core.TableStoreRepository;
import io.vacivor.tablix.handler.AbstractTypeHandler;

import java.time.Instant;

public final class OrderExample {
    private OrderExample() {
    }

    public static TableStoreRepository<OrderEntity, OrderKey> newRepository(SyncClientInterface client) {
        return new TableStoreRepository<>(OrderEntity.class, client);
    }

    @Table("orders")
    public static class OrderEntity {
        @PrimaryKey(value = "order_id", order = 1)
        private String orderId;

        @PrimaryKey(order = 2)
        private Long partitionKey;

        @Column
        private Integer amount;

        @Column(typeHandler = OrderStatusTypeHandler.class)
        private OrderStatus status;

        @Column
        private Instant createdAt;

        @Column(includeNull = true)
        private String note;

        public String getOrderId() {
            return orderId;
        }

        public void setOrderId(String orderId) {
            this.orderId = orderId;
        }

        public Long getPartitionKey() {
            return partitionKey;
        }

        public void setPartitionKey(Long partitionKey) {
            this.partitionKey = partitionKey;
        }

        public Integer getAmount() {
            return amount;
        }

        public void setAmount(Integer amount) {
            this.amount = amount;
        }

        public OrderStatus getStatus() {
            return status;
        }

        public void setStatus(OrderStatus status) {
            this.status = status;
        }

        public Instant getCreatedAt() {
            return createdAt;
        }

        public void setCreatedAt(Instant createdAt) {
            this.createdAt = createdAt;
        }

        public String getNote() {
            return note;
        }

        public void setNote(String note) {
            this.note = note;
        }
    }

    public static class OrderKey {
        private String orderId;
        private Long partitionKey;

        public OrderKey() {
        }

        public OrderKey(String orderId, Long partitionKey) {
            this.orderId = orderId;
            this.partitionKey = partitionKey;
        }

        public String getOrderId() {
            return orderId;
        }

        public void setOrderId(String orderId) {
            this.orderId = orderId;
        }

        public Long getPartitionKey() {
            return partitionKey;
        }

        public void setPartitionKey(Long partitionKey) {
            this.partitionKey = partitionKey;
        }
    }

    public enum OrderStatus {
        CREATED,
        PAID,
        CLOSED
    }

    public static class OrderStatusTypeHandler extends AbstractTypeHandler<OrderStatus> {
        @Override
        public com.alicloud.openservices.tablestore.model.ColumnValue toColumnValue(OrderStatus value) {
            return com.alicloud.openservices.tablestore.model.ColumnValue.fromString(value.name().toLowerCase());
        }

        @Override
        public OrderStatus fromColumnValue(com.alicloud.openservices.tablestore.model.ColumnValue value) {
            return OrderStatus.valueOf(value.asString().toUpperCase());
        }
    }
}

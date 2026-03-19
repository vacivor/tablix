package io.vacivor.tablix.core;

import com.alicloud.openservices.tablestore.model.Error;
import com.alicloud.openservices.tablestore.model.Row;

import java.util.List;

public final class BatchWriteResult {
    private final List<Success> succeeded;
    private final List<Failure> failed;

    public BatchWriteResult(List<Success> succeeded, List<Failure> failed) {
        this.succeeded = List.copyOf(succeeded);
        this.failed = List.copyOf(failed);
    }

    public List<Success> getSucceeded() {
        return succeeded;
    }

    public List<Failure> getFailed() {
        return failed;
    }

    public boolean isAllSucceeded() {
        return failed.isEmpty();
    }

    public record Success(String tableName, int index, Row row) {
    }

    public record Failure(String tableName, int index, Error error, Row row) {
    }
}

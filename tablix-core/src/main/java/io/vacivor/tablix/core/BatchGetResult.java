package io.vacivor.tablix.core;

import com.alicloud.openservices.tablestore.model.Error;

import java.util.List;

public final class BatchGetResult<T> {
    private final List<T> succeeded;
    private final List<Failure> failed;

    public BatchGetResult(List<T> succeeded, List<Failure> failed) {
        this.succeeded = List.copyOf(succeeded);
        this.failed = List.copyOf(failed);
    }

    public List<T> getSucceeded() {
        return succeeded;
    }

    public List<Failure> getFailed() {
        return failed;
    }

    public boolean isAllSucceeded() {
        return failed.isEmpty();
    }

    public record Failure(String tableName, int index, Error error) {
    }
}

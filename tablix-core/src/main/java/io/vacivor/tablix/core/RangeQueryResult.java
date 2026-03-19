package io.vacivor.tablix.core;

import com.alicloud.openservices.tablestore.model.PrimaryKey;

import java.util.Arrays;
import java.util.List;

public final class RangeQueryResult<T> {
    private final List<T> rows;
    private final PrimaryKey nextStartPrimaryKey;
    private final byte[] nextToken;

    public RangeQueryResult(List<T> rows, PrimaryKey nextStartPrimaryKey, byte[] nextToken) {
        this.rows = List.copyOf(rows);
        this.nextStartPrimaryKey = nextStartPrimaryKey;
        this.nextToken = nextToken == null ? null : Arrays.copyOf(nextToken, nextToken.length);
    }

    public List<T> getRows() {
        return rows;
    }

    public PrimaryKey getNextStartPrimaryKey() {
        return nextStartPrimaryKey;
    }

    public byte[] getNextToken() {
        return nextToken == null ? null : Arrays.copyOf(nextToken, nextToken.length);
    }

    public boolean hasMore() {
        return nextStartPrimaryKey != null || (nextToken != null && nextToken.length > 0);
    }
}

package io.vacivor.tablix.exception;

public class TableStoreMappingException extends RuntimeException {
    public TableStoreMappingException(String message) {
        super(message);
    }

    public TableStoreMappingException(String message, Throwable cause) {
        super(message, cause);
    }
}

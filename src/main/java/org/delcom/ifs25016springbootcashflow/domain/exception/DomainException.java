package org.delcom.ifs25016springbootcashflow.domain.exception;

/** Exception checked dasar untuk semua kegagalan bisnis/domain. */
public class DomainException extends Exception {
    public DomainException(String message) {
        super(message);
    }

    public DomainException(String message, Throwable cause) {
        super(message, cause);
    }
}

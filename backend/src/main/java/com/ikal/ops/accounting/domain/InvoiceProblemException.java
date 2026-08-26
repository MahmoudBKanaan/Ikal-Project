package com.ikal.ops.accounting.domain;

import java.util.Objects;
import org.springframework.http.HttpStatus;

/** Domain failure with a stable invoice problem code. */
public class InvoiceProblemException extends RuntimeException {
    private final InvoiceProblemCode problem;

    public InvoiceProblemException(InvoiceProblemCode problem) {
        super(Objects.requireNonNull(problem, "problem is required").messageEn());
        this.problem = problem;
    }

    public InvoiceProblemCode problem() {
        return problem;
    }

    public String code() {
        return problem.code();
    }

    public HttpStatus status() {
        return problem.status();
    }

    public String messageEn() {
        return problem.messageEn();
    }

    public String messageAr() {
        return problem.messageAr();
    }
}

package com.fleet.platform.service;

public class BackpressureException extends RuntimeException {

    private final int retryAfterSeconds;

    public BackpressureException(long pending, int retryAfterSeconds) {
        super("Ingestion backlog too high (" + pending + " pending). Retry later.");
        this.retryAfterSeconds = retryAfterSeconds;
    }

    public int getRetryAfterSeconds() {
        return retryAfterSeconds;
    }
}
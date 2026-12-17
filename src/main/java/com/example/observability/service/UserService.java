package com.example.observability.service;

import com.example.observability.dto.UserRequest;
import com.example.observability.dto.UserResponse;
import com.example.observability.entity.User;
import com.example.observability.exception.DuplicateEmailException;
import com.example.observability.exception.UserNotFoundException;
import com.example.observability.repository.UserRepository;

import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.api.common.Attributes;
import io.opentelemetry.api.logs.Logger;
import io.opentelemetry.api.logs.Severity;
import io.opentelemetry.api.metrics.DoubleHistogram;
import io.opentelemetry.api.metrics.LongCounter;
import io.opentelemetry.api.metrics.Meter;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.StatusCode;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Context;
import io.opentelemetry.context.Scope;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service layer that contains business logic for User operations.
 */
@Service
public class UserService {

    private static final AttributeKey<String> OPERATION_KEY = AttributeKey.stringKey("operation");
    private static final AttributeKey<String> STATUS_KEY = AttributeKey.stringKey("status");
    private static final AttributeKey<Long> USER_ID_KEY = AttributeKey.longKey("user.id");

    private final UserRepository userRepository;
    private final Logger otelLogger;
    private final Tracer tracer;
    private final LongCounter operationCounter;
    private final DoubleHistogram operationDuration;

    public UserService(UserRepository userRepository, OpenTelemetry openTelemetry) {
        this.userRepository = userRepository;
        this.tracer = openTelemetry.getTracer("otel-demo");
        Meter meter = openTelemetry.getMeter("otel-demo");

        this.operationCounter = meter.counterBuilder("users.operation.count")
                .setDescription("Total number of user service operations")
                .setUnit("1")
                .build();

        this.operationDuration = meter.histogramBuilder("users.operation.duration")
                .setDescription("Duration of user service operations")
                .setUnit("ms")
                .build();

        this.otelLogger = openTelemetry.getLogsBridge()
                .loggerBuilder("otel-demo")
                .build();
    }

    /**
     * Create a new user.
     * 
     * @param request request containing name and email
     * @return created user response
     */
    @Transactional
    public UserResponse createUser(UserRequest request) {
        long startTime = System.nanoTime();
        Span span = tracer.spanBuilder("create-user").startSpan();

        try (Scope scope = span.makeCurrent()) {
            span.setAttribute("operation.name", "create-user");
            emitLog(Severity.INFO, "Operation started: operation=create", "create", null);

            if (userRepository.existsByEmail(request.getEmail())) {
                throw new DuplicateEmailException("Email already exists");
            }

            User user = new User();
            user.setName(request.getName());
            user.setEmail(request.getEmail());

            User saved = userRepository.save(user);

            span.setAttribute("user.id", saved.getId());
            span.setStatus(StatusCode.OK);

            recordMetrics("create", "success", startTime);
            emitLog(Severity.INFO, "Operation succeeded: operation=create user.id=" + saved.getId(), "create",
                    saved.getId());

            return toResponse(saved);
        } catch (Exception ex) {
            span.recordException(ex);
            span.setStatus(StatusCode.ERROR, ex.getMessage());

            recordMetrics("create", "error", startTime);
            emitLog(Severity.ERROR, "Operation failed: operation=create reason=" + ex.getMessage(), "create", null);
            throw ex;
        } finally {
            span.end();
        }
    }

    /**
     * Retrieve a user by id.
     * 
     * @param id user id
     * @return user response
     */
    @Transactional(readOnly = true)
    public UserResponse getUser(Long id) {
        long startTime = System.nanoTime();
        emitLog(Severity.INFO, "Operation started: operation=get user.id=" + id, "get", id);

        try {
            User user = userRepository.findById(id)
                    .orElseThrow(() -> new UserNotFoundException("User not found with id: " + id));

            recordMetrics("get", "success", startTime);
            emitLog(Severity.INFO, "Operation succeeded: operation=get user.id=" + user.getId(), "get", user.getId());

            return toResponse(user);
        } catch (Exception ex) {
            recordMetrics("get", "error", startTime);
            emitLog(Severity.ERROR, "Operation failed: operation=get user.id=" + id + " reason=" + ex.getMessage(),
                    "get", id);
            throw ex;
        }
    }

    /**
     * Delete a user by id.
     * 
     * @param id user id
     */
    @Transactional
    public void deleteUser(Long id) {
        long startTime = System.nanoTime();
        Span span = tracer.spanBuilder("delete-user").startSpan();

        try (Scope scope = span.makeCurrent()) {
            span.setAttribute("operation.name", "delete-user");
            span.setAttribute("user.id", id);
            emitLog(Severity.INFO, "Operation started: operation=delete user.id=" + id, "delete", id);

            User user = userRepository.findById(id)
                    .orElseThrow(() -> new UserNotFoundException("User not found with id: " + id));
            userRepository.delete(user);

            span.setStatus(StatusCode.OK);

            recordMetrics("delete", "success", startTime);
            emitLog(Severity.INFO, "Operation succeeded: operation=delete user.id=" + id, "delete", id);
        } catch (Exception ex) {
            span.recordException(ex);
            span.setStatus(StatusCode.ERROR, ex.getMessage());

            recordMetrics("delete", "error", startTime);
            emitLog(Severity.ERROR, "Operation failed: operation=delete user.id=" + id + " reason=" + ex.getMessage(),
                    "delete", id);
            throw ex;
        } finally {
            span.end();
        }
    }

    private void recordMetrics(String operation, String status, long startTimeNanos) {
        double durationMs = (System.nanoTime() - startTimeNanos) / 1_000_000.0;
        Attributes attributes = Attributes.of(
                OPERATION_KEY, operation,
                STATUS_KEY, status);
        operationCounter.add(1, attributes);
        operationDuration.record(durationMs, attributes);
    }

    private void emitLog(Severity severity, String message, String operation, Long userId) {
        var builder = otelLogger.logRecordBuilder()
                .setSeverity(severity)
                .setSeverityText(severity.name())
                .setBody(message)
                .setAttribute(OPERATION_KEY, operation)
                .setContext(Context.current());

        if (userId != null) {
            builder.setAttribute(USER_ID_KEY, userId);
        }

        builder.emit();
    }

    private UserResponse toResponse(User user) {
        return new UserResponse(user.getId(), user.getName(), user.getEmail());
    }
}
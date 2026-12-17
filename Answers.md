### Best Practices Review
Question: Review the following code snippet and identify at least three best practice violations based on the document.
Snippet:
// Inside a Spring Boot service
public void updateProfile(User user) {
Span span = tracer.spanBuilder("update-profile").startSpan();
span.setAttribute("user.password", user.getPassword());
database.save(user);
}

Violation 1: The SpanBuilder is built without following Semantic Conventions i.e (i.e "update-profile" should be "update.profile")
Violation 2: Missing to end the span, span.end is not called.
Violation 3: Capturing sensitive information like password inside Span should be avoided.
Violation 4: Missing to add try catch, it will fail to record the exceptions
Viloation 5: Failing to set span status.

### Knowledge Check (MCQs)
1. What are the three primary sources of telemetry data in OpenTelemetry?
A) Logs, Metrics, Traces
B) Files, Databases, APIs
C) CPU, Memory, Disk
D) Frontend, Backend, Database
Answer: A) Logs, Metrics, Traces

2. Which CNCF projects were merged to create OpenTelemetry?
A) Prometheus and Jaeger
B) OpenTracing and OpenCensus
C) Fluentd and Logstash
D) Zipkin and Grafana
Answers: B) OpenTracing and OpenCensus

3. What is the primary difference between the OpenTelemetry API and the SDK?
A) The API handles data export, while the SDK defines interfaces.
B) The API is for metrics, and the SDK is for logs.
C) The API defines interfaces for telemetry generation, while the SDK implements them and handles lifecycle.
D) There is no difference; they are the same thing.
Answer: C) The API defines interfaces for telemetry generation, while the SDK implements them and handles lifecycle.

4. What is the main benefit of Zero-Code (Auto) Instrumentation?
A) It allows for full control over custom business attributes.
B) It requires extensive manual code changes.
C) It allows telemetry collection without modifying application source code.
D) It only works on custom business logic.
Answer: C) It allows telemetry collection without modifying application source code.

5. What is the purpose of Semantic Conventions in OpenTelemetry?
A) To make sure code runs faster.
B) To standardize naming rules for attributes, span names, and metrics.
C) To encrypt telemetry data during transmission.
D) To replace the need for an OpenTelemetry Collector.
Answer: B) To standardize naming rules for attributes, span names, and metrics.

6. Which header is used by OpenTelemetry for distributed trace propagation following W3C standards?
A) x-request-id
B) traceparent
C) authorization
D) content-type
Answer: B) traceparent

7. Why is the OpenTelemetry Collector recommended in production?
A) It replaces the need for any observability backend.
B) It provides a vendor-neutral centralized pipeline for processing and exporting telemetry.
C) It automatically fixes code errors in the application.
D) It is mandatory for running a Java application.
Answer: B) It provides a vendor-neutral centralized pipeline for processing and exporting telemetry.

8. What is the primary difference between Head Sampling and Tail Sampling?
A) Head Sampling happens at the start of a trace, Tail Sampling happens after the trace completes.
B) Head Sampling is for metrics, Tail Sampling is for logs.
C) Tail Sampling is always more performant than Head Sampling.
D) Head Sampling requires more memory than Tail Sampling.
Answer: A) Head Sampling happens at the start of a trace, Tail Sampling happens after the trace completes.

9. What is 'Baggage' in OpenTelemetry?
A) A storage mechanism for trace logs.
B) A set of user-defined key-value pairs that propagate across services.
C) A tool for managing Kubernetes clusters.
D) An error handling library.
Answer: B) A set of user-defined key-value pairs that propagate across services.

10. Which protocol is native to OpenTelemetry and recommended for exporting data?
A) REST
B) FTP
C) OTLP
D) SNMP
Answer: C) OTLP

### Troubleshooting Exercise
Use one failed request and explain what happened.
Answer these five questions:
I amm chooseing scenario where delete operation for already deleted user fails
- Which operation failed?
Answer: Delete

- Where did it fail?
Answer: Failed at repository end as it is unable to find user with given user id.

- How is the error represented in the trace? ->
Answer: "otel-demo -> DELETE /users/{id} -> DELETE -> 404
Error-> otel-demo -> delete-user -> 12.01 ms · 24.7% of trace
exception.type -> com.example.observability.exception.UserNotFoundException
exception.message -> User not found with id: 3"
The error is represented with above information showing exception named `UserNotFoundException` with message `User not found with id: 3`

- Which log belongs to the trace?
Answer: Below log is attached to respective trace
`Operation failed: operation=delete user.id=3 reason=User not found with id: 3`

- How is the failure reflected in the metrics?
Answer: It shows error in status matrics
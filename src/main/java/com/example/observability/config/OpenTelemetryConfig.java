package com.example.observability.config;

import io.opentelemetry.api.GlobalOpenTelemetry;
import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.api.common.Attributes;
import io.opentelemetry.exporter.otlp.http.logs.OtlpHttpLogRecordExporter;
import io.opentelemetry.exporter.otlp.http.metrics.OtlpHttpMetricExporter;
import io.opentelemetry.exporter.otlp.http.trace.OtlpHttpSpanExporter;
import io.opentelemetry.sdk.OpenTelemetrySdk;
import io.opentelemetry.sdk.logs.SdkLoggerProvider;
import io.opentelemetry.sdk.logs.export.BatchLogRecordProcessor;
import io.opentelemetry.sdk.metrics.SdkMeterProvider;
import io.opentelemetry.sdk.metrics.export.PeriodicMetricReader;
import io.opentelemetry.sdk.resources.Resource;
import io.opentelemetry.sdk.trace.SdkTracerProvider;
import io.opentelemetry.sdk.trace.export.BatchSpanProcessor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
public class OpenTelemetryConfig {

    @Value("${otel.exporter.otlp.endpoint}")
    private String endpoint;

    @Value("${otel.exporter.otlp.auth:${otel.exporter.otlp.headers:}}")
    private String auth;

    @Value("${spring.application.name:otel-demo}")
    private String serviceName;

    @Bean
    public OpenTelemetry initialize() {
        String baseEndpoint = endpoint.trim().replaceAll("/+$", "");

        var spanExporterBuilder = OtlpHttpSpanExporter.builder()
                .setEndpoint(baseEndpoint + "/v1/traces");
        var metricExporterBuilder = OtlpHttpMetricExporter.builder()
                .setEndpoint(baseEndpoint + "/v1/metrics");
        var logExporterBuilder = OtlpHttpLogRecordExporter.builder()
                .setEndpoint(baseEndpoint + "/v1/logs");

        if (auth != null && !auth.isBlank()) {
            String headerName = "Authorization";
            String headerValue = auth.trim();
            if (auth.contains("=")) {
                String[] parts = auth.split("=", 2);
                headerName = parts[0].trim();
                headerValue = parts[1].trim();
            }
            spanExporterBuilder.addHeader(headerName, headerValue);
            metricExporterBuilder.addHeader(headerName, headerValue);
            logExporterBuilder.addHeader(headerName, headerValue);
        }

        Resource resource = Resource.getDefault().merge(
                Resource.create(Attributes.of(AttributeKey.stringKey("service.name"), serviceName)));

        SdkTracerProvider tracerProvider = SdkTracerProvider.builder()
                .setResource(resource)
                .addSpanProcessor(BatchSpanProcessor.builder(spanExporterBuilder.build()).build())
                .build();

        SdkMeterProvider meterProvider = SdkMeterProvider.builder()
                .setResource(resource)
                .registerMetricReader(PeriodicMetricReader.builder(metricExporterBuilder.build())
                        .setInterval(Duration.ofSeconds(10))
                        .build())
                .build();

        SdkLoggerProvider loggerProvider = SdkLoggerProvider.builder()
                .setResource(resource)
                .addLogRecordProcessor(BatchLogRecordProcessor.builder(logExporterBuilder.build()).build())
                .build();

        OpenTelemetrySdk sdk = OpenTelemetrySdk.builder()
                .setTracerProvider(tracerProvider)
                .setMeterProvider(meterProvider)
                .setLoggerProvider(loggerProvider)
                .build();

        try {
            GlobalOpenTelemetry.set(sdk);
            System.out.println("[OpenTelemetryConfig] Initialized manual SDK -> " + baseEndpoint);
            return sdk;
        } catch (IllegalStateException e) {
            System.out.println("[OpenTelemetryConfig] Java Agent active — using GlobalOpenTelemetry");
            return GlobalOpenTelemetry.get();
        }
    }
}
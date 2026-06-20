package com.logpipeline.api.controller;

import com.logpipeline.api.model.ErrorMetricPoint;
import com.logpipeline.api.model.LatencyMetricPoint;
import com.logpipeline.api.model.ServiceActivity;
import com.logpipeline.api.service.ClickHouseService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/metrics")
public class MetricsController {

    private final ClickHouseService clickHouseService;

    public MetricsController(ClickHouseService clickHouseService) {
        this.clickHouseService = clickHouseService;
    }

    @GetMapping("/services")
    public List<ServiceActivity> services() {
        return clickHouseService.listServices();
    }

    @GetMapping("/errors")
    public List<ErrorMetricPoint> errors(
            @RequestParam String service,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to
    ) {
        Instant start = from != null ? from : clickHouseService.defaultFrom();
        Instant end = to != null ? to : clickHouseService.defaultTo();
        return clickHouseService.errorMetrics(service, start, end);
    }

    @GetMapping("/latency")
    public List<LatencyMetricPoint> latency(
            @RequestParam String service,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to
    ) {
        Instant start = from != null ? from : clickHouseService.defaultFrom();
        Instant end = to != null ? to : clickHouseService.defaultTo();
        return clickHouseService.latencyMetrics(service, start, end);
    }

}

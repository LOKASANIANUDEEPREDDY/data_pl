package com.logpipeline.api.controller;

import com.logpipeline.api.model.LogRecord;
import com.logpipeline.api.service.ClickHouseService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class LogsController {

    private final ClickHouseService clickHouseService;

    public LogsController(ClickHouseService clickHouseService) {
        this.clickHouseService = clickHouseService;
    }

    @GetMapping("/logs")
    public List<LogRecord> logs(
            @RequestParam(required = false) String service,
            @RequestParam(required = false) String level,
            @RequestParam(defaultValue = "50") int limit
    ) {
        return clickHouseService.recentLogs(service, level, limit);
    }
}

package com.wyntrix.library.web;

import com.wyntrix.library.dto.StatsResponse;
import com.wyntrix.library.service.StatsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Counters for the dashboard cards. */
@RestController
@RequestMapping("/api/stats")
public class StatsController {

    private final StatsService stats;

    public StatsController(StatsService stats) {
        this.stats = stats;
    }

    @GetMapping
    public StatsResponse current() {
        return stats.current();
    }
}

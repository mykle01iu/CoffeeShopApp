package com.coffeeshop.backend.controller;

import com.coffeeshop.backend.dto.AdminStatisticsResponse;
import com.coffeeshop.backend.service.StatisticsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/statistics")
public class StatisticsController {

    private final StatisticsService statisticsService;

    public StatisticsController(StatisticsService statisticsService) {
        this.statisticsService = statisticsService;
    }

    @GetMapping
    public AdminStatisticsResponse getStatistics() {
        return statisticsService.getStatistics();
    }
}

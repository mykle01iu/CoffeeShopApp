package com.coffeeshop.backend.controller;

import com.coffeeshop.backend.dto.AdminStatisticsResponse;
import com.coffeeshop.backend.service.StatisticsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;
import java.time.LocalDate;
import java.util.Map;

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

    @GetMapping("/revenue")
    public Map<String,Object> revenue(@RequestParam(required=false) LocalDate fromDate,
                                      @RequestParam(required=false) LocalDate toDate,
                                      @RequestParam(required=false) Long storeId){return statisticsService.revenue(fromDate,toDate,storeId);}
    @GetMapping("/orders")
    public Map<String,Object> orders(@RequestParam(required=false) LocalDate fromDate,@RequestParam(required=false) LocalDate toDate){return statisticsService.orders(fromDate,toDate);}
    @GetMapping("/products")
    public Map<String,Object> products(){return statisticsService.products();}
    @GetMapping("/customers")
    public Map<String,Object> customers(){return statisticsService.customers();}
    @GetMapping("/membership")
    public Map<String,Object> membership(){return statisticsService.membership();}
    @GetMapping("/vouchers")
    public Map<String,Object> vouchers(){return statisticsService.vouchers();}
    @GetMapping("/tables")
    public Map<String,Object> tables(){return statisticsService.tables();}
}

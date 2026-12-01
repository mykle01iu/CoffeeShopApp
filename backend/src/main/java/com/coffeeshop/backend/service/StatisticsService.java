package com.coffeeshop.backend.service;

import com.coffeeshop.backend.dto.AdminStatisticsResponse;
import com.coffeeshop.backend.dto.DailyOrderStatistics;
import com.coffeeshop.backend.repository.OrderRepository;
import com.coffeeshop.backend.repository.ProductRepository;
import com.coffeeshop.backend.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class StatisticsService {

    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;

    public StatisticsService(OrderRepository orderRepository,
                             UserRepository userRepository,
                             ProductRepository productRepository) {
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.productRepository = productRepository;
    }

    @Transactional(readOnly = true)
    public AdminStatisticsResponse getStatistics() {
        List<DailyOrderStatistics> dailyStatistics = orderRepository
                .findDailyStatistics()
                .stream()
                .map(row -> new DailyOrderStatistics(
                        row.getDate(),
                        row.getOrderCount(),
                        row.getRevenue()))
                .toList();

        return new AdminStatisticsResponse(
                orderRepository.count(),
                orderRepository.sumRevenueExcludingCancelled(),
                userRepository.count(),
                productRepository.count(),
                dailyStatistics);
    }
}

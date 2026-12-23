package com.coffeeshop.backend.service;

import com.coffeeshop.backend.util.VietnamTime;

import com.coffeeshop.backend.dto.AdminStatisticsResponse;
import com.coffeeshop.backend.dto.DailyOrderStatistics;
import com.coffeeshop.backend.repository.OrderRepository;
import com.coffeeshop.backend.repository.ProductRepository;
import com.coffeeshop.backend.repository.UserRepository;
import com.coffeeshop.backend.repository.CafeTableRepository;
import com.coffeeshop.backend.repository.BeanTransactionRepository;
import com.coffeeshop.backend.repository.VoucherRepository;
import com.coffeeshop.backend.repository.VoucherUsageRepository;
import com.coffeeshop.backend.entity.BeanTransactionType;
import com.coffeeshop.backend.entity.VoucherUsageStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.Map;
import java.math.BigDecimal;

@Service
public class StatisticsService {

    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final CafeTableRepository cafeTableRepository;
    private final BeanTransactionRepository beanTransactions;
    private final VoucherRepository vouchers;
    private final VoucherUsageRepository voucherUsages;

    public StatisticsService(OrderRepository orderRepository,
                             UserRepository userRepository,
                             ProductRepository productRepository) {
        this(orderRepository,userRepository,productRepository,null,null,null,null);
    }
    @org.springframework.beans.factory.annotation.Autowired
    public StatisticsService(OrderRepository orderRepository,UserRepository userRepository,ProductRepository productRepository,
                             CafeTableRepository cafeTableRepository,BeanTransactionRepository beanTransactions,
                             VoucherRepository vouchers,VoucherUsageRepository voucherUsages){
        this.orderRepository=orderRepository;this.userRepository=userRepository;this.productRepository=productRepository;
        this.cafeTableRepository=cafeTableRepository;this.beanTransactions=beanTransactions;this.vouchers=vouchers;this.voucherUsages=voucherUsages;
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

        ZoneId zone=ZoneId.of("Asia/Ho_Chi_Minh");
        LocalDate today=LocalDate.now(zone);
        LocalDateTime startToday=today.atStartOfDay();
        LocalDateTime startTomorrow=today.plusDays(1).atStartOfDay();
        LocalDateTime startYesterday=today.minusDays(1).atStartOfDay();
        LocalDateTime startWeek=today.minusDays(6).atStartOfDay();
        LocalDateTime startMonth=today.withDayOfMonth(1).atStartOfDay();
        Map<String,Long> tiers=new LinkedHashMap<>();
        for(String tier:List.of("SEED","SPROUT","GREEN_LEAF","FLOWER"))tiers.put(tier,userRepository.countByTierIgnoreCase(tier));
        long beansEarned=beanTransactions==null?0:Math.max(0,beanTransactions.sumByType(BeanTransactionType.EARN));
        long beansSpent=beanTransactions==null?0:Math.abs(beanTransactions.sumByType(BeanTransactionType.REDEEM));
        return new AdminStatisticsResponse(
                orderRepository.count(),
                orderRepository.sumRevenueExcludingCancelled(),
                userRepository.count(),
                productRepository.count(),
                dailyStatistics,
                orderRepository.sumCompletedPaidBetween(startToday,startTomorrow),
                orderRepository.sumCompletedPaidBetween(startYesterday,startToday),
                orderRepository.sumCompletedPaidBetween(startWeek,startTomorrow),
                orderRepository.sumCompletedPaidBetween(startMonth,startTomorrow),
                orderRepository.countByStatus("PENDING"),
                orderRepository.countByStatus("PREPARING"),
                orderRepository.countByStatus("DELIVERING"),
                orderRepository.countByStatus("COMPLETED"),
                orderRepository.countByStatus("CANCELLED"),
                userRepository.countByCreatedAtAfter(startToday),
                productRepository.countByAvailableTrue(),
                productRepository.countByAvailableFalse(),
                cafeTableRepository==null?0:cafeTableRepository.countByServiceStatus("OCCUPIED"),
                cafeTableRepository==null?0:cafeTableRepository.countByServiceStatus("AVAILABLE"),
                tiers,beansEarned,beansSpent,vouchers==null?0:vouchers.count(),
                voucherUsages==null?0:voucherUsages.countByStatus(VoucherUsageStatus.USED));
    }

    public Map<String,Object> revenue(java.time.LocalDate from,java.time.LocalDate to,Long storeId){
        LocalDate start=from==null?LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")):from;
        LocalDate end=to==null?start.plusDays(1):to.plusDays(1);
        LocalDateTime s=start.atStartOfDay(), e=end.atStartOfDay();
        BigDecimal paid=orderRepository.sumCompletedPaidBetween(s,e);
        BigDecimal refunded=orderRepository.sumRefundedBetween(s,e);
        Map<String,Object> r=new LinkedHashMap<>();
        r.put("fromDate",start);r.put("toDate",to==null?start:to);r.put("storeId",storeId);
        r.put("completedPaidRevenue",paid);r.put("refundedAmount",refunded);r.put("netRevenue",paid.subtract(refunded));
        r.put("timezone","Asia/Ho_Chi_Minh");r.put("note","Store filter is not applied because order store/time aggregate does not expose the requested scoped projection.");
        return r;
    }
    public Map<String,Object> orders(java.time.LocalDate from,java.time.LocalDate to){
        Map<String,Object> r=new LinkedHashMap<>();
        r.put("total",orderRepository.count());r.put("pending",orderRepository.countByStatus("PENDING"));
        r.put("preparing",orderRepository.countByStatus("PREPARING"));r.put("delivering",orderRepository.countByStatus("DELIVERING"));
        r.put("completed",orderRepository.countByStatus("COMPLETED"));r.put("cancelled",orderRepository.countByStatus("CANCELLED"));
        r.put("fromDate",from);r.put("toDate",to);
        return r;
    }
    public Map<String,Object> products(){
        Map<String,Object> r=new LinkedHashMap<>();r.put("active",productRepository.countByAvailableTrue());r.put("inactive",productRepository.countByAvailableFalse());
        r.put("topSelling",orderRepository.findTopSellingSince(VietnamTime.now().minusDays(30)));return r;
    }
    public Map<String,Object> customers(){return Map.of("total",userRepository.count(),"newToday",userRepository.countByCreatedAtAfter(LocalDate.now().atStartOfDay()));}
    public Map<String,Object> membership(){Map<String,Object> r=new LinkedHashMap<>();for(String t:List.of("SEED","SPROUT","GREEN_LEAF","FLOWER"))r.put(t,userRepository.countByTierIgnoreCase(t));return r;}
    public Map<String,Object> vouchers(){Map<String,Object> r=new LinkedHashMap<>();r.put("issued",vouchers==null?0:vouchers.count());r.put("used",voucherUsages==null?0:voucherUsages.countByStatus(VoucherUsageStatus.USED));return r;}
    public Map<String,Object> tables(){Map<String,Object> r=new LinkedHashMap<>();r.put("inService",cafeTableRepository==null?0:cafeTableRepository.countByServiceStatus("OCCUPIED"));r.put("available",cafeTableRepository==null?0:cafeTableRepository.countByServiceStatus("AVAILABLE"));return r;}
}

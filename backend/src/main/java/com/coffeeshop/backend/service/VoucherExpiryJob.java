package com.coffeeshop.backend.service;

import com.coffeeshop.backend.util.VietnamTime;

import com.coffeeshop.backend.entity.UserVoucherStatus;
import com.coffeeshop.backend.repository.UserVoucherRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;

@Component
public class VoucherExpiryJob {
    private final UserVoucherRepository vouchers;
    public VoucherExpiryJob(UserVoucherRepository vouchers){this.vouchers=vouchers;}
    @Scheduled(cron="0 15 0 * * *",zone="Asia/Ho_Chi_Minh")
    @Transactional
    public void expireAvailable(){vouchers.expireAvailable(UserVoucherStatus.AVAILABLE,UserVoucherStatus.EXPIRED,VietnamTime.now());}
}

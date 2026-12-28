package com.coffeeshop.backend;

import com.coffeeshop.backend.entity.*;
import com.coffeeshop.backend.repository.*;
import com.coffeeshop.backend.util.VietnamTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.MediaType;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

@SpringBootTest(properties = {"jwt.secret=0123456789012345678901234567890123456789012345678901234567890123",
        "mocmien.payment.sepay.webhook-secret=test-sepay-secret", "mocmien.payment.vietqr.account-no=123456789",
        "mocmien.payment.vietqr.bank-id=MB"})
@AutoConfigureMockMvc
class SePayIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired OrderRepository orders;
    @Autowired UserRepository users;
    @Autowired SePayTransactionRepository receipts;
    @Autowired TierRepository tiers;
    @Autowired BeanTransactionRepository ledger;
    private static final AtomicLong IDS = new AtomicLong(System.currentTimeMillis() * 1000);

    Order order() {
        User u = users.saveAndFlush(User.builder().name("Payment test").email(UUID.randomUUID()+"@example.test")
                .password("unused").role(Role.USER).build());
        Order o = new Order(u); o.setSubtotal(new BigDecimal("50000")); o.setTotalAmount(new BigDecimal("50000"));
        o.setPaymentMethod("VIETQR"); o.setPaymentStatus("PENDING");
        o.setPaymentCode("MM"+UUID.randomUUID().toString().replace("-", "").substring(0,30).toUpperCase(Locale.ROOT));
        o.setPaymentExpiresAt(VietnamTime.now().plusMinutes(15));
        return orders.saveAndFlush(o);
    }

    String body(Order o, long id, int amount, String code) {
        return "{\"id\":"+id+",\"gateway\":\"MBBank\",\"accountNumber\":\"123456789\",\"transferType\":\"in\","
                +"\"transactionDate\":\""+VietnamTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))+"\","
                +"\"transferAmount\":"+amount+",\"code\":\""+code+"\",\"content\":\""+code+"\"}";
    }

    int send(String body, boolean valid) throws Exception {
        String timestamp = Long.toString(Instant.now().getEpochSecond());
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec("test-sepay-secret".getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        String signature = "sha256="+HexFormat.of().formatHex(mac.doFinal((timestamp+"."+body).getBytes(StandardCharsets.UTF_8)));
        var response = mvc.perform(post("/api/payments/webhook/sepay").contentType(MediaType.APPLICATION_JSON).content(body)
                .header("X-SePay-Timestamp", timestamp).header("X-SePay-Signature",valid ? signature : "invalid"))
                .andReturn().getResponse();
        if (response.getStatus() == 200) assertEquals("{\"success\":true}", response.getContentAsString());
        return response.getStatus();
    }

    @Test void validPaymentAndDuplicateKeepOrderPending() throws Exception {
        Order o=order(); long id=IDS.incrementAndGet(); String body=body(o,id,50000,o.getPaymentCode());
        assertEquals(200,send(body,true)); assertEquals(200,send(body,true));
        Order saved=orders.findById(o.getId()).orElseThrow();
        assertEquals("PAID",saved.getPaymentStatus()); assertEquals("PENDING",saved.getStatus());
        assertEquals(0L,saved.getBeansEarned()); assertEquals("PAID",receipts.findById(id).orElseThrow().getOutcome());
    }

    @Test void incorrectAmountsAndCodeAreRetained() throws Exception {
        for(int amount: new int[]{49999,50001}) {
            Order o=order(); long id=IDS.incrementAndGet();
            assertEquals(200,send(body(o,id,amount,o.getPaymentCode()),true));
            assertEquals(amount<50000?"UNDERPAID":"OVERPAID",receipts.findById(id).orElseThrow().getOutcome());
            assertEquals("PENDING",orders.findById(o.getId()).orElseThrow().getPaymentStatus());
        }
        Order o=order(); long id=IDS.incrementAndGet();
        assertEquals(200,send(body(o,id,50000,"INVALID"),true));
        assertEquals("UNKNOWN_CODE",receipts.findById(id).orElseThrow().getOutcome());
    }

    @Test void forgedWebhookDoesNotCreateReceipt() throws Exception {
        Order o=order(); long id=IDS.incrementAndGet();
        assertEquals(401,send(body(o,id,50000,o.getPaymentCode()),false)); assertFalse(receipts.existsById(id));
    }

    @Test void expiredAndCancelledOrdersRequireReconciliation() throws Exception {
        for(boolean expired: new boolean[]{true,false}) {
            Order o=order();
            if(expired) o.setPaymentExpiresAt(VietnamTime.now().minusMinutes(1)); else o.setStatus("CANCELLED");
            orders.saveAndFlush(o); long id=IDS.incrementAndGet();
            assertEquals(200,send(body(o,id,50000,o.getPaymentCode()),true));
            assertEquals(expired?"EXPIRED_ORDER":"CANCELLED_ORDER",receipts.findById(id).orElseThrow().getOutcome());
            assertEquals("PENDING",orders.findById(o.getId()).orElseThrow().getPaymentStatus());
        }
    }

    @Test void simultaneousDuplicateDeliveryCommitsOnce() throws Exception {
        Order o=order(); long id=IDS.incrementAndGet(); String body=body(o,id,50000,o.getPaymentCode());
        ExecutorService executor=Executors.newFixedThreadPool(2); CountDownLatch start=new CountDownLatch(1);
        try {
            Callable<Integer> request=()-> {start.await(); return send(body,true);};
            Future<Integer> a=executor.submit(request), b=executor.submit(request); start.countDown();
            assertEquals(200,a.get(20,TimeUnit.SECONDS)); assertEquals(200,b.get(20,TimeUnit.SECONDS));
            assertEquals("PAID",orders.findById(o.getId()).orElseThrow().getPaymentStatus());
        } finally {executor.shutdownNow();}
    }

    @Test void paymentInformationRequiresOwnershipAndAdminReconciliationRequiresRole() throws Exception {
        Order o=order();
        assertEquals(401,mvc.perform(get("/api/orders/"+o.getId()+"/payment")).andReturn().getResponse().getStatus());
        assertEquals(404,mvc.perform(get("/api/orders/"+o.getId()+"/payment").with(user("other@example.test")))
                .andReturn().getResponse().getStatus());
        assertEquals(200,mvc.perform(get("/api/orders/"+o.getId()+"/payment").with(user(o.getUser().getEmail())))
                .andReturn().getResponse().getStatus());
        assertEquals(403,mvc.perform(get("/api/admin/payments/sepay/transactions").with(user("other@example.test")))
                .andReturn().getResponse().getStatus());
        assertEquals(200,mvc.perform(get("/api/orders/"+o.getId()+"/payment").with(user("admin").roles("ADMIN")))
                .andReturn().getResponse().getStatus());
    }

    @Test void differentTransactionsForOneOrderSettleOnlyOnce() throws Exception {
        Order o=order(); long aId=IDS.incrementAndGet(), bId=IDS.incrementAndGet();
        String aBody=body(o,aId,50000,o.getPaymentCode()), bBody=body(o,bId,50000,o.getPaymentCode());
        ExecutorService executor=Executors.newFixedThreadPool(2); CountDownLatch start=new CountDownLatch(1);
        try {
            Future<Integer> a=executor.submit(()->{start.await();return send(aBody,true);});
            Future<Integer> b=executor.submit(()->{start.await();return send(bBody,true);}); start.countDown();
            assertEquals(200,a.get(20,TimeUnit.SECONDS)); assertEquals(200,b.get(20,TimeUnit.SECONDS));
            assertEquals(Set.of("PAID","ALREADY_PAID"), Set.of(receipts.findById(aId).orElseThrow().getOutcome(),
                    receipts.findById(bId).orElseThrow().getOutcome()));
        } finally {executor.shutdownNow();}
    }

    @Test void completedOrderEarnsBeansOnceAcrossDuplicateAndAdditionalTransfers() throws Exception {
        Tier tier=tiers.findByCodeIgnoreCase("SEED").orElseGet(Tier::new);
        tier.setCode("SEED"); tier.setName("Seed"); tier.setMinBeans(0L); tier.setKeepBeans(0L);
        tier.setEarnMultiplier(BigDecimal.ONE); tier.setDiscountPercent(BigDecimal.ZERO);
        tier.setFreeShipPerMonth(0); tier.setSortOrder(0); tier.setAvailable(true); tiers.saveAndFlush(tier);
        Order o=order(); o.setStatus("COMPLETED"); orders.saveAndFlush(o);
        String body=body(o,IDS.incrementAndGet(),50000,o.getPaymentCode());
        assertEquals(200,send(body,true));
        long balance=users.findById(o.getUser().getId()).orElseThrow().getBeanBalance(); assertTrue(balance>0);
        assertEquals(200,send(body,true)); assertEquals(200,send(body(o,IDS.incrementAndGet(),50000,o.getPaymentCode()),true));
        assertEquals(balance,users.findById(o.getUser().getId()).orElseThrow().getBeanBalance());
        assertTrue(ledger.findByUser_IdAndIdempotencyKey(o.getUser().getId(),"EARN:ORDER:"+o.getId()).isPresent());
    }

    @Test void wrongAccountDirectionAndContentAreRetainedAndChangedReplayRejected() throws Exception {
        for(String reason: List.of("WRONG_ACCOUNT","NOT_INCOMING","WRONG_CONTENT")) {
            Order o=order(); long id=IDS.incrementAndGet(); String body=body(o,id,50000,o.getPaymentCode());
            if(reason.equals("WRONG_ACCOUNT")) body=body.replace("123456789","987654321");
            if(reason.equals("NOT_INCOMING")) body=body.replace("\"in\"","\"out\"");
            if(reason.equals("WRONG_CONTENT")) body=body.replace("\"content\":\""+o.getPaymentCode(),"\"content\":\"WRONG");
            assertEquals(200,send(body,true)); assertEquals(reason,receipts.findById(id).orElseThrow().getOutcome());
            assertEquals("PENDING",orders.findById(o.getId()).orElseThrow().getPaymentStatus());
        }
        Order o=order(); long id=IDS.incrementAndGet(); String original=body(o,id,50000,o.getPaymentCode());
        assertEquals(200,send(original,true)); assertEquals(409,send(original.replace("50000","50001"),true));
    }

    @Test void codAndHistoricalManualConfirmationRemainCompatible() throws Exception {
        for (String method : List.of("COD", "CASH", "VIETQR")) {
            Order o=order(); o.setPaymentMethod(method); o.setPaymentStatus("UNPAID");
            o.setPaymentCode(null); o.setPaymentExpiresAt(null); orders.saveAndFlush(o);
            for(int i=0;i<2;i++) assertEquals(200,mvc.perform(post("/api/orders/"+o.getId()+"/payment/confirm")
                    .with(user("review-admin").roles("ADMIN"))).andReturn().getResponse().getStatus());
            assertEquals("PAID",orders.findById(o.getId()).orElseThrow().getPaymentStatus());
            assertEquals("PENDING",orders.findById(o.getId()).orElseThrow().getStatus());
        }
        Order banking=order();
        assertEquals(409,mvc.perform(post("/api/orders/"+banking.getId()+"/payment/confirm")
                .with(user("review-admin").roles("ADMIN"))).andReturn().getResponse().getStatus());
    }

    @Test void downstreamFailureRollsBackReceiptAndPaymentThenRetrySucceeds() throws Exception {
        Tier tier=tiers.findByCodeIgnoreCase("SEED").orElseGet(Tier::new);
        tier.setCode("SEED"); tier.setName("Seed"); tier.setMinBeans(0L); tier.setKeepBeans(0L);
        tier.setEarnMultiplier(BigDecimal.ZERO); tier.setDiscountPercent(BigDecimal.ZERO);
        tier.setFreeShipPerMonth(0); tier.setSortOrder(0); tier.setAvailable(true); tiers.saveAndFlush(tier);
        Order o=order(); o.setStatus("COMPLETED"); orders.saveAndFlush(o);
        long id=IDS.incrementAndGet(); String body=body(o,id,50000,o.getPaymentCode());
        try {
            assertEquals(409,send(body,true));
            assertFalse(receipts.existsById(id));
            assertEquals("PENDING",orders.findById(o.getId()).orElseThrow().getPaymentStatus());
        } finally { tier.setEarnMultiplier(BigDecimal.ONE); tiers.saveAndFlush(tier); }
        assertEquals(200,send(body,true)); assertEquals("PAID",receipts.findById(id).orElseThrow().getOutcome());
    }
}

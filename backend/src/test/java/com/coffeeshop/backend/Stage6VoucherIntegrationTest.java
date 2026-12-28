package com.coffeeshop.backend;

import com.coffeeshop.backend.util.VietnamTime;

import com.coffeeshop.backend.dto.*;
import com.coffeeshop.backend.entity.*;
import com.coffeeshop.backend.repository.*;
import com.coffeeshop.backend.security.JwtService;
import com.coffeeshop.backend.service.AuthService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest @AutoConfigureMockMvc
class Stage6VoucherIntegrationTest {
    private static final String KEY=testKey();
    private final JsonMapper json=JsonMapper.builder().build();
    @Autowired MockMvc mvc; @Autowired AuthService auth; @Autowired JwtService jwt; @Autowired UserRepository users;
    @Autowired ProductRepository products; @Autowired VoucherRepository vouchers; @Autowired UserVoucherRepository userVouchers;
    @Autowired VoucherUsageRepository usages; @Autowired OrderRepository orders; @Autowired AddressRepository addresses;
    @Autowired ProductSizeRepository sizes;
    @DynamicPropertySource static void jwtKey(DynamicPropertyRegistry r){r.add("jwt.secret",()->KEY);}
    @BeforeEach void seedDefaults(){seedTier("SEED",0,0);seedTier("SPROUT",30,1);seedTier("GREEN_LEAF",200,2);seedTier("FLOWER",600,3);}

    @Test void adminCrudAndUserCannotManageCampaigns() throws Exception {
        User admin=admin("voucher-admin"),user=user("voucher-user"); String at=jwt.generateToken(admin),ut=jwt.generateToken(user);
        VoucherRequest request=request("crud-"+tag(),VoucherType.PERCENT,new BigDecimal("20"),null,null,0,null,true,null);
        JsonNode made=json.readTree(mvc.perform(post("/api/admin/vouchers").header("Authorization",bearer(at)).contentType(MediaType.APPLICATION_JSON).content(voucherJson(request)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertEquals("PERCENT",made.get("type").asText());assertEquals(request.code().toUpperCase(Locale.ROOT),made.get("code").asText());
        mvc.perform(post("/api/admin/vouchers").header("Authorization",bearer(ut)).contentType(MediaType.APPLICATION_JSON).content(voucherJson(request)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/vouchers").header("Authorization",bearer(at)).param("search",request.code()))
                .andExpect(status().isOk());
        mvc.perform(delete("/api/admin/vouchers/{id}",made.get("id").asLong()).header("Authorization",bearer(at))).andExpect(status().isNoContent());
        assertFalse(vouchers.findById(made.get("id").asLong()).orElseThrow().getAvailable());
    }

    @Test void claimsAreOwnedAndRespectCampaignDatesAndTier() throws Exception {
        User member=user("claim-member"),other=user("claim-other"),admin=admin("claim-admin");String mt=jwt.generateToken(member),ot=jwt.generateToken(other),at=jwt.generateToken(admin);
        Voucher v=createVoucher("claim-"+tag(),VoucherType.FIXED,new BigDecimal("5000"),null,null,0,"SPROUT",false,null);
        mvc.perform(post("/api/me/vouchers/claim").header("Authorization",bearer(mt)).contentType(MediaType.APPLICATION_JSON).content("{\"code\":\""+v.getCode().toLowerCase(Locale.ROOT)+"\"}"))
                .andExpect(status().isConflict());
        member.setTier("SPROUT");users.saveAndFlush(member);
        JsonNode claimed=json.readTree(mvc.perform(post("/api/me/vouchers/claim").header("Authorization",bearer(mt)).contentType(MediaType.APPLICATION_JSON).content("{\"code\":\""+v.getCode().toLowerCase(Locale.ROOT)+"\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        long uvId=claimed.get("userVoucherId").asLong();
        mvc.perform(get("/api/me/vouchers/{id}",uvId).header("Authorization",bearer(ot))).andExpect(status().isNotFound());
        mvc.perform(post("/api/me/vouchers/claim").header("Authorization",bearer(mt)).contentType(MediaType.APPLICATION_JSON).content("{\"code\":\""+v.getCode()+"\"}"))
                .andExpect(status().isConflict());
        Voucher expired=createVoucher("old-"+tag(),VoucherType.FIXED,new BigDecimal("100"),null,null,0,null,false,null);
        expired.setStartAt(VietnamTime.now().minusDays(3));expired.setEndAt(VietnamTime.now().minusDays(2));vouchers.saveAndFlush(expired);
        mvc.perform(post("/api/me/vouchers/claim").header("Authorization",bearer(mt)).contentType(MediaType.APPLICATION_JSON).content("{\"code\":\""+expired.getCode()+"\"}"))
                .andExpect(status().isConflict());
        Voucher future=createVoucher("future-"+tag(),VoucherType.FIXED,new BigDecimal("100"),null,null,0,null,false,null);
        future.setStartAt(VietnamTime.now().plusHours(1));future.setEndAt(VietnamTime.now().plusDays(2));vouchers.saveAndFlush(future);
        mvc.perform(post("/api/me/vouchers/claim").header("Authorization",bearer(mt)).contentType(MediaType.APPLICATION_JSON).content("{\"code\":\""+future.getCode()+"\"}"))
                .andExpect(status().isConflict());
        JsonNode gift=json.readTree(mvc.perform(post("/api/admin/vouchers/gift").header("Authorization",bearer(at)).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(new AdminVoucherGiftRequest(member.getMemberCode(),v.getId()))))
                .andExpect(status().isConflict()).andReturn().getResponse().getContentAsString());
        assertNotNull(gift);
        Voucher giftable=createVoucher("gift-"+tag(),VoucherType.FIXED,new BigDecimal("1000"),null,null,0,null,false,null);
        JsonNode gifted=json.readTree(mvc.perform(post("/api/admin/vouchers/gift").header("Authorization",bearer(at)).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(new AdminVoucherGiftRequest(other.getMemberCode(),giftable.getId()))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        assertEquals("ADMIN_GIFT",gifted.get("source").asText());
    }

    @Test void previewDoesNotConsumePercentVoucherAndCheckoutSnapshotsThenCancelRestoresIt() throws Exception {
        User member=user("percent-member");String token=jwt.generateToken(member);Product p=product("20000.00");
        Voucher v=createVoucher("percent-"+tag(),VoucherType.PERCENT,new BigDecimal("50"),new BigDecimal("3000"),null,0,null,false,null);
        long uvId=claim(token,v.getCode());
        CreateOrderRequest body=orderRequest(p,uvId,null);
        JsonNode preview=json.readTree(mvc.perform(post("/api/orders/preview").header("Authorization",bearer(token)).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertEquals(0,new BigDecimal("3000.00").compareTo(preview.get("discountAmount").decimalValue()));assertEquals(0,new BigDecimal("17000.00").compareTo(preview.get("totalAmount").decimalValue()));
        assertEquals(UserVoucherStatus.AVAILABLE,userVouchers.findById(uvId).orElseThrow().getStatus());
        JsonNode placed=json.readTree(mvc.perform(post("/api/orders").header("Authorization",bearer(token)).header("Idempotency-Key","voucher-order-"+tag())
                        .header("X-Confirmed-Shipping-Fee", preview.get("shippingFee").asText()).header("X-Confirmed-Total-Amount", preview.get("totalAmount").asText())
                        .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        long orderId=placed.get("id").asLong();assertEquals("PERCENT",placed.get("voucherType").asText());assertEquals(0,new BigDecimal("17000.00").compareTo(placed.get("totalAmount").decimalValue()));
        assertEquals(UserVoucherStatus.USED,userVouchers.findById(uvId).orElseThrow().getStatus());
        assertEquals(1,usages.findByUserVoucher_Voucher_IdOrderByUsedAtDesc(v.getId()).size());
        mvc.perform(post("/api/orders").header("Authorization",bearer(token)).header("Idempotency-Key","voucher-reuse-"+tag())
                        .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body))).andExpect(status().isConflict());
        mvc.perform(post("/api/orders/my/{id}/cancel",orderId).header("Authorization",bearer(token)))
                .andExpect(status().isOk());
        assertEquals(UserVoucherStatus.AVAILABLE,userVouchers.findById(uvId).orElseThrow().getStatus());
        assertEquals(VoucherUsageStatus.RESTORED,usages.findByUserVoucher_Voucher_IdOrderByUsedAtDesc(v.getId()).get(0).getStatus());
    }

    @Test void fixedFreeShipAndFreeItemPricingAreServerCalculated() throws Exception {
        User member=user("type-member");String token=jwt.generateToken(member);
        Product priced=product("20000.00");
        Voucher fixed=createVoucher("fixed-"+tag(),VoucherType.FIXED,new BigDecimal("7000"),null,null,0,null,false,null);
        long fixedId=claim(token,fixed.getCode());
        JsonNode fixedPreview=preview(token,orderRequest(priced,fixedId,null));assertEquals(0,new BigDecimal("13000.00").compareTo(fixedPreview.get("totalAmount").decimalValue()));

        Address address=address(member);
        Voucher ship=createVoucher("ship-"+tag(),VoucherType.FREESHIP,new BigDecimal("9000"),new BigDecimal("8000"),null,0,null,false,null);
        long shipId=claim(token,ship.getCode());
        CreateOrderRequest delivery=new CreateOrderRequest(List.of(new CreateOrderRequest.Item(priced.getId(),1)),"DELIVERY",address.getId(),null,null,null,"CASH",null,null,null,shipId);
        JsonNode shipPreview=preview(token,delivery);assertEquals(0,new BigDecimal("8000.00").compareTo(shipPreview.get("discountAmount").decimalValue()));assertEquals(0,new BigDecimal("27000.00").compareTo(shipPreview.get("totalAmount").decimalValue()));

        Product free=product("12000.00");ProductSize size= ProductSize.builder().product(free).size("M").priceAddition(new BigDecimal("5000.00")).build();sizes.saveAndFlush(size);
        Voucher item=createVoucher("item-"+tag(),VoucherType.FREE_ITEM,null,null,free.getId(),0,null,false,null);
        long itemId=claim(token,item.getCode());
        JsonNode itemPreview=preview(token,orderRequest(free,itemId,"M"));assertEquals(0,new BigDecimal("12000.00").compareTo(itemPreview.get("discountAmount").decimalValue()));assertEquals(0,new BigDecimal("5000.00").compareTo(itemPreview.get("totalAmount").decimalValue()));
    }

    @Test void changedQuoteDoesNotConsumeVoucherOrChangeBeansAndConfirmedRetrySucceeds() throws Exception {
        User member=user("quote-voucher");String token=jwt.generateToken(member);Product p=product("20000.00");
        Voucher v=createVoucher("quote-"+tag(),VoucherType.FIXED,new BigDecimal("3000"),null,null,0,null,false,null);
        long uv=claim(token,v.getCode());CreateOrderRequest request=orderRequest(p,uv,null);
        JsonNode old=preview(token,request);
        p.setPrice(new BigDecimal("22000.00"));products.saveAndFlush(p);
        long before=orders.count();String key="quote-voucher-"+tag();
        JsonNode error=json.readTree(mvc.perform(post("/api/orders").header("Authorization",bearer(token))
                        .header("Idempotency-Key",key).header("X-Confirmed-Shipping-Fee",old.get("shippingFee").asText())
                        .header("X-Confirmed-Total-Amount",old.get("totalAmount").asText())
                        .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(request)))
                .andExpect(status().isConflict()).andReturn().getResponse().getContentAsString());
        assertEquals("QUOTE_CHANGED",error.get("code").asText());
        assertEquals(before,orders.count());
        assertEquals(UserVoucherStatus.AVAILABLE,userVouchers.findById(uv).orElseThrow().getStatus());
        assertEquals(0,usages.countByUserVoucher_Voucher_IdAndStatus(v.getId(),VoucherUsageStatus.USED));
        User unchanged=users.findById(member.getId()).orElseThrow();
        assertEquals(member.getBeanBalance(),unchanged.getBeanBalance());
        assertEquals(member.getTierQualifyingBeans(),unchanged.getTierQualifyingBeans());
        mvc.perform(post("/api/orders").header("Authorization",bearer(token)).header("Idempotency-Key",key)
                        .header("X-Confirmed-Shipping-Fee",error.get("quote").get("shippingFee").asText())
                        .header("X-Confirmed-Total-Amount",error.get("quote").get("totalAmount").asText())
                        .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(request)))
                .andExpect(status().isCreated());
        assertEquals(UserVoucherStatus.USED,userVouchers.findById(uv).orElseThrow().getStatus());
        assertEquals(before+1,orders.count());
    }

    @Test void beanRedemptionIsAtomicIdempotentAndDoesNotLowerQualifyingBeans() throws Exception {
        User member=user("bean-voucher");member.setBeanBalance(20L);member.setTierQualifyingBeans(80L);users.saveAndFlush(member);String token=jwt.generateToken(member);
        Voucher v=createVoucher("redeem-"+tag(),VoucherType.FIXED,new BigDecimal("10000"),null,null,10,null,false,null);
        mvc.perform(post("/api/me/vouchers/claim").header("Authorization",bearer(token)).contentType(MediaType.APPLICATION_JSON).content("{\"code\":\""+v.getCode()+"\"}"))
                .andExpect(status().isConflict());
        String request="{\"voucherId\":"+v.getId()+"}";String idem="redeem-voucher-"+tag();
        JsonNode first=json.readTree(mvc.perform(post("/api/me/vouchers/redeem").header("Authorization",bearer(token)).header("Idempotency-Key",idem).contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        JsonNode retry=json.readTree(mvc.perform(post("/api/me/vouchers/redeem").header("Authorization",bearer(token)).header("Idempotency-Key",idem).contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertEquals(first.get("userVoucherId").asLong(),retry.get("userVoucherId").asLong());
        User after=users.findById(member.getId()).orElseThrow();assertEquals(10L,after.getBeanBalance());assertEquals(80L,after.getTierQualifyingBeans());
        assertEquals(1,transactionsFor(member.getId(),"VOUCHER:REDEEM:"+idem));
    }

    @Test void voucherUsageLimitSerializesCheckoutAndRejectsSecondUse() throws Exception {
        User one=user("limit-one"),two=user("limit-two");String t1=jwt.generateToken(one),t2=jwt.generateToken(two);Product p=product("10000.00");
        Voucher v=createVoucher("limit-"+tag(),VoucherType.FIXED,new BigDecimal("1000"),null,null,0,null,false,1);
        long u1=claim(t1,v.getCode()),u2=claim(t2,v.getCode());
        mvc.perform(post("/api/orders").header("Authorization",bearer(t1)).header("Idempotency-Key","limit-a-"+tag())
                        .header("X-Confirmed-Shipping-Fee", "0").header("X-Confirmed-Total-Amount", "9000")
                        .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(orderRequest(p,u1,null))))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/orders").header("Authorization",bearer(t2)).header("Idempotency-Key","limit-b-"+tag()).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(orderRequest(p,u2,null))))
                .andExpect(status().isConflict());
        assertEquals(1,usages.countByUserVoucher_Voucher_IdAndStatus(v.getId(),VoucherUsageStatus.USED));
    }

    @Test void adminDisableKeepsVoucherHistoryAndFailedCheckoutDoesNotConsume() throws Exception {
        User admin=admin("disable-admin"),member=user("disable-member");String at=jwt.generateToken(admin),mt=jwt.generateToken(member);
        Voucher v=createVoucher("disable-"+tag(),VoucherType.FIXED,new BigDecimal("500"),null,null,0,null,false,null);long uv=claim(mt,v.getCode());
        Product p=product("10000.00");Product unavailable=product("10000.00");unavailable.setAvailable(false);products.saveAndFlush(unavailable);
        CreateOrderRequest invalid=orderRequest(unavailable,uv,null);
        mvc.perform(post("/api/orders").header("Authorization",bearer(mt)).header("Idempotency-Key","bad-voucher-order-"+tag()).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(invalid)))
                .andExpect(status().isConflict());
        assertEquals(UserVoucherStatus.AVAILABLE,userVouchers.findById(uv).orElseThrow().getStatus());
        mvc.perform(delete("/api/admin/vouchers/{id}",v.getId()).header("Authorization",bearer(at))).andExpect(status().isNoContent());
        assertTrue(vouchers.existsById(v.getId()));assertFalse(vouchers.findById(v.getId()).orElseThrow().getAvailable());
    }

    @Test void concurrentClaimBySameMemberCreatesOnlyOneWalletEntry() throws Exception {
        User member=user("claim-race");String token=jwt.generateToken(member);Voucher v=createVoucher("claimrace-"+tag(),VoucherType.FIXED,new BigDecimal("1000"),null,null,0,null,false,null);
        ExecutorService pool=Executors.newFixedThreadPool(2);CountDownLatch start=new CountDownLatch(1);
        try {Future<Integer> a=pool.submit(()->{start.await();return claimStatus(token,v.getCode());});Future<Integer> b=pool.submit(()->{start.await();return claimStatus(token,v.getCode());});start.countDown();int x=a.get(10,TimeUnit.SECONDS),y=b.get(10,TimeUnit.SECONDS);assertTrue((x==200&&y==409)||(x==409&&y==200));}
        finally{pool.shutdownNow();}
        assertEquals(1,userVouchers.findByVoucher_IdOrderByClaimedAtDesc(v.getId()).size());
    }

    @Test void concurrentCheckoutHonorsGlobalUsageLimit() throws Exception {
        User one=user("race-use-one"),two=user("race-use-two");String t1=jwt.generateToken(one),t2=jwt.generateToken(two);Product p=product("10000.00");
        Voucher v=createVoucher("raceuse-"+tag(),VoucherType.FIXED,new BigDecimal("1000"),null,null,0,null,false,1);long uv1=claim(t1,v.getCode()),uv2=claim(t2,v.getCode());
        CreateOrderRequest r1=orderRequest(p,uv1,null),r2=orderRequest(p,uv2,null);String k1="race-use-a-"+tag(),k2="race-use-b-"+tag();
        ExecutorService pool=Executors.newFixedThreadPool(2);CountDownLatch start=new CountDownLatch(1);
        try {Future<Integer> a=pool.submit(()->{start.await();return createStatus(t1,k1,r1);});Future<Integer> b=pool.submit(()->{start.await();return createStatus(t2,k2,r2);});start.countDown();int x=a.get(10,TimeUnit.SECONDS),y=b.get(10,TimeUnit.SECONDS);assertTrue((x==201&&y==409)||(x==409&&y==201));}
        finally{pool.shutdownNow();}
        assertEquals(1,usages.countByUserVoucher_Voucher_IdAndStatus(v.getId(),VoucherUsageStatus.USED));
    }

    @Test void expiryJobAndApiDoNotReportExpiredWalletVoucherAsAvailable() throws Exception {
        User member=user("expired-wallet");String token=jwt.generateToken(member);Voucher v=createVoucher("expwallet-"+tag(),VoucherType.FIXED,new BigDecimal("100"),null,null,0,null,false,null);long id=claim(token,v.getCode());
        UserVoucher uv=userVouchers.findById(id).orElseThrow();uv.setExpiresAt(VietnamTime.now().minusSeconds(1));userVouchers.saveAndFlush(uv);
        JsonNode page=json.readTree(mvc.perform(get("/api/me/vouchers").header("Authorization",bearer(token)).param("status","EXPIRED"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertEquals(1,page.get("totalElements").asInt());assertEquals("EXPIRED",page.get("content").get(0).get("status").asText());
    }

    @Test void validationCoversPercentRangeTierMinimumOrderAndFirstOrder() throws Exception {
        User admin=admin("validation-admin"),member=user("validation-member");String at=jwt.generateToken(admin),mt=jwt.generateToken(member);Product p=product("10000.00");
        VoucherRequest invalid=request("invalid-"+tag(),VoucherType.PERCENT,new BigDecimal("101"),null,null,0,null,false,null);
        mvc.perform(post("/api/admin/vouchers").header("Authorization",bearer(at)).contentType(MediaType.APPLICATION_JSON).content(voucherJson(invalid))).andExpect(status().isBadRequest());
        Voucher tiered=createVoucher("tiered-"+tag(),VoucherType.FIXED,new BigDecimal("100"),null,null,0,"SPROUT",false,null);
        mvc.perform(post("/api/me/vouchers/claim").header("Authorization",bearer(mt)).contentType(MediaType.APPLICATION_JSON).content("{\"code\":\""+tiered.getCode()+"\"}")).andExpect(status().isConflict());
        member.setTier("SPROUT");users.saveAndFlush(member);
        Voucher minimum=createVoucher("minimum-"+tag(),VoucherType.FIXED,new BigDecimal("1000"),null,null,0,null,false,null);minimum.setMinOrder(new BigDecimal("20000"));vouchers.saveAndFlush(minimum);
        long minimumId=claim(mt,minimum.getCode());
        mvc.perform(post("/api/orders/preview").header("Authorization",bearer(mt)).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(orderRequest(p,minimumId,null))))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/orders").header("Authorization",bearer(mt)).header("Idempotency-Key","prior-"+tag()).contentType(MediaType.APPLICATION_JSON)
                        .header("X-Confirmed-Shipping-Fee", "0").header("X-Confirmed-Total-Amount", p.getPrice().toPlainString())
                        .content(json.writeValueAsString(orderRequestNoVoucher(p)))).andExpect(status().isCreated());
        Voucher first=createVoucher("first-"+tag(),VoucherType.FIXED,new BigDecimal("1000"),null,null,0,null,true,null);long firstId=claim(mt,first.getCode());
        mvc.perform(post("/api/orders/preview").header("Authorization",bearer(mt)).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(orderRequest(p,firstId,null))))
                .andExpect(status().isConflict());
    }

    @Test void insufficientBeansCannotRedeemOrCreateWalletVoucher() throws Exception {
        User member=user("poor-bean");member.setBeanBalance(9L);member.setTierQualifyingBeans(90L);users.saveAndFlush(member);String token=jwt.generateToken(member);
        Voucher v=createVoucher("costly-"+tag(),VoucherType.FIXED,new BigDecimal("1000"),null,null,10,null,false,null);
        mvc.perform(post("/api/me/vouchers/redeem").header("Authorization",bearer(token)).header("Idempotency-Key","insufficient-"+tag())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"voucherId\":"+v.getId()+"}"))
                .andExpect(status().isConflict());
        assertFalse(userVouchers.existsByUser_IdAndVoucher_Id(member.getId(),v.getId()));
        assertEquals(9L,users.findById(member.getId()).orElseThrow().getBeanBalance());
    }

    @Test void freeShippingDiscountDoesNotReduceOrderBeansEarnedFromMerchandise() throws Exception {
        User member=user("ship-earner"),admin=admin("ship-completer");String token=jwt.generateToken(member),at=jwt.generateToken(admin);Product p=product("20000.00");
        Voucher ship=createVoucher("earnship-"+tag(),VoucherType.FREESHIP,new BigDecimal("15000"),null,null,0,null,false,null);long uv=claim(token,ship.getCode());
        CreateOrderRequest body=new CreateOrderRequest(List.of(new CreateOrderRequest.Item(p.getId(),1)),"DELIVERY",address(member).getId(),null,null,null,"CASH",null,null,null,uv);
        JsonNode made=json.readTree(mvc.perform(post("/api/orders").header("Authorization",bearer(token)).header("Idempotency-Key","earn-ship-"+tag())
                        .header("X-Confirmed-Shipping-Fee", "15000").header("X-Confirmed-Total-Amount", "20000")
                        .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        long orderId=made.get("id").asLong();Order order=orders.findById(orderId).orElseThrow();order.setPaymentStatus("PAID");orders.saveAndFlush(order);
        transition(orderId,at,"CONFIRMED");transition(orderId,at,"PREPARING");transition(orderId,at,"DELIVERING");transition(orderId,at,"COMPLETED");
        assertEquals(2L,users.findById(member.getId()).orElseThrow().getBeanBalance());
    }

    private VoucherRequest request(String code,VoucherType type,BigDecimal value,BigDecimal cap,Long freeId,long cost,String tier,boolean first,Integer limit){return new VoucherRequest(code,"Voucher "+code,"Description",null,type,value,cap,BigDecimal.ZERO,VietnamTime.now().minusHours(1),VietnamTime.now().plusDays(2),limit,1,cost,tier,first,freeId,true);}
    private String voucherJson(VoucherRequest r){return "{\"code\":\""+r.code()+"\",\"title\":\""+r.title()+"\",\"description\":\"Description\",\"type\":\""+r.type()+"\",\"value\":"+(r.value()==null?"null":r.value())+",\"maxDiscount\":"+(r.maxDiscount()==null?"null":r.maxDiscount())+",\"minOrder\":"+r.minOrder()+",\"startAt\":\""+r.startAt()+"\",\"endAt\":\""+r.endAt()+"\",\"usageLimit\":"+(r.usageLimit()==null?"null":r.usageLimit())+",\"usageLimitPerUser\":1,\"beanCost\":"+r.beanCost()+",\"tierRequired\":"+(r.tierRequired()==null?"null":"\""+r.tierRequired()+"\"")+",\"firstOrderOnly\":"+r.firstOrderOnly()+",\"freeProductId\":"+(r.freeProductId()==null?"null":r.freeProductId())+",\"available\":true}";}
    private Voucher createVoucher(String code,VoucherType type,BigDecimal value,BigDecimal cap,Long freeId,long cost,String tier,boolean first,Integer limit){Product free=freeId==null?null:products.findById(freeId).orElseThrow();Voucher v=new Voucher();v.setCode(code.toUpperCase(Locale.ROOT));v.setTitle("Voucher "+code);v.setType(type);v.setValue(value);v.setMaxDiscount(cap);v.setMinOrder(BigDecimal.ZERO);v.setStartAt(VietnamTime.now().minusHours(1));v.setEndAt(VietnamTime.now().plusDays(2));v.setUsageLimit(limit);v.setUsageLimitPerUser(1);v.setBeanCost(cost);v.setTierRequired(tier);v.setFirstOrderOnly(first);v.setFreeProduct(free);v.setAvailable(true);return vouchers.saveAndFlush(v);}
    private long claim(String token,String code)throws Exception {JsonNode n=json.readTree(mvc.perform(post("/api/me/vouchers/claim").header("Authorization",bearer(token)).contentType(MediaType.APPLICATION_JSON).content("{\"code\":\""+code+"\"}"))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());return n.get("userVoucherId").asLong();}
    private int claimStatus(String token,String code)throws Exception{return mvc.perform(post("/api/me/vouchers/claim").header("Authorization",bearer(token)).contentType(MediaType.APPLICATION_JSON).content("{\"code\":\""+code+"\"}")).andReturn().getResponse().getStatus();}
    private int createStatus(String token,String key,CreateOrderRequest request)throws Exception{return mvc.perform(post("/api/orders").header("Authorization",bearer(token)).header("Idempotency-Key",key)
            .header("X-Confirmed-Shipping-Fee", "0").header("X-Confirmed-Total-Amount", "9000")
            .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(request))).andReturn().getResponse().getStatus();}
    private void transition(long orderId,String token,String status)throws Exception{mvc.perform(put("/api/orders/{id}/status",orderId).header("Authorization",bearer(token)).contentType(MediaType.APPLICATION_JSON).content("{\"status\":\""+status+"\"}")).andExpect(status().isOk());}
    private JsonNode preview(String token,CreateOrderRequest request)throws Exception{return json.readTree(mvc.perform(post("/api/orders/preview").header("Authorization",bearer(token)).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(request))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());}
    private CreateOrderRequest orderRequest(Product p,long uv,String size){return new CreateOrderRequest(List.of(new CreateOrderRequest.Item(p.getId(),1,size,null,null,null,null,null,null)),null,null,null,null,null,"CASH",null,null,null,uv);}
    private CreateOrderRequest orderRequestNoVoucher(Product p){return new CreateOrderRequest(List.of(new CreateOrderRequest.Item(p.getId(),1)),null,null,null,null,null,"CASH",null,null,null);}
    private Address address(User user){return addresses.saveAndFlush(Address.builder().user(user).label("HOME").receiverName(user.getName()).receiverPhone("0912345678").street("12 Le Loi").ward("Ben Nghe").district("Quan 1").province("TP Ho Chi Minh").isDefault(true).build());}
    private Product product(String price){return products.saveAndFlush(Product.builder().name("Voucher product "+tag()).price(new BigDecimal(price)).category("SPECIAL_DRINKS").available(true).supportsSugar(true).supportsIce(true).supportsTemperature(true).build());}
    private User admin(String prefix){User u=user(prefix);u.setRole(Role.ADMIN);return users.saveAndFlush(u);}
    private User user(String prefix){RegisterRequest r=new RegisterRequest();r.setName("Voucher Member");r.setEmail(prefix+"-"+tag()+"@example.test");r.setPassword("IntegrationPassword123");return auth.register(r);}
    private void seedTier(String code,long min,int order){Tier t=tierRepo().findByCodeIgnoreCase(code).orElseGet(Tier::new);t.setCode(code);t.setName(code);t.setMinBeans(min);t.setKeepBeans(min);t.setEarnMultiplier(BigDecimal.ONE);t.setDiscountPercent(BigDecimal.ZERO);t.setFreeShipPerMonth(0);t.setSortOrder(order);t.setAvailable(true);tierRepo().saveAndFlush(t);}
    @Autowired TierRepository tierRepository;private TierRepository tierRepo(){return tierRepository;}
    @Autowired BeanTransactionRepository beanTransactions;private long transactionsFor(Long userId,String key){return beanTransactions.findByUser_IdAndIdempotencyKey(userId,key).stream().count();}
    private String bearer(String t){return "Bearer "+t;}private static String tag(){return UUID.randomUUID().toString().replace("-","").substring(0,20);}private static String testKey(){byte[] k=new byte[32];new SecureRandom().nextBytes(k);return Base64.getEncoder().encodeToString(k);}
}

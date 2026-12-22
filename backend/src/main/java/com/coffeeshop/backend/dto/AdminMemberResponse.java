package com.coffeeshop.backend.dto;

import java.time.LocalDateTime;

public record AdminMemberResponse(Long id, String name, String email, String phone, String memberCode,
                                  String tier, String tierName, LocalDateTime tierSince,
                                  Long beanBalance, Long tierQualifyingBeans) { }

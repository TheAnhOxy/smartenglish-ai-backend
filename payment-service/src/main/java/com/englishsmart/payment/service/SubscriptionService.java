package com.englishsmart.payment.service;

import com.englishsmart.payment.dto.request.SubscribeRequestDTO;
import com.englishsmart.payment.dto.response.SubscriptionPlanDTO;
import com.englishsmart.payment.dto.response.SubscriptionStatusResponseDTO;

import java.util.List;

public interface SubscriptionService {

    List<SubscriptionPlanDTO> getPlans();

    SubscriptionStatusResponseDTO subscribePlan(Long userId, SubscribeRequestDTO request);

    SubscriptionStatusResponseDTO getSubscriptionStatus(Long userId);
}

package com.englishsmart.payment.service;

import com.englishsmart.payment.dto.request.SepayWebhookPayload;
import com.englishsmart.payment.dto.response.SepayTransactionDTO;

import java.util.List;
import java.util.Map;

public interface SepayService {

    boolean verifyWebhookAuthorization(String authHeader);

    boolean processSepayWebhook(SepayWebhookPayload payload);

    Map<String, Object> getOrderStatus(String orderCode);

    Map<String, Object> getStaticQrData();

    List<SepayTransactionDTO> getSepayTransactions(String matchStatus);

    SepayTransactionDTO manualMatchTransaction(Long id, String orderCode);
}

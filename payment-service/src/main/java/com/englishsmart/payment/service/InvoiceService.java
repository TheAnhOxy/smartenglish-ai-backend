package com.englishsmart.payment.service;

import com.englishsmart.payment.dto.response.InvoiceDetailDTO;
import com.englishsmart.payment.entity.Invoice;
import com.englishsmart.payment.entity.Order;

import java.util.List;

public interface InvoiceService {

    /**
     * Tự động sinh hoặc phát hành Hóa đơn điện tử chuẩn Nghị định 123 cho Đơn hàng mua gói Premium
     */
    Invoice issueInvoiceForOrder(Order order);

    /**
     * Lấy chi tiết hóa đơn theo Order ID
     */
    InvoiceDetailDTO getInvoiceByOrderId(Long orderId);

    /**
     * Lấy chi tiết hóa đơn theo Số hóa đơn
     */
    InvoiceDetailDTO getInvoiceByNumber(String invoiceNumber);

    /**
     * Lấy danh sách hóa đơn điện tử cho Admin quản trị
     */
    List<InvoiceDetailDTO> getInvoices(String cqtStatus, String status);

    /**
     * Chuyển đổi Entity Invoice sang DTO
     */
    InvoiceDetailDTO mapToDetailDTO(Invoice inv);
}

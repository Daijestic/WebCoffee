package com.javaweb.service;

import java.util.Map;
import java.time.LocalDate;
import com.javaweb.dto.reponse.HoaDonResponse;
import com.javaweb.dto.request.HoaDonRequest;
import com.javaweb.dto.request.InvoiceRequest;
import org.springframework.data.domain.Page;

import java.util.List;

public interface HoaDonService {
    Long createInvoice(String username, InvoiceRequest invoiceRequest);
    Page<HoaDonResponse> getAllInvoice(Integer pageNo);
    HoaDonResponse getInvoiceById(Long id);
    Page<HoaDonResponse> findByTrangThai(String trangThai, Integer pageNo);
    void updateStatus(HoaDonRequest hoaDonRequest);
    Page<HoaDonResponse> filter(String search, String status, LocalDate from, LocalDate to, String payment, Integer pageNo);
    Map<String, Long> getStats(String status, LocalDate from, LocalDate to, String payment);
    void deleteHoaDon(Long idHoaDon);
}

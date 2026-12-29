package com.javaweb.service;

import com.javaweb.enums.Role;
import com.javaweb.enums.TrangThaiDonHang;
import com.javaweb.repository.HoaDonRepository;
import com.javaweb.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Thống kê bán hàng. Doanh thu chỉ tính tiền món của đơn HOÀN THÀNH, không gồm phí ship.
 */
@Service
@Transactional(readOnly = true)
public class ReportService {

    @Autowired
    private HoaDonRepository hoaDonRepository;

    @Autowired
    private UserRepository userRepository;

    public Map<String, Object> getSummary(LocalDate start, LocalDate end) {
        long days = ChronoUnit.DAYS.between(start, end) + 1;
        long revenue = revenue(start, end);
        long previous = revenue(start.minusDays(days), start.minusDays(1));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalOrders", hoaDonRepository.countByNgayGioLapHoaDonGreaterThanEqualAndNgayGioLapHoaDonLessThan(
                toDate(start), toDate(end.plusDays(1))));
        result.put("totalRevenue", revenue);
        result.put("totalCustomers", userRepository.countByLoaiUserAndNgayTaoGreaterThanEqualAndNgayTaoLessThan(
                Role.USER.name(), toDate(start), toDate(end.plusDays(1))));
        // Kỳ trước không có doanh thu thì không tính được tỷ lệ tăng trưởng
        result.put("growthRate", previous == 0 ? 0 : percent(revenue - previous, previous));
        return result;
    }

    public List<Map<String, Object>> getSales(LocalDate start, LocalDate end, String groupBy) {
        Map<LocalDate, Long> revenueByPeriod = new TreeMap<>();
        revenueByDay(start, end).forEach((date, revenue) ->
                revenueByPeriod.merge(periodStart(date, groupBy), revenue, Long::sum));
        List<Map<String, Object>> result = new ArrayList<>();
        revenueByPeriod.forEach((date, revenue) -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("date", date.toString());
            row.put("revenue", revenue);
            result.add(row);
        });
        return result;
    }

    public List<Map<String, Object>> getCategories(LocalDate start, LocalDate end) {
        Map<String, long[]> byCategory = new LinkedHashMap<>();
        List<ProductSales> products = salesByProduct(start, end);
        for (ProductSales product : products) {
            long[] sum = byCategory.computeIfAbsent(product.category(), name -> new long[2]);
            sum[0] += product.quantity();
            sum[1] += product.revenue();
        }
        long total = total(products);
        List<Map<String, Object>> result = new ArrayList<>();
        byCategory.forEach((name, sum) -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("name", name);
            putSales(row, sum[0], sum[1], total);
            result.add(row);
        });
        return result;
    }

    public List<Map<String, Object>> getTopProducts(LocalDate start, LocalDate end, int limit) {
        List<ProductSales> products = salesByProduct(start, end);
        long total = total(products);
        return products.stream().limit(Math.max(limit, 0)).map(product -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", product.id());
            row.put("name", product.name());
            row.put("category", product.category());
            putSales(row, product.quantity(), product.revenue(), total);
            return row;
        }).toList();
    }

    private record ProductSales(Long id, String name, String category, long quantity, long revenue) {
    }

    // Cộng dồn trong cơ sở dữ liệu, chỉ nhận về mỗi ngày hoặc mỗi món một dòng
    private Map<LocalDate, Long> revenueByDay(LocalDate start, LocalDate end) {
        Map<LocalDate, Long> result = new TreeMap<>();
        for (Object[] row : hoaDonRepository.revenueByDay(TrangThaiDonHang.HOAN_THANH, toDate(start), toDate(end.plusDays(1)))) {
            result.put((LocalDate) row[0], row[1] == null ? 0L : (Long) row[1]);
        }
        return result;
    }

    private long revenue(LocalDate start, LocalDate end) {
        return revenueByDay(start, end).values().stream().mapToLong(Long::longValue).sum();
    }

    private List<ProductSales> salesByProduct(LocalDate start, LocalDate end) {
        return hoaDonRepository.salesByProduct(TrangThaiDonHang.HOAN_THANH, toDate(start), toDate(end.plusDays(1))).stream()
                .map(row -> new ProductSales((Long) row[0], (String) row[1], (String) row[2], (Long) row[3], (Long) row[4]))
                .toList();
    }

    private static long total(List<ProductSales> products) {
        return products.stream().mapToLong(ProductSales::revenue).sum();
    }

    private static void putSales(Map<String, Object> row, long quantity, long revenue, long total) {
        row.put("quantity", quantity);
        row.put("revenue", revenue);
        row.put("percentage", total == 0 ? 0 : percent(revenue, total));
    }

    private static double percent(long part, long whole) {
        return Math.round(part * 1000.0 / whole) / 10.0;
    }

    private static LocalDate periodStart(LocalDate date, String groupBy) {
        return switch (groupBy) {
            case "weekly" -> date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            case "monthly" -> date.withDayOfMonth(1);
            case "quarterly" -> date.with(date.getMonth().firstMonthOfQuarter()).withDayOfMonth(1);
            case "yearly" -> date.withDayOfYear(1);
            default -> date;
        };
    }

    private static Date toDate(LocalDate date) {
        return Date.from(date.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }
}

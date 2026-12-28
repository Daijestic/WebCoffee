package com.javaweb.service;

import com.javaweb.entity.ChiTietHoaDonEntity;
import com.javaweb.entity.HoaDonEntity;
import com.javaweb.entity.MonEntity;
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
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;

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
        long revenue = revenue(completed(start, end));
        long previous = revenue(completed(start.minusDays(days), start.minusDays(1)));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalOrders", orders(start, end).size());
        result.put("totalRevenue", revenue);
        result.put("totalCustomers", userRepository.countByLoaiUserAndNgayTaoGreaterThanEqualAndNgayTaoLessThan(
                Role.USER.name(), toDate(start), toDate(end.plusDays(1))));
        // Kỳ trước không có doanh thu thì không tính được tỷ lệ tăng trưởng
        result.put("growthRate", previous == 0 ? 0 : percent(revenue - previous, previous));
        return result;
    }

    public List<Map<String, Object>> getSales(LocalDate start, LocalDate end, String groupBy) {
        Map<LocalDate, Long> revenueByPeriod = new TreeMap<>();
        for (HoaDonEntity order : completed(start, end)) {
            LocalDate date = order.getNgayGioLapHoaDon().toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
            revenueByPeriod.merge(periodStart(date, groupBy), revenue(List.of(order)), Long::sum);
        }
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
        return salesBy(start, end, MonEntity::getLoaiMon, (row, mon) -> row.put("name", mon.getLoaiMon()));
    }

    public List<Map<String, Object>> getTopProducts(LocalDate start, LocalDate end, int limit) {
        return salesBy(start, end, MonEntity::getIdMon, (row, mon) -> {
            row.put("id", mon.getIdMon());
            row.put("name", mon.getTenMon());
            row.put("category", mon.getLoaiMon());
        }).stream()
                .sorted(Comparator.comparing((Map<String, Object> row) -> (Long) row.get("quantity")).reversed())
                .limit(Math.max(limit, 0))
                .toList();
    }

    private List<Map<String, Object>> salesBy(LocalDate start, LocalDate end, Function<MonEntity, Object> key,
                                              java.util.function.BiConsumer<Map<String, Object>, MonEntity> describe) {
        List<HoaDonEntity> orders = completed(start, end);
        long total = revenue(orders);
        Map<Object, Map<String, Object>> rows = new LinkedHashMap<>();
        for (HoaDonEntity order : orders) {
            for (ChiTietHoaDonEntity item : order.getChiTietHoaDons()) {
                Map<String, Object> row = rows.computeIfAbsent(key.apply(item.getMon()), k -> {
                    Map<String, Object> created = new LinkedHashMap<>();
                    describe.accept(created, item.getMon());
                    return created;
                });
                row.merge("quantity", item.getSoLuong(), (a, b) -> (Long) a + (Long) b);
                row.merge("revenue", amount(item), (a, b) -> (Long) a + (Long) b);
            }
        }
        rows.values().forEach(row -> row.put("percentage", total == 0 ? 0 : percent((Long) row.get("revenue"), total)));
        return new ArrayList<>(rows.values());
    }

    private List<HoaDonEntity> orders(LocalDate start, LocalDate end) {
        return hoaDonRepository.findByNgayGioLapHoaDonGreaterThanEqualAndNgayGioLapHoaDonLessThan(
                toDate(start), toDate(end.plusDays(1)));
    }

    private List<HoaDonEntity> completed(LocalDate start, LocalDate end) {
        return orders(start, end).stream()
                .filter(order -> TrangThaiDonHang.HOAN_THANH.equals(order.getTrangThai()))
                .toList();
    }

    private static long revenue(List<HoaDonEntity> orders) {
        return orders.stream()
                .flatMap(order -> order.getChiTietHoaDons().stream())
                .mapToLong(ReportService::amount)
                .sum();
    }

    private static long amount(ChiTietHoaDonEntity item) {
        return item.getDonGia() == null ? 0 : item.getDonGia() * item.getSoLuong();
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

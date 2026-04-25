package com.levitim.dao;

import com.levitim.dto.tongquan.DichVuThongKeDto;
import com.levitim.dto.tongquan.KhachNhanPhongDto;

import java.util.List;
import java.util.Map;

public interface TongQuanDao {

    double getTotalRevenueCurrentMonth();

    double getTotalRevenueByMonthYear(int month, int year);

    int getTotalBookings();

    double getOccupancyRate();

    double getFbRevenue();

    Map<String, Double> getRevenueByMonth(int limitMonths);

    Map<String, Double> getRevenueByYear(int year);

    Map<String, Integer> getRoomTypeCapacity();

    Map<String, Integer> getRoomStatusCounts();

    List<KhachNhanPhongDto> getTodayCheckIns();

    int getTodayCheckInCount();

    List<DichVuThongKeDto> getTopProducts();
}

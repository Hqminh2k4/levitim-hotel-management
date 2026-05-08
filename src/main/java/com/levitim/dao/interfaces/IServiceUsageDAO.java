package com.levitim.dao.interfaces;

import com.levitim.entities.ServiceUsage;
import com.levitim.dto.booking.ServiceUsageSummary;

import java.sql.SQLException;
import java.util.List;

public interface IServiceUsageDAO {

    void insertAll(List<ServiceUsage> usages) throws SQLException;

    List<ServiceUsageSummary> findSummariesByReservationDetailId(String reservationDetailId) throws SQLException;

    List<ServiceUsage> findByReservationId(String reservationId) throws SQLException;
}

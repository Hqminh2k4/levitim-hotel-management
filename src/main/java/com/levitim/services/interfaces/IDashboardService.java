package com.levitim.services.interfaces;

import com.levitim.dto.dashboard.DashboardSnapshot;
import com.levitim.services.ServiceException;

public interface IDashboardService {

    DashboardSnapshot loadSnapshot() throws ServiceException;

    /** Biểu đồ cột theo năm (sum net theo tháng); KPI tháng hiện tại vẫn theo lịch hệ thống. */
    DashboardSnapshot loadSnapshot(int monthlySeriesYear) throws ServiceException;
}

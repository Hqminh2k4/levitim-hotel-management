package com.levitim.dao.interfaces;

import com.levitim.entities.ServiceUsage;

import java.sql.SQLException;
import java.util.List;

public interface IServiceUsageDAO {

    void insertAll(List<ServiceUsage> usages) throws SQLException;
}

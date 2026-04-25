package com.levitim.dao;

import com.levitim.entity.DichVu;
import java.util.List;

public interface DichVuDao {
    List<DichVu> findActiveServices();
}

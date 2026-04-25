package com.levitim.service;

import com.levitim.dao.ChiTietCaLamDao;
import com.levitim.config.AppDependencies;
import com.levitim.entity.ChiTietCaLam;

public class CaLamService {
    
    private final ChiTietCaLamDao chiTietCaLamDao;
    
    public CaLamService() {
        this(AppDependencies.chiTietCaLamDao());
    }

    public CaLamService(ChiTietCaLamDao chiTietCaLamDao) {
        this.chiTietCaLamDao = chiTietCaLamDao;
    }
    
    /**
     * Xác thực xem nhân viên đã mở ca làm việc hợp lệ để thực hiện các giao dịch tài chính hay chưa.
     * @param maNhanVien Mã nhân viên đang thực hiện giao dịch
     * @return true nếu ca làm đang mở hợp lệ
     * @throws IllegalStateException Nếu nhân viên chưa mở ca, ngoài giờ ca, hoặc ca đã kết thúc.
     */
    public boolean validateActiveShiftForTransaction(String maNhanVien) throws IllegalStateException {
        ChiTietCaLam currentShift = chiTietCaLamDao.findCurrentShift(maNhanVien);
        
        if (currentShift == null) {
            throw new IllegalStateException("Nhân viên không có ca làm việc nào được phân công hôm nay.");
        }
        
        if (currentShift.getThoiGianMoCaThucTe() == null) {
            throw new IllegalStateException("Lỗi Tài chính: Vui lòng [Mở ca] tại Dashboard trước khi thực hiện thanh toán/thu tiền.");
        }
        
        if (currentShift.getThoiGianKetCaThucTe() != null) {
            throw new IllegalStateException("Lỗi Tài chính: Ca làm của bạn đã kết thúc. Không thể thực hiện giao dịch.");
        }
        
        return true;
    }

    public double getCarryOverBalance() {
        return chiTietCaLamDao.getPreviousShiftBalance();
    }
}

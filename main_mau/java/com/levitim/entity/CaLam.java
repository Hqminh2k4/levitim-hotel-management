package com.levitim.entity;

import java.time.LocalDateTime;

public class CaLam {
    private String maCaLam;
    private LocalDateTime gioNhanCa;
    private LocalDateTime gioKetCa;
    private boolean trangThai;

    public CaLam() {
    }

    public CaLam(String maCaLam, LocalDateTime gioNhanCa, LocalDateTime gioKetCa, boolean trangThai) {
        this.maCaLam = maCaLam;
        this.gioNhanCa = gioNhanCa;
        this.gioKetCa = gioKetCa;
        this.trangThai = trangThai;
    }

    public String getMaCaLam() {
        return maCaLam;
    }

    public void setMaCaLam(String maCaLam) {
        this.maCaLam = maCaLam;
    }

    public LocalDateTime getGioNhanCa() {
        return gioNhanCa;
    }

    public void setGioNhanCa(LocalDateTime gioNhanCa) {
        this.gioNhanCa = gioNhanCa;
    }

    public LocalDateTime getGioKetCa() {
        return gioKetCa;
    }

    public void setGioKetCa(LocalDateTime gioKetCa) {
        this.gioKetCa = gioKetCa;
    }

    public boolean isTrangThai() {
        return trangThai;
    }

    public void setTrangThai(boolean trangThai) {
        this.trangThai = trangThai;
    }

    @Override
    public String toString() {
        return maCaLam;
    }
}

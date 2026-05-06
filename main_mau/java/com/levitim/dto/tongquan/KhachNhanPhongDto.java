package com.levitim.dto.tongquan;

public class KhachNhanPhongDto {

    public String customerName;
    public String roomType;
    public String checkInTime;

    public KhachNhanPhongDto() {
    }

    public KhachNhanPhongDto(String customerName, String roomType, String checkInTime) {
        this.customerName = customerName;
        this.roomType = roomType;
        this.checkInTime = checkInTime;
    }
}

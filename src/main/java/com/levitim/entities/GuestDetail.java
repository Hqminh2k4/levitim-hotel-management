package com.levitim.entities;

public class GuestDetail {
    private String guestDetailId;
    private String reservationId;
    private String detailId;
    private String guestId;
    private String guestRole;

    public GuestDetail() {
    }

    public GuestDetail(String guestDetailId, String reservationId, String detailId, String guestId, String guestRole) {
        this.guestDetailId = guestDetailId;
        this.reservationId = reservationId;
        this.detailId = detailId;
        this.guestId = guestId;
        this.guestRole = guestRole;
    }

    public String getGuestDetailId() {
        return guestDetailId;
    }

    public void setGuestDetailId(String guestDetailId) {
        this.guestDetailId = guestDetailId;
    }

    public String getReservationId() {
        return reservationId;
    }

    public void setReservationId(String reservationId) {
        this.reservationId = reservationId;
    }

    public String getDetailId() {
        return detailId;
    }

    public void setDetailId(String detailId) {
        this.detailId = detailId;
    }

    public String getGuestId() {
        return guestId;
    }

    public void setGuestId(String guestId) {
        this.guestId = guestId;
    }

    public String getGuestRole() {
        return guestRole;
    }

    public void setGuestRole(String guestRole) {
        this.guestRole = guestRole;
    }
}

package com.levitim.dto.dashboard;

/** Một dòng check-in dự kiến / thực tế trong ngày (Reservation + Detail + Guest). */
public record DashboardCheckInRow(String guestName, String typeAndRoom, String timeHm) {
}

package com.levitim.dto.dashboard;

/** Tỷ lệ phòng theo loại (phòng đang KD). */
public record RoomTypeShare(String typeName, int roomCount, double percentOfActiveRooms) {
}

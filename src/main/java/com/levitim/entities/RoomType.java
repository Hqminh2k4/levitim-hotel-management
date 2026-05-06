package com.levitim.entities;

public class RoomType {
    private String roomTypeId;
    private String typeName;
    private Integer maxOccupancy;
    private Boolean isActive;

    public RoomType() {
    }

    public RoomType(String roomTypeId, String typeName, Integer maxOccupancy, Boolean isActive) {
        this.roomTypeId = roomTypeId;
        this.typeName = typeName;
        this.maxOccupancy = maxOccupancy;
        this.isActive = isActive;
    }

    public String getRoomTypeId() {
        return roomTypeId;
    }

    public void setRoomTypeId(String roomTypeId) {
        this.roomTypeId = roomTypeId;
    }

    public String getTypeName() {
        return typeName;
    }

    public void setTypeName(String typeName) {
        this.typeName = typeName;
    }

    public Integer getMaxOccupancy() {
        return maxOccupancy;
    }

    public void setMaxOccupancy(Integer maxOccupancy) {
        this.maxOccupancy = maxOccupancy;
    }

    public Boolean getIsActive() {
        return isActive;
    }

    public void setIsActive(Boolean isActive) {
        this.isActive = isActive;
    }
}

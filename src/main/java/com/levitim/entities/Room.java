package com.levitim.entities;

public class Room {
    private String roomId;
    private String roomName;
    private String roomTypeId;
    private String statusRoom;
    private Boolean isActive;

    public Room() {
    }

    public Room(String roomId, String roomName, String roomTypeId, String statusRoom, Boolean isActive) {
        this.roomId = roomId;
        this.roomName = roomName;
        this.roomTypeId = roomTypeId;
        this.statusRoom = statusRoom;
        this.isActive = isActive;
    }

    public String getRoomId() {
        return roomId;
    }

    public void setRoomId(String roomId) {
        this.roomId = roomId;
    }

    public String getRoomName() {
        return roomName;
    }

    public void setRoomName(String roomName) {
        this.roomName = roomName;
    }

    public String getRoomTypeId() {
        return roomTypeId;
    }

    public void setRoomTypeId(String roomTypeId) {
        this.roomTypeId = roomTypeId;
    }

    public String getStatusRoom() {
        return statusRoom;
    }

    public void setStatusRoom(String statusRoom) {
        this.statusRoom = statusRoom;
    }

    public Boolean getIsActive() {
        return isActive;
    }

    public void setIsActive(Boolean isActive) {
        this.isActive = isActive;
    }
}

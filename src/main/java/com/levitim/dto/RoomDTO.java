package com.levitim.dto;

import java.math.BigDecimal;

public final class RoomDTO {
    public record ReceptionRoomCard(
            String roomId,
            String roomName,
            String roomTypeId,
            String roomTypeName,
            String statusRoom,
            boolean active,
            BigDecimal hourlyPrice,
            BigDecimal nightlyPrice
    ) {
    }
}

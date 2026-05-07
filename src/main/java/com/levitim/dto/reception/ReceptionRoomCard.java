package com.levitim.dto.reception;

import java.math.BigDecimal;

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

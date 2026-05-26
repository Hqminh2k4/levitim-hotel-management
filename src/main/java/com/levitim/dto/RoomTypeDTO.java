package com.levitim.dto;

import java.math.BigDecimal;

public final class RoomTypeDTO {
    /**
     * Room type row for dashboard cards (RoomType + Room counts + current RoomRate), per final.sql.
     */
    public static class RoomTypeSummaryDto {

        private final String roomTypeId;
        private final String typeName;
        private final int maxOccupancy;
        private final int vacantCount;
        private final int totalRooms;
        private final BigDecimal nightlyPrice;
        private final BigDecimal hourlyPrice;

        public RoomTypeSummaryDto(String roomTypeId,
                                  String typeName,
                                  int maxOccupancy,
                                  int vacantCount,
                                  int totalRooms,
                                  BigDecimal nightlyPrice,
                                  BigDecimal hourlyPrice) {
            this.roomTypeId = roomTypeId;
            this.typeName = typeName;
            this.maxOccupancy = maxOccupancy;
            this.vacantCount = vacantCount;
            this.totalRooms = totalRooms;
            this.nightlyPrice = nightlyPrice;
            this.hourlyPrice = hourlyPrice;
        }

        public String getRoomTypeId() {
            return roomTypeId;
        }

        public String getTypeName() {
            return typeName;
        }

        public int getMaxOccupancy() {
            return maxOccupancy;
        }

        public int getVacantCount() {
            return vacantCount;
        }

        public int getTotalRooms() {
            return totalRooms;
        }

        public BigDecimal getNightlyPrice() {
            return nightlyPrice;
        }

        public BigDecimal getHourlyPrice() {
            return hourlyPrice;
        }
    }
}

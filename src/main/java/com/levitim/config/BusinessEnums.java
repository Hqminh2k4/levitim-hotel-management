package com.levitim.config;

import java.util.List;

public final class BusinessEnums {

    public static final int PREBOOK_MIN_ADVANCE_HOURS = 2;
    public static final int PREBOOK_EARLY_CHECKIN_GRACE_HOURS = 2;

    private BusinessEnums() {
    }

    public static final class RoomStatus {
        public static final String VACANT = "Vacant";
        public static final String RESERVED = "Reserved";
        public static final String OCCUPIED = "Occupied";
        public static final String DIRTY = "Dirty";
        public static final String CLEANING = "Cleaning";
        public static final String MAINTENANCE = "Maintenance";
        public static final List<String> VALUES = List.of(VACANT, RESERVED, OCCUPIED, DIRTY, CLEANING, MAINTENANCE);

        private RoomStatus() {
        }
    }

    public static final class ServiceStockStatus {
        public static final String IN_STOCK = "InStock";
        public static final String OUT_OF_STOCK = "OutOfStock";
        public static final String LOW_STOCK = "LowStock";
        public static final List<String> VALUES = List.of(IN_STOCK, OUT_OF_STOCK, LOW_STOCK);

        private ServiceStockStatus() {
        }
    }

    public static final class StaffPosition {
        public static final String MANAGER = "Manager";
        public static final String RECEPTIONIST = "Receptionist";
        public static final String SECURITY = "Security";
        public static final String HOUSEKEEPING = "Housekeeping";
        public static final List<String> VALUES = List.of(MANAGER, RECEPTIONIST, SECURITY, HOUSEKEEPING);

        private StaffPosition() {
        }
    }

    public static final class UserRole {
        public static final String USER = "USER";
        public static final String ADMIN = "ADMIN";
        public static final List<String> VALUES = List.of(USER, ADMIN);

        private UserRole() {
        }
    }

    public static final class SurchargeType {
        public static final String EARLY_CHECK_IN = "EarlyCheckIn";
        public static final String LATE_CHECK_OUT_BY_NIGHT = "LateCheckOutByNight";
        public static final String LATE_CHECK_OUT_BY_HOUR = "LateCheckOutByHour";
        public static final List<String> VALUES = List.of(EARLY_CHECK_IN, LATE_CHECK_OUT_BY_NIGHT, LATE_CHECK_OUT_BY_HOUR);

        private SurchargeType() {
        }
    }

    public static final class RoomAssetCondition {
        public static final String GOOD = "Good";
        public static final String DAMAGED = "Damaged";
        public static final String LOST = "Lost";
        public static final List<String> VALUES = List.of(GOOD, DAMAGED, LOST);

        private RoomAssetCondition() {
        }
    }

    public static final class BookingType {
        public static final String PRE_BOOKED = "PreBooked";
        public static final String WALK_IN = "WalkIn";
        public static final List<String> VALUES = List.of(PRE_BOOKED, WALK_IN);

        private BookingType() {
        }
    }

    public static final class ReservationStatus {
        public static final String PENDING = "Pending";
        public static final String CANCELLED = "Cancelled";
        public static final String CHECKED_IN = "CheckedIn";
        public static final String CHECKED_OUT = "CheckedOut";
        public static final String NO_SHOW = "NoShow";
        public static final List<String> VALUES = List.of(PENDING, CANCELLED, CHECKED_IN, CHECKED_OUT, NO_SHOW);

        private ReservationStatus() {
        }
    }

    public static final class ReservationDetailStatus {
        public static final String PENDING = "Pending";
        public static final String CHECKED_IN = "CheckedIn";
        public static final String CHECKING_OUT = "CheckingOut";
        public static final String CHECKED_OUT = "CheckedOut";
        public static final String CANCELLED = "Cancelled";
        public static final String NO_SHOW = "NoShow";
        public static final List<String> VALUES = List.of(PENDING, CHECKED_IN, CHECKING_OUT, CHECKED_OUT, CANCELLED, NO_SHOW);

        private ReservationDetailStatus() {
        }
    }

    public static final class GuestRole {
        public static final String LEADER = "LEADER";
        public static final String MEMBER = "MEMBER";
        public static final List<String> VALUES = List.of(LEADER, MEMBER);

        private GuestRole() {
        }
    }

    public static final class InvoiceLineType {
        public static final String ROOM_CHARGE = "RoomCharge";
        public static final String SERVICE_CHARGE = "ServiceCharge";
        public static final String TIME_SURCHARGE = "TimeSurcharge";
        public static final String DAMAGE_CHARGE = "DamageCharge";
        public static final String DEPOSIT = "Deposit";
        public static final String REFUND = "Refund";
        public static final String ROOM_CHANGE_CHARGE = "RoomChangeCharge";
        public static final List<String> VALUES = List.of(ROOM_CHARGE, SERVICE_CHARGE, TIME_SURCHARGE, DAMAGE_CHARGE,
                DEPOSIT, REFUND, ROOM_CHANGE_CHARGE);

        private InvoiceLineType() {
        }
    }

    public static final class UnitOfMeasure {
        public static final String HOUR = "Hour";
        public static final String NIGHT = "Night";
        public static final String ITEM = "Item";
        public static final List<String> VALUES = List.of(HOUR, NIGHT, ITEM);

        private UnitOfMeasure() {
        }
    }
}

package com.levitim.dto.booking;

/**
 * Gán khách vào phiếu ({@code GuestDetail}): một {@code guestId} và cờ đại diện (LEADER / MEMBER theo {@code final.sql}).
 */
public record ReservationGuestRoleAssignment(String guestId, boolean leader) {
}

package com.levitim.utils;

import com.levitim.entities.Guest;

import java.util.List;
import java.util.function.Consumer;

/**
 * Khi mở màn khách hàng từ form đặt phòng ("Thêm mới KH"), lưu callback để đưa danh sách khách đã chọn quay lại form.
 */
public final class BookingGuestPickerContext {

    private static boolean picking;
    private static Consumer<List<Guest>> onComplete;

    private BookingGuestPickerContext() {
    }

    public static void beginPick(Consumer<List<Guest>> callback) {
        picking = true;
        onComplete = callback;
    }

    public static boolean isPicking() {
        return picking;
    }

    public static void complete(List<Guest> guests) {
        if (!picking) {
            return;
        }
        picking = false;
        Consumer<List<Guest>> c = onComplete;
        onComplete = null;
        if (c != null && guests != null) {
            c.accept(guests);
        }
    }

    public static void cancelPick() {
        picking = false;
        onComplete = null;
    }
}

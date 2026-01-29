package com.hotelio.booking.service;

import com.hotelio.proto.booking.BookingResponse;
import com.hotelio.proto.booking.BookingListResponse;

public interface BookingOrchestrator {
    BookingResponse createBooking(String userId, String hotelId, String promoCode);
    BookingListResponse listBookings(String userId);
}
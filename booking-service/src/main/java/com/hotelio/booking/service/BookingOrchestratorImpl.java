package com.hotelio.booking.service;

import com.hotelio.booking.client.MonolithClient;
import com.hotelio.booking.dto.PromoCodeDto;
import com.hotelio.booking.entity.Booking;
import com.hotelio.booking.event.BookingCreatedEvent;
import com.hotelio.booking.kafka.BookingEventPublisher;
import com.hotelio.booking.repository.BookingRepository;
import com.hotelio.proto.booking.BookingListResponse;
import com.hotelio.proto.booking.BookingResponse;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class BookingOrchestratorImpl implements BookingOrchestrator {

    private final MonolithClient monolithClient;
    private final BookingRepository bookingRepository;
    private final BookingEventPublisher bookingEventPublisher;

    public BookingOrchestratorImpl(
            MonolithClient monolithClient,
            BookingRepository bookingRepository,
            BookingEventPublisher bookingEventPublisher
    ) {
        this.monolithClient = monolithClient;
        this.bookingRepository = bookingRepository;
        this.bookingEventPublisher = bookingEventPublisher;
    }

    @Override
    public BookingResponse createBooking(String userId, String hotelId, String promoCode) {
        // 1. Валидация пользователя
        if (!monolithClient.isUserActive(userId)) {
            throw new IllegalArgumentException("User is inactive");
        }
        if (monolithClient.isUserBlacklisted(userId)) {
            throw new IllegalArgumentException("User is blacklisted");
        }

        // 2. Валидация отеля
        if (!monolithClient.isHotelOperational(hotelId)) {
            throw new IllegalArgumentException("Hotel is not operational");
        }
        if (!monolithClient.isHotelTrusted(hotelId)) {
            throw new IllegalArgumentException("Hotel is not trusted based on reviews");
        }
        if (monolithClient.isHotelFullyBooked(hotelId)) {
            throw new IllegalArgumentException("Hotel is fully booked");
        }

        // 3. Определение базовой цены
        String status = monolithClient.getUserStatus(userId);
        boolean isVip = "VIP".equalsIgnoreCase(status);
        double basePrice = isVip ? 80.0 : 100.0;

        // 4. Применение промокода
        double discount = 0.0;
        if (promoCode != null && !promoCode.isBlank()) {
            PromoCodeDto promo = monolithClient.validatePromoCode(promoCode, userId);
            if (promo != null) {
                discount = promo.getDiscount();
            }
        }

        // 5. Расчёт финальной цены
        double finalPrice = basePrice - discount;

        // 6. Сохранение
        Booking booking = new Booking();
        booking.setUserId(userId);
        booking.setHotelId(hotelId);
        booking.setPromoCode(promoCode);
        booking.setDiscountPercent(discount);
        booking.setPrice(finalPrice);
        booking.setCreatedAt(Instant.now());

        Booking saved = bookingRepository.save(booking);

        // Публикация события
        bookingEventPublisher.publishBookingCreated(new BookingCreatedEvent(
                saved.getId().toString(),
                saved.getUserId(),
                saved.getHotelId(),
                saved.getPromoCode(),
                saved.getDiscountPercent(),
                saved.getPrice(),
                saved.getCreatedAt()
        ));

        // 7. Формирование ответа
        return BookingResponse.newBuilder()
                .setId(saved.getId().toString())
                .setUserId(saved.getUserId())
                .setHotelId(saved.getHotelId())
                .setPromoCode(saved.getPromoCode() != null ? saved.getPromoCode() : "")
                .setDiscountPercent(saved.getDiscountPercent())
                .setPrice(saved.getPrice())
                .setCreatedAt(saved.getCreatedAt().toString())
                .build();
    }

    @Override
    public BookingListResponse listBookings(String userId) {
        List<com.hotelio.proto.booking.BookingResponse> bookings = bookingRepository.findByUserId(userId)
                .stream()
                .map(b -> BookingResponse.newBuilder()
                        .setId(b.getId().toString())
                        .setUserId(b.getUserId())
                        .setHotelId(b.getHotelId())
                        .setPromoCode(b.getPromoCode() != null ? b.getPromoCode() : "")
                        .setDiscountPercent(b.getDiscountPercent())
                        .setPrice(b.getPrice())
                        .setCreatedAt(b.getCreatedAt().toString())
                        .build())
                .collect(Collectors.toList());

        return BookingListResponse.newBuilder()
                .addAllBookings(bookings)
                .build();
    }
}
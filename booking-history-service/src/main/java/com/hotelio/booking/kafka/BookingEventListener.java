package com.hotelio.booking.kafka;

import com.hotelio.booking.event.BookingCreatedEvent;
import com.hotelio.booking.service.StatisticsAggregationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class BookingEventListener {

    private static final Logger log = LoggerFactory.getLogger(BookingEventListener.class);

    private final StatisticsAggregationService aggregationService;

    public BookingEventListener(StatisticsAggregationService aggregationService) {
        this.aggregationService = aggregationService;
    }

    @KafkaListener(topics = "booking.created", groupId = "booking-history-group")
    public void handleBookingCreated(BookingCreatedEvent event) {
        try {
            log.info("Received booking event: id={}, user={}, hotel={}, price={}",
                    event.getBookingId(), event.getUserId(), event.getHotelId(), event.getPrice());

            aggregationService.updateStatistics(event);

            log.debug("Statistics updated for booking {}", event.getBookingId());
        } catch (Exception e) {
            log.error("Failed to process booking event: {}", event.getBookingId(), e);
            // В учебном проекте — логируем и продолжаем.
            // В продакшене — можно отправить в DLQ.
            throw e; // чтобы Kafka не подтверждал offset при ошибке
        }
    }
}
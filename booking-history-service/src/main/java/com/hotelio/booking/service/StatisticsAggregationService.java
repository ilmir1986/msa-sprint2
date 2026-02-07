package com.hotelio.booking.service;

import com.hotelio.booking.event.BookingCreatedEvent;

public interface StatisticsAggregationService {
    void updateStatistics(BookingCreatedEvent event);
}
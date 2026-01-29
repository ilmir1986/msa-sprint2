package com.hotelio.booking.service;

import com.hotelio.booking.entity.DailyStats;
import com.hotelio.booking.entity.HotelStats;
import com.hotelio.booking.entity.UserStats;
import com.hotelio.booking.event.BookingCreatedEvent;
import com.hotelio.booking.repository.DailyStatsRepository;
import com.hotelio.booking.repository.HotelStatsRepository;
import com.hotelio.booking.repository.UserStatsRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneOffset;

@Service
public class StatisticsAggregationServiceImpl implements StatisticsAggregationService {

    private final UserStatsRepository userStatsRepository;
    private final HotelStatsRepository hotelStatsRepository;
    private final DailyStatsRepository dailyStatsRepository;

    public StatisticsAggregationServiceImpl(
            UserStatsRepository userStatsRepository,
            HotelStatsRepository hotelStatsRepository,
            DailyStatsRepository dailyStatsRepository
    ) {
        this.userStatsRepository = userStatsRepository;
        this.hotelStatsRepository = hotelStatsRepository;
        this.dailyStatsRepository = dailyStatsRepository;
    }

    @Override
    @Transactional
    public void updateStatistics(BookingCreatedEvent event) {
        // 1. Обновление статистики по пользователю
        UserStats userStats = userStatsRepository.findByUserId(event.getUserId())
                .orElseGet(() -> {
                    UserStats newUser = new UserStats();
                    newUser.setUserId(event.getUserId());
                    return newUser;
                });
        userStats.setTotalBookings(userStats.getTotalBookings() + 1);
        userStats.setTotalSpent(userStats.getTotalSpent() + event.getPrice());
        userStatsRepository.save(userStats);

        // 2. Обновление статистики по отелю
        HotelStats hotelStats = hotelStatsRepository.findByHotelId(event.getHotelId())
                .orElseGet(() -> {
                    HotelStats newHotel = new HotelStats();
                    newHotel.setHotelId(event.getHotelId());
                    return newHotel;
                });
        hotelStats.setBookingCount(hotelStats.getBookingCount() + 1);
        hotelStats.setTotalRevenue(hotelStats.getTotalRevenue() + event.getPrice());
        hotelStatsRepository.save(hotelStats);

        // 3. Обновление дневной статистики
        LocalDate eventDate = event.getCreatedAt().atZone(ZoneOffset.UTC).toLocalDate();
        DailyStats dailyStats = dailyStatsRepository.findByDate(eventDate)
                .orElseGet(() -> {
                    DailyStats newDaily = new DailyStats();
                    newDaily.setDate(eventDate);
                    return newDaily;
                });
        dailyStats.setBookingCount(dailyStats.getBookingCount() + 1);
        dailyStats.setTotalRevenue(dailyStats.getTotalRevenue() + event.getPrice());
        dailyStatsRepository.save(dailyStats);
    }
}
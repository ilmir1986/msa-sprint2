package com.hotelio.booking.repository;

import com.hotelio.booking.entity.HotelStats;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface HotelStatsRepository extends JpaRepository<HotelStats, Long> {
    Optional<HotelStats> findByHotelId(String hotelId);
}
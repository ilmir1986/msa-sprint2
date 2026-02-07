package com.hotelio.booking.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "hotel_stats", indexes = @Index(columnList = "hotelId"))
public class HotelStats {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String hotelId;

    @Column(nullable = false)
    private long bookingCount = 0;

    @Column(nullable = false)
    private double totalRevenue = 0.0;

    // avgPrice = totalRevenue / bookingCount (вычисляется на лету или хранится отдельно)

    // getters / setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getHotelId() { return hotelId; }
    public void setHotelId(String hotelId) { this.hotelId = hotelId; }

    public long getBookingCount() { return bookingCount; }
    public void setBookingCount(long bookingCount) { this.bookingCount = bookingCount; }

    public double getTotalRevenue() { return totalRevenue; }
    public void setTotalRevenue(double totalRevenue) { this.totalRevenue = totalRevenue; }
}
package com.hotelio.booking.client;

import com.hotelio.booking.dto.PromoCodeDto;
import com.hotelio.booking.dto.UserStatusResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

@Component
public class MonolithClient {

    private final RestTemplate restTemplate;
    private final String baseUrl;

    public MonolithClient(RestTemplate restTemplate, @Value("${monolith.base-url}") String baseUrl) {
        this.restTemplate = restTemplate;
        this.baseUrl = baseUrl;
    }

    // --- User ---
    public boolean isUserActive(String userId) {
        return restTemplate.getForObject(baseUrl + "/api/users/" + userId + "/active", Boolean.class);
    }

    public boolean isUserBlacklisted(String userId) {
        return restTemplate.getForObject(baseUrl + "/api/users/" + userId + "/blacklisted", Boolean.class);
    }

    public String getUserStatus(String userId) {
        try {
            UserStatusResponse response = restTemplate.getForObject(
                    baseUrl + "/api/users/" + userId + "/status",
                    UserStatusResponse.class
            );
            return response != null ? response.getStatus() : null;
        } catch (RestClientException e) {
            return null; // пользователь не найден
        }
    }

    // --- Hotel ---
    public boolean isHotelOperational(String hotelId) {
        return restTemplate.getForObject(baseUrl + "/api/hotels/" + hotelId + "/operational", Boolean.class);
    }

    public boolean isHotelFullyBooked(String hotelId) {
        return restTemplate.getForObject(baseUrl + "/api/hotels/" + hotelId + "/fully-booked", Boolean.class);
    }

    // --- Review ---
    public boolean isHotelTrusted(String hotelId) {
        return restTemplate.getForObject(baseUrl + "/api/reviews/hotel/" + hotelId + "/trusted", Boolean.class);
    }

    // --- Promo ---
    public PromoCodeDto validatePromoCode(String promoCode, String userId) {
        try {
            return restTemplate.postForObject(
                    baseUrl + "/api/promos/validate?code={code}&userId={userId}",
                    null,
                    PromoCodeDto.class,
                    promoCode, userId
            );
        } catch (RestClientException e) {
            return null; // invalid promo
        }
    }
}
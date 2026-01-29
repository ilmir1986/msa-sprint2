package com.hotelio.booking.grpc;

import com.hotelio.booking.service.BookingOrchestrator;
import com.hotelio.proto.booking.*;
import io.grpc.stub.StreamObserver;
import net.devh.boot.grpc.server.service.GrpcService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@GrpcService
public class BookingServiceGrpcImpl extends BookingServiceGrpc.BookingServiceImplBase {

    private static final Logger log = LoggerFactory.getLogger(BookingServiceGrpcImpl.class);

    private final BookingOrchestrator bookingOrchestrator;

    public BookingServiceGrpcImpl(BookingOrchestrator bookingOrchestrator) {
        this.bookingOrchestrator = bookingOrchestrator;
    }

    @Override
    public void createBooking(BookingRequest request, StreamObserver<BookingResponse> responseObserver) {
        try {
            log.info("gRPC: createBooking called for user={}, hotel={}", request.getUserId(), request.getHotelId());

            if (request.getUserId().isBlank() || request.getHotelId().isBlank()) {
                responseObserver.onError(
                        io.grpc.Status.INVALID_ARGUMENT
                                .withDescription("userId and hotelId are required")
                                .asRuntimeException()
                );
                return;
            }

            BookingResponse response = bookingOrchestrator.createBooking(
                    request.getUserId(),
                    request.getHotelId(),
                    request.getPromoCode().isBlank() ? null : request.getPromoCode()
            );

            responseObserver.onNext(response);
            responseObserver.onCompleted();

        } catch (IllegalArgumentException e) {
            log.warn("Validation failed: {}", e.getMessage());
            responseObserver.onError(
                    io.grpc.Status.INVALID_ARGUMENT
                            .withDescription(e.getMessage())
                            .asRuntimeException()
            );
        } catch (Exception e) {
            log.error("Unexpected error during booking creation", e);
            responseObserver.onError(
                    io.grpc.Status.INTERNAL
                            .withDescription("Internal server error")
                            .asRuntimeException()
            );
        }
    }

    @Override
    public void listBookings(BookingListRequest request, StreamObserver<BookingListResponse> responseObserver) {
        try {
            log.info("gRPC: listBookings called for user={}", request.getUserId());

            if (request.getUserId().isBlank()) {
                responseObserver.onError(
                        io.grpc.Status.INVALID_ARGUMENT
                                .withDescription("userId is required")
                                .asRuntimeException()
                );
                return;
            }

            BookingListResponse response = bookingOrchestrator.listBookings(request.getUserId());
            responseObserver.onNext(response);
            responseObserver.onCompleted();

        } catch (Exception e) {
            log.error("Error listing bookings", e);
            responseObserver.onError(
                    io.grpc.Status.INTERNAL
                            .withDescription("Failed to list bookings")
                            .asRuntimeException()
            );
        }
    }
}
package vn.datlich.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.datlich.entity.Booking;
import vn.datlich.entity.BookingStatus;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    boolean existsByServiceId(Long serviceId);

    long countByShopId(Long shopId);

    boolean existsByBookingCode(String bookingCode);

    List<Booking> findByCustomerPhoneInOrderByStartsAtDesc(Collection<String> customerPhones);

    Optional<Booking> findByIdAndShopId(Long id, Long shopId);

    @Query("""
        SELECT b FROM Booking b
        WHERE b.shop.id = :shopId
          AND b.startsAt >= :from
          AND b.startsAt < :to
          AND (:status IS NULL OR b.status = :status)
        ORDER BY b.startsAt ASC
    """)
    List<Booking> findOwnerBookings(
        @Param("shopId") Long shopId,
        @Param("from") Instant from,
        @Param("to") Instant to,
        @Param("status") BookingStatus status
    );

    @Query("""
        SELECT b FROM Booking b
        WHERE b.shop.id = :shopId
          AND b.status IN :activeStatuses
          AND b.startsAt < :rangeEnd
          AND b.endsAt > :rangeStart
        ORDER BY b.startsAt ASC
    """)
    List<Booking> findActiveOverlapping(
        @Param("shopId") Long shopId,
        @Param("rangeStart") Instant rangeStart,
        @Param("rangeEnd") Instant rangeEnd,
        @Param("activeStatuses") Collection<BookingStatus> activeStatuses
    );

    @Query("""
        SELECT COUNT(b) FROM Booking b
        WHERE b.shop.id = :shopId
          AND b.status = :status
          AND b.startsAt >= :from
          AND b.startsAt < :to
    """)
    long countByShopAndStatusInRange(
        @Param("shopId") Long shopId,
        @Param("status") BookingStatus status,
        @Param("from") Instant from,
        @Param("to") Instant to
    );

    @Query("""
        SELECT COUNT(b) FROM Booking b
        WHERE b.shop.id = :shopId
          AND b.startsAt >= :from
          AND b.startsAt < :to
    """)
    long countByShopInRange(
        @Param("shopId") Long shopId,
        @Param("from") Instant from,
        @Param("to") Instant to
    );

    @Query("""
        SELECT COUNT(b) FROM Booking b
        WHERE b.shop.id = :shopId
          AND b.status = :status
    """)
    long countByShopAndStatus(@Param("shopId") Long shopId, @Param("status") BookingStatus status);

    @Query("""
        SELECT COALESCE(SUM(b.servicePriceSnapshot), 0) FROM Booking b
        WHERE b.shop.id = :shopId
          AND b.status IN :statuses
          AND b.startsAt >= :from
          AND b.startsAt < :to
    """)
    long sumRevenueByShopAndStatusesInRange(
        @Param("shopId") Long shopId,
        @Param("statuses") Collection<BookingStatus> statuses,
        @Param("from") Instant from,
        @Param("to") Instant to
    );
}

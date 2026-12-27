package vn.datlich.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.datlich.entity.BusinessHour;
import java.util.List;
import java.util.Optional;

public interface BusinessHourRepository extends JpaRepository<BusinessHour, Long> {
    List<BusinessHour> findByShopIdOrderByDayOfWeekAsc(Long shopId);
    Optional<BusinessHour> findByShopIdAndDayOfWeek(Long shopId, Short dayOfWeek);
}

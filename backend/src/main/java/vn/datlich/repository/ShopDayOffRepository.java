package vn.datlich.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.datlich.entity.ShopDayOff;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ShopDayOffRepository extends JpaRepository<ShopDayOff, Long> {
    List<ShopDayOff> findByShopIdAndOffDateGreaterThanEqualOrderByOffDateAsc(Long shopId, LocalDate fromDate);
    boolean existsByShopIdAndOffDate(Long shopId, LocalDate offDate);
    Optional<ShopDayOff> findByIdAndShopId(Long id, Long shopId);
}

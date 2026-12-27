package vn.datlich.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.datlich.entity.ServiceItem;
import java.util.List;
import java.util.Optional;

public interface ServiceRepository extends JpaRepository<ServiceItem, Long> {
    List<ServiceItem> findByShopIdOrderByActiveDescNameAsc(Long shopId);
    List<ServiceItem> findByShopIdAndActiveTrueOrderByNameAsc(Long shopId);
    Optional<ServiceItem> findByIdAndShopId(Long id, Long shopId);
    Optional<ServiceItem> findByIdAndShopIdAndActiveTrue(Long id, Long shopId);
    long countByShopId(Long shopId);
}

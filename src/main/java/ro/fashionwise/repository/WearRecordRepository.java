package ro.fashionwise.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import ro.fashionwise.model.WearRecord;

public interface WearRecordRepository extends JpaRepository<WearRecord, Long> {
	List<WearRecord> findByClothingItemIdOrderByWornDateDesc(Long clothingItemId);
	long countByClothingItemId(Long clothingItemId);
}

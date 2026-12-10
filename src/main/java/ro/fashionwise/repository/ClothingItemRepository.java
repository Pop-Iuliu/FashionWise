package ro.fashionwise.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import ro.fashionwise.model.ClothingItem;

public interface ClothingItemRepository extends JpaRepository<ClothingItem, Long> {
	List<ClothingItem> findByUserId(Long userId);
	List<ClothingItem> findByUserIdAndCategoryIgnoreCase(Long userId, String category);
}

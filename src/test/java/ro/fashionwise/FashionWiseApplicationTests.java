package ro.fashionwise;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import ro.fashionwise.model.ClothingItem;
import ro.fashionwise.model.Purchase;
import ro.fashionwise.model.User;
import ro.fashionwise.model.WearRecord;
import ro.fashionwise.repository.ClothingItemRepository;
import ro.fashionwise.repository.UserRepository;

@SpringBootTest
@AutoConfigureMockMvc
class FashionWiseApplicationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private ClothingItemRepository clothingItemRepository;

	@Test
	void homePageRenders() throws Exception {
		mockMvc.perform(get("/"))
			.andExpect(status().isOk())
			.andExpect(view().name("index"));
	}

	@Test
	@Transactional
	void savesClothingItemAndCalculatesCostPerWear() {
		// email unic — utilizatorul implicit (elena@fashionwise.ro) este creat și comis
		// de CurrentUserService, deci testul nu trebuie să intre în coliziune cu el
		User user = userRepository.save(new User("Elena Test", "elena-test@fashionwise.ro"));

		ClothingItem item = new ClothingItem();
		item.setName("Blugi clasici");
		item.setCategory("Pantaloni");
		item.setColor("Albastru");
		item.setStyle("Casual");
		item.setUser(user);
		item.setPurchase(new Purchase(new BigDecimal("250.00"), LocalDate.now(), "Zara"));
		item.getWearRecords().add(new WearRecord(LocalDate.now(), item));
		item.getWearRecords().add(new WearRecord(LocalDate.now().minusDays(2), item));

		ClothingItem saved = clothingItemRepository.saveAndFlush(item);

		assertThat(saved.getId()).isNotNull();
		assertThat(saved.getWearCount()).isEqualTo(2);
		assertThat(saved.getCostPerWear()).isEqualByComparingTo("125.00");
	}
}

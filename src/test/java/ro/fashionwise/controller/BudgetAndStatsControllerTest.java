package ro.fashionwise.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import ro.fashionwise.model.Budget;
import ro.fashionwise.model.User;
import ro.fashionwise.repository.BudgetRepository;
import ro.fashionwise.service.CurrentUserService;

/**
 * Teste MockMvc pentru {@link BudgetController} și {@link StatisticsController}.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class BudgetAndStatsControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private BudgetRepository budgetRepository;

	@Autowired
	private CurrentUserService currentUserService;

	private User user;

	@BeforeEach
	void setUp() {
		user = currentUserService.getCurrentUser();
	}

	@Test
	void budgetPageRenders() throws Exception {
		mockMvc.perform(get("/budget"))
			.andExpect(status().isOk())
			.andExpect(view().name("budget/index"))
			.andExpect(model().attributeExists("summary", "budgetForm", "periodLabel", "monthNames"));
	}

	@Test
	void saveBudgetPersistsAndRedirects() throws Exception {
		mockMvc.perform(post("/budget")
				.param("year", "2026")
				.param("month", "11")
				.param("amountLimit", "500"))
			.andExpect(status().is3xxRedirection())
			.andExpect(redirectedUrl("/budget?year=2026&month=11"));

		assertThat(budgetRepository.findByUserIdAndYearAndMonth(user.getId(), 2026, 11))
			.map(Budget::getAmountLimit)
			.hasValueSatisfying(value -> assertThat(value).isEqualByComparingTo("500"));
	}

	@Test
	void saveBudgetRejectsNegativeLimit() throws Exception {
		mockMvc.perform(post("/budget")
				.param("year", "2026")
				.param("month", "11")
				.param("amountLimit", "-10"))
			.andExpect(status().isOk())
			.andExpect(view().name("budget/index"))
			.andExpect(model().attributeHasFieldErrors("budgetForm", "amountLimit"));
	}

	@Test
	void statsPageRendersForRequestedYear() throws Exception {
		mockMvc.perform(get("/stats").param("year", "2026"))
			.andExpect(status().isOk())
			.andExpect(view().name("stats/index"))
			.andExpect(model().attribute("year", 2026))
			.andExpect(model().attributeExists("monthlyBreakdown", "categoryBreakdown",
				"mostCostEffective", "leastUsed", "maxMonthly", "monthNames"));
	}
}

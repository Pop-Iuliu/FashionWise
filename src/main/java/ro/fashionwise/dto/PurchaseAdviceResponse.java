package ro.fashionwise.dto;

import java.math.BigDecimal;

/**
 * Răspunsul consultantului AI (sau al regulilor de fallback) pentru o achiziție vizată.
 *
 * @param verdict                  recomandarea scurtă: {@code RECOMANDAT}, {@code ANALIZEAZĂ}
 *                                 sau {@code EVITĂ}
 * @param explanation              explicația completă (de la AI sau din regulile locale)
 * @param monthlyBudgetRemaining   bugetul rămas în luna curentă; {@code null} dacă utilizatorul
 *                                 nu are buget setat
 * @param estimatedPrice           prețul estimat al achiziției evaluate
 * @param itemsInSameCategory      câte articole din aceeași categorie are deja în garderobă
 * @param rarelyWornInSameCategory câte dintre articolele din aceeași categorie sunt rar purtate
 * @param source                   sursa răspunsului: {@code gemini} sau {@code fallback}
 */
public record PurchaseAdviceResponse(
	String verdict,
	String explanation,
	BigDecimal monthlyBudgetRemaining,
	BigDecimal estimatedPrice,
	long itemsInSameCategory,
	long rarelyWornInSameCategory,
	String source
) {
}

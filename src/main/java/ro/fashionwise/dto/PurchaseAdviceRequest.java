package ro.fashionwise.dto;

import java.math.BigDecimal;

/**
 * Cererea de consultanță „merită să cumpăr?”: articolul pe care utilizatorul
 * vrea să îl achiziționeze, cu prețul estimat.
 *
 * @param name           denumirea articolului vizat
 * @param category       categoria (ex. Pantaloni)
 * @param estimatedPrice prețul estimat, în RON
 * @param color          culoarea (poate fi {@code null})
 * @param style          stilul (poate fi {@code null})
 * @param notes          notițe libere (pot fi {@code null})
 */
public record PurchaseAdviceRequest(
	String name,
	String category,
	BigDecimal estimatedPrice,
	String color,
	String style,
	String notes
) {
}

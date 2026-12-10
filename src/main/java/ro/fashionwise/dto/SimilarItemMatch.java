package ro.fashionwise.dto;

import java.util.List;
import ro.fashionwise.model.ClothingItem;

/**
 * O potrivire între articolul analizat (din poză) și un articol existent în garderobă.
 *
 * @param item              articolul existent
 * @param similarityScore   scorul de similaritate 0-100
 * @param matchedAttributes atributele care s-au potrivit (ex. „categorie”, „culoare”)
 */
public record SimilarItemMatch(
	ClothingItem item,
	int similarityScore,
	List<String> matchedAttributes
) {
}

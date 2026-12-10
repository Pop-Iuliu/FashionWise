package ro.fashionwise.dto;

import java.time.LocalDate;

/**
 * Obiect de legare pentru formularul de înregistrare a unei purtări pe pagina de detaliu
 * a unui articol vestimentar.
 *
 * <p>Data este opțională: dacă utilizatorul o lasă goală, se folosește data curentă.
 * Validarea „data nu poate fi în viitor” se face în {@code WearRecordService}, pentru ca
 * mesajul de eroare să poată fi afișat ca flash message după redirect.</p>
 */
public class WearRecordForm {

	/**
	 * Data purtării; {@code null} înseamnă „azi”.
	 */
	private LocalDate date;

	/**
	 * Notițe libere despre purtare (ex. „nuntă”, „ședință foto”).
	 */
	private String notes;

	/**
	 * Constructor gol necesar pentru legarea formularelor Spring MVC.
	 */
	public WearRecordForm() {
	}

	/**
	 * Creează un formular de purtare.
	 *
	 * @param date  data purtării ({@code null} = azi)
	 * @param notes notițe libere
	 */
	public WearRecordForm(LocalDate date, String notes) {
		this.date = date;
		this.notes = notes;
	}

	public LocalDate getDate() {
		return date;
	}

	public void setDate(LocalDate date) {
		this.date = date;
	}

	public String getNotes() {
		return notes;
	}

	public void setNotes(String notes) {
		this.notes = notes;
	}
}

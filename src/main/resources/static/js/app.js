/**
 * FashionWise — script comun al interfeței.
 * Confirmarea ștergerii se face prin atributul `data-item-name` de pe formular,
 * evitând injectarea de string-uri directe în atribute de evenimente (restricție Thymeleaf 3.1+).
 */
document.addEventListener('submit', (event) => {
	const form = event.target;
	if (form.matches('form.confirm-delete')) {
		const name = form.dataset.itemName || 'acest articol';
		if (!window.confirm('Ștergi articolul „' + name + '"?')) {
			event.preventDefault();
		}
	}
});

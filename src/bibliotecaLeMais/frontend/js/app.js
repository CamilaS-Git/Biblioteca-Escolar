/* Camada visual pronta para substituir dados locais por endpoints Java. */
const all = (selector) => document.querySelectorAll(selector);
const one = (selector) => document.querySelector(selector);

function showPage(id) {
  all('.page').forEach((page) => page.classList.toggle('is-active', page.id === id));
  window.scrollTo({ top: 0, behavior: 'smooth' });
}

function closeModals() {
  all('.modal').forEach((modal) => modal.classList.remove('is-open'));
}

function openModal(id) {
  closeModals();
  one(`#${id}`).classList.add('is-open');
}

document.addEventListener('click', (event) => {
  const button = event.target.closest('button');
  if (!button) return;
  if (button.dataset.page) showPage(button.dataset.page);
  if (button.dataset.close !== undefined) closeModals();
  if (button.dataset.modal) openModal(button.dataset.modal);
  if (button.id === 'confirm-rental') openModal('success');
});

document.addEventListener('submit', (event) => {
  if (!event.target.dataset.go) return;
  event.preventDefault();
  showPage(event.target.dataset.go);
});

all('.modal').forEach((modal) => modal.addEventListener('click', (event) => {
  if (event.target === modal) closeModals();
}));

const footerMarkup = `
  <div class="site-footer">
    <div class="footer-grid">
      <section class="footer-col"><h3>Institucional</h3><a href="#">Quem somos?</a><a href="#">Trabalhe Conosco</a></section>
      <section class="footer-col"><h3>Precisa de ajuda?</h3><a href="#">Termos de Uso e Navegação</a><a href="#">Fale com o DPO/LGPD</a><a href="#">Aviso sobre cookies</a></section>
      <section class="footer-col"><h3>UNIDADE</h3><p>Eng. Eusébio Stevaux, 823<br>Santo Amaro, São Paulo - SP,<br>04696-000</p></section>
      <section class="footer-col"><h3>HORÁRIO DE ATENDIMENTO</h3><p>De segunda a sexta das 9h às 17h<br>(Exceto feriados)</p><h3>ATENDIMENTO TELEFÔNICO</h3><p>4002-8922<br>(11) 98298-4263</p></section>
    </div>
    <div class="footer-bottom"><img class="footer-social" src="assets/redes_sociais.png" alt="Redes sociais"><img class="footer-logo" src="assets/logo_completa.png" alt="Lê+"><small class="footer-copy">Copyright© 2026 Lê+<br>Todos os direitos reservados</small></div>
  </div>`;

all('footer').forEach((footer) => { footer.innerHTML = footerMarkup; });
all('.profile span').forEach((profileText) => { profileText.innerHTML = 'Olá,<br>User!'; });

const filterGroups = [
  ['Faixa etária', 'age', ['Infantil', 'Jovem', 'Adulto']],
  ['Gêneros', 'genre', ['Romance', 'Suspense', 'Terror', 'Aventura', 'Turismo', 'Drama']],
  ['Tipo', 'type', ['Acadêmico', 'Profissional', 'Religioso']],
  ['Ano', 'year', ['Anos 1970', 'Anos 2000', 'Anos 2010', 'Anos 2020']],
];
const selectedFilters = {};

all('.book').forEach((book) => {
  Object.assign(book.dataset, { age: 'Adulto', genre: 'Turismo', type: 'Acadêmico', year: 'Anos 1970' });
  if (!book.classList.contains('unavailable')) {
    book.insertAdjacentHTML('afterbegin', '<div class="book-tags"><span>Livro</span><span>Turismo</span></div>');
  }
});

const filterSections = all('.filters section');
filterGroups.forEach(([title, group, values], index) => {
  const section = filterSections[index];
  if (!section) return;
  section.innerHTML = `<b>${title}</b>${values.map((value) => `<button class="filter-option" data-group="${group}" data-value="${value}" aria-pressed="false">${value}</button>`).join('')}`;
});

function applyFilters() {
  all('.book').forEach((book) => {
    const visible = Object.entries(selectedFilters).every(([group, value]) => !value || book.dataset[group] === value);
    book.classList.toggle('is-filtered-out', !visible);
  });
}

all('.filter-option').forEach((option) => option.addEventListener('click', () => {
  const { group, value } = option.dataset;
  selectedFilters[group] = selectedFilters[group] === value ? '' : value;
  all(`.filter-option[data-group="${group}"]`).forEach((item) => {
    const active = item.dataset.value === selectedFilters[group];
    item.classList.toggle('is-selected', active);
    item.setAttribute('aria-pressed', String(active));
  });
  applyFilters();
}));

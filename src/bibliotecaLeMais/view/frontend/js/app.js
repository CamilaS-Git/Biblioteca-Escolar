/*
 * Comportamentos apenas da interface: navegação entre páginas, filtros e modais.
 * Nenhum endpoint ou arquivo do backend é chamado ou alterado aqui.
 */
const all = (selector, root = document) => Array.from(root.querySelectorAll(selector));
const one = (selector, root = document) => root.querySelector(selector);

let pendingBook = 'Ukraine';
let cart = ['Ukraine', 'Soul Eater Vol. 02'];
let toastTimer;
const selectedFilters = { age: '', genre: '', type: '', year: '' };
let activeKind = '';

function showPage(id) {
  const target = document.getElementById(id);
  if (!target) return;
  all('.page').forEach((page) => page.classList.toggle('is-active', page === target));
  closeModals();
  window.scrollTo({ top: 0, behavior: 'smooth' });
}

function closeModals() {
  all('.modal').forEach((modal) => modal.classList.remove('is-open'));
  document.body.classList.remove('modal-open');
}

function openModal(id) {
  const modal = document.getElementById(id);
  if (!modal) return;
  closeModals();
  modal.classList.add('is-open');
  document.body.classList.add('modal-open');
  const firstControl = one('button:not(.close)', modal);
  if (firstControl) firstControl.focus({ preventScroll: true });
}

function notify(message) {
  const toast = one('.toast');
  if (!toast) return;
  toast.textContent = message;
  toast.classList.add('is-visible');
  window.clearTimeout(toastTimer);
  toastTimer = window.setTimeout(() => toast.classList.remove('is-visible'), 2800);
}

function renderCart() {
  all('.cart-count').forEach((badge) => { badge.textContent = String(cart.length); });
  const container = one('.cart-items');
  if (!container) return;
  if (cart.length === 0) {
    container.innerHTML = '<p class="empty-cart">Nenhum livro selecionado.</p>';
    return;
  }
  container.innerHTML = cart.map((title, index) => `
    <article class="cart-row">
      <img class="tiny-cover" src="assets/livro_ukraine_exemplo.png" alt="Capa ilustrativa">
      <span><b>${escapeHtml(title)}</b><br><small>Selecionado para aluguel</small></span>
      <button type="button" data-remove-cart="${index}" aria-label="Remover ${escapeHtml(title)}">Remover</button>
    </article>`).join('');
}

function escapeHtml(value) {
  return String(value).replace(/[&<>"']/g, (character) => ({
    '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;',
  }[character]));
}

function addPendingBookToCart() {
  if (cart.length >= 3) {
    notify('Você pode selecionar no máximo 3 livros por vez.');
    return false;
  }
  cart.push(pendingBook);
  renderCart();
  return true;
}

function applyFilters() {
  const query = (one('#catalogo .search input')?.value || '').trim().toLocaleLowerCase('pt-BR');
  all('#catalogo .book').forEach((book) => {
    const matchesFilters = Object.entries(selectedFilters).every(([group, value]) => !value || book.dataset[group] === value);
    const matchesKind = !activeKind || book.dataset.kind === activeKind;
    const searchable = `${book.dataset.title || ''} ${book.dataset.author || ''}`.toLocaleLowerCase('pt-BR');
    const matchesSearch = !query || searchable.includes(query);
    book.classList.toggle('is-filtered-out', !(matchesFilters && matchesKind && matchesSearch));
  });
}

const filterGroups = [
  ['age', ['Infantil', 'Juvenil', 'Adulto']],
  ['genre', ['Romance', 'Fantasia', 'Terror', 'Suspense', 'Ficção', 'Aventura', 'Drama', 'Poesia', 'Turismo']],
  ['type', ['Acadêmico', 'Profissional', 'Religioso']],
  ['year', ['Anos 30 a anterior', 'Anos 40 e 50', 'Anos 60 e 70', 'Anos 80 e 90', 'Anos 2000', '2010 a diante']],
];

filterGroups.forEach(([group, values]) => {
  const section = one(`[data-filter-group="${group}"]`);
  if (!section) return;
  section.innerHTML = values.map((value) => `
    <button type="button" class="filter-option" data-group="${group}" data-value="${value}" aria-pressed="false">${value}</button>`).join('');
});

const footerMarkup = `
  <div class="site-footer">
    <div class="footer-grid">
      <section class="footer-col">
        <h3>Institucional</h3>
        <a href="#" data-static-link>Quem somos?</a>
        <a href="#" data-static-link>Trabalhe Conosco</a>
        <p>Acompanhe nossas redes sociais</p>
      </section>
      <section class="footer-col">
        <h3>Precisa de ajuda?</h3>
        <a href="#" data-static-link>Termos de Uso e Navegação</a>
        <a href="#" data-static-link>Fale com o DPO/LGPD</a>
        <a href="#" data-static-link>Aviso sobre cookies</a>
      </section>
      <section class="footer-col">
        <h3>UNIDADE</h3>
        <p>Eng. Eusébio Stevaux, 823<br>Santo Amaro, São Paulo - SP,<br>04696-000</p>
      </section>
      <section class="footer-col">
        <h3>HORÁRIO DE ATENDIMENTO</h3>
        <p>De segunda a sexta das 9h às 17h<br>(Exceto feriados)</p>
        <h3>ATENDIMENTO TELEFÔNICO</h3>
        <p>4002-8922<br>(11) 98298-4263</p>
      </section>
    </div>
    <div class="footer-bottom">
      <img class="footer-social" src="assets/redes_sociais.png" alt="Instagram, TikTok e YouTube">
      <img class="footer-logo" src="assets/logo_completa.png" alt="Lê+">
      <small class="footer-copy">Copyright© 2026 Lê+<br>Todos os direitos reservados</small>
    </div>
  </div>`;

all('footer').forEach((footer) => { footer.innerHTML = footerMarkup; });
renderCart();

// Navegação, modais e ações da interface.
document.addEventListener('click', (event) => {
  const button = event.target.closest('button');
  if (!button) return;

  if (button.dataset.page) {
    showPage(button.dataset.page);
    return;
  }

  if (button.dataset.close !== undefined) {
    closeModals();
    return;
  }

  if (button.dataset.removeCart !== undefined) {
    cart.splice(Number(button.dataset.removeCart), 1);
    renderCart();
    return;
  }

  if (button.dataset.rent) {
    pendingBook = button.dataset.rent;
    openModal('confirm');
    return;
  }

  if (button.id === 'confirm-rental') {
    if (addPendingBookToCart()) openModal('success');
    return;
  }

  if (button.dataset.modal) {
    openModal(button.dataset.modal);
    return;
  }

  if (button.classList.contains('password-toggle')) {
    const input = button.parentElement.querySelector('input');
    if (!input) return;
    const show = input.type === 'password';
    input.type = show ? 'text' : 'password';
    button.setAttribute('aria-pressed', String(show));
    button.setAttribute('aria-label', show ? 'Ocultar senha' : 'Mostrar senha');
    button.textContent = show ? '◎' : '◉';
    return;
  }

  if (button.classList.contains('filter-option')) {
    const { group, value } = button.dataset;
    selectedFilters[group] = selectedFilters[group] === value ? '' : value;
    all(`.filter-option[data-group="${group}"]`).forEach((option) => {
      const isSelected = option.dataset.value === selectedFilters[group];
      option.classList.toggle('is-selected', isSelected);
      option.setAttribute('aria-pressed', String(isSelected));
    });
    applyFilters();
    return;
  }

  if (button.dataset.kind) {
    activeKind = activeKind === button.dataset.kind ? '' : button.dataset.kind;
    all('.category-nav button').forEach((item) => item.classList.toggle('is-current', item.dataset.kind === activeKind));
    applyFilters();
    return;
  }

  if (button.classList.contains('star')) {
    const isFavorite = button.getAttribute('aria-pressed') !== 'true';
    button.setAttribute('aria-pressed', String(isFavorite));
    button.textContent = isFavorite ? '★' : '☆';
    button.setAttribute('aria-label', isFavorite ? 'Remover dos favoritos' : 'Adicionar aos favoritos');
    return;
  }

  if (button.classList.contains('save')) {
    notify('Alterações exibidas nesta sessão.');
    return;
  }

  if (button.classList.contains('extend-button')) {
    notify('Solicitação de extensão disponível para integração.');
    return;
  }

  if (button.matches('.admin-row button')) {
    notify('Ação demonstrativa do painel.');
    return;
  }

  if (button.classList.contains('load-more')) {
    notify('Todos os itens demonstrativos já estão exibidos.');
  }
});

// A busca funciona independentemente da página em que o cabeçalho aparece.
document.addEventListener('input', (event) => {
  if (event.target.matches('#catalogo .search input')) applyFilters();
  if (event.target.matches('#return-search')) {
    const query = event.target.value.trim().toLocaleLowerCase('pt-BR');
    all('.admin-card .admin-row').forEach((row) => {
      row.hidden = !row.textContent.toLocaleLowerCase('pt-BR').includes(query);
    });
  }
});

// Mantém o fluxo de navegação original da demonstração, sem enviar dados ao servidor.
document.addEventListener('submit', (event) => {
  const form = event.target.closest('form[data-go]');
  if (!form) return;
  event.preventDefault();
  const password = one('[name="senha"]', form);
  const confirmation = one('[name="confirmarSenha"]', form);
  if (password && confirmation && password.value !== confirmation.value) {
    notify('As senhas informadas não coincidem.');
    confirmation.focus();
    return;
  }
  showPage(form.dataset.go);
});

document.addEventListener('click', (event) => {
  if (event.target.closest('[data-static-link]')) event.preventDefault();
});

all('.modal').forEach((modal) => modal.addEventListener('click', (event) => {
  if (event.target === modal) closeModals();
}));

document.addEventListener('keydown', (event) => {
  if (event.key === 'Escape') closeModals();
});

applyFilters();
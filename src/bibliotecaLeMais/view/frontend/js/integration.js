const all = (selector, root = document) => Array.from(root.querySelectorAll(selector));
const one = (selector, root = document) => root.querySelector(selector);
const api = window.BibliotecaApi;
const filterGroups = [
  ['age', ['Infantil', 'Juvenil', 'Adulto']],
  ['genre', ['Romance', 'Fantasia', 'Terror', 'Suspense', 'Ficção', 'Aventura', 'Drama', 'Poesia', 'Turismo']],
  ['type', ['Acadêmico', 'Profissional', 'Religioso']],
  ['year', ['Anos 30 a anterior', 'Anos 40 e 50', 'Anos 60 e 70', 'Anos 80 e 90', 'Anos 2000', '2010 a diante']],
];
const selectedFilters = { age: '', genre: '', type: '', year: '' };
let currentUser = readUser();
let books = [];
let exemplars = [];
let activeLoans = [];
let activeReservations = [];
let cart = [];
let pendingReservation = null;
let activeKind = '';
let toastTimer;
let searchTimer;
let searchSequence = 0;
const pageHistory = [];

function readUser() {
  try {
    return JSON.parse(localStorage.getItem('biblioteca.usuario') || 'null');
  } catch (error) {
    localStorage.removeItem('biblioteca.usuario');
    return null;
  }
}

function escapeHtml(value) {
  return String(value ?? '').replace(/[&<>"']/g, (character) => ({
    '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;',
  }[character]));
}

function notify(message) {
  const toast = one('.toast');
  if (!toast) return;
  toast.textContent = message;
  toast.classList.add('is-visible');
  window.clearTimeout(toastTimer);
  toastTimer = window.setTimeout(() => toast.classList.remove('is-visible'), 3800);
}

function showPage(id, addToHistory = true) {
  const currentPage = one('.page.is-active')?.id;
  if (id === 'painel' && currentUser?.perfil !== 'BIBLIOTECARIO') {
    notify('O painel está disponível para usuários com perfil de bibliotecário.');
    id = 'login';
  }
  if (id === 'perfil' && !currentUser) {
    notify('Entre na sua conta para acessar o perfil.');
    id = 'login';
  } else if (id === 'perfil' && currentUser?.perfil === 'BIBLIOTECARIO') {
    id = 'painel';
  }
  const target = document.getElementById(id);
  if (!target) return;
  if (addToHistory && currentPage && currentPage !== id) pageHistory.push(currentPage);
  all('.page').forEach((page) => page.classList.toggle('is-active', page === target));
  closeModals();
  window.scrollTo({ top: 0, behavior: 'smooth' });
  if (id === 'perfil') void refreshProfile();
  if (id === 'painel') void refreshAdmin();
}

function goBack() {
  const currentPage = one('.page.is-active')?.id;
  while (pageHistory.length) {
    const previousPage = pageHistory.pop();
    if (previousPage === currentPage || (currentUser && previousPage === 'login')) continue;
    if (!currentUser && ['perfil', 'painel'].includes(previousPage)) continue;
    showPage(previousPage, false);
    return;
  }
  showPage(currentUser ? 'catalogo' : 'login', false);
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

function updateSession(user) {
  currentUser = user;
  localStorage.setItem('biblioteca.usuario', JSON.stringify(user));
  all('.profile span').forEach((label) => {
    label.innerHTML = `Olá,<br>${escapeHtml(user.nome)}`;
  });
  const name = one('.profile-data [name="nome"]');
  const email = one('.profile-data [name="email"]');
  const phone = String(user.telefone || '').replace(/\D/g, '');
  const phoneArea = one('[data-phone-area]');
  const phoneNumber = one('[data-phone-number]');
  if (name) name.value = user.nome;
  if (email) email.value = user.email;
  if (phoneArea) phoneArea.value = phone.length > 9 ? phone.slice(0, 2) : '';
  if (phoneNumber) phoneNumber.value = phone.length > 9 ? phone.slice(2) : phone;
}

function renderCart() {
  all('.cart-count').forEach((badge) => { badge.textContent = String(cart.length); });
  const container = one('.cart-items');
  if (!container) return;
  if (!cart.length) {
    container.innerHTML = '<p class="empty-cart">Nenhum livro selecionado.</p>';
    return;
  }
  container.innerHTML = cart.map((item, index) => `
    <article class="cart-row">
      <img class="tiny-cover" src="assets/livro_ukraine_exemplo.png" alt="Capa ilustrativa">
      <span><b>${escapeHtml(item.book.titulo)}</b><br><small>Código único (ID): ${item.exemplar.id}</small></span>
      <button type="button" data-remove-cart="${index}" aria-label="Remover ${escapeHtml(item.book.titulo)}">Remover</button>
    </article>`).join('');
}

function exemplarList(bookId) {
  return exemplars.filter((exemplar) => Number(exemplar.livro.id) === Number(bookId));
}

function renderBooks() {
  const container = one('#catalogo .books');
  if (!container) return;
  if (!books.length) {
    container.innerHTML = '<p class="empty-cart">Nenhum livro encontrado.</p>';
    return;
  }
  const favorites = readFavorites();
  container.innerHTML = books.map((book) => {
    const copies = exemplarList(book.id);
    const available = copies.filter((copy) => copy.status === 'DISPONIVEL');
    const favorite = favorites.includes(Number(book.id));
    const actions = available.length
      ? `<button type="button" data-rent="${book.id}">Alugar</button>
        <button type="button" data-reserve="${book.id}">Reservar</button>` : '';
    return `<article class="book ${available.length ? '' : 'unavailable'}" data-book-id="${book.id}"
        data-kind="Livro" data-title="${escapeHtml(book.titulo)}" data-author="${escapeHtml(book.autor)}">
      ${available.length ? '' : '<div class="unavailable-label">INDISPONÍVEL</div>'}
      <div class="book-top"><h2>${escapeHtml(book.titulo)}</h2>
        <button class="star" type="button" data-favorite="${book.id}" aria-label="Favoritar ${escapeHtml(book.titulo)}"
          aria-pressed="${favorite}">${favorite ? '★' : '☆'}</button></div>
      <div class="book-body"><img class="book-cover" src="assets/livro_ukraine_exemplo.png" alt="Capa ilustrativa">
        <div class="book-copy"><div class="book-tags"><span>Livro</span><span>${available.length ? 'Disponível' : 'Indisponível'}</span></div>
          <p>Autor: ${escapeHtml(book.autor)}</p><p>Exemplares disponíveis: <em>${available.length}</em></p>
          <p>Total de exemplares: ${copies.length}</p></div></div>
      <div class="book-actions"><button type="button" data-detail="${book.id}">Ver detalhes</button>${actions}</div>
    </article>`;
  }).join('');
  applyFilters();
}

function readFavorites() {
  if (!currentUser) return [];
  try {
    const favorites = JSON.parse(localStorage.getItem(`biblioteca.favoritos.${currentUser.id}`) || '[]');
    return Array.isArray(favorites) ? favorites : [];
  } catch (error) {
    return [];
  }
}

function renderFavorites() {
  const container = one('.favorite-grid');
  if (!container) return;
  const favoriteBooks = books.filter((book) => readFavorites().includes(Number(book.id)));
  container.innerHTML = favoriteBooks.length ? favoriteBooks.map((book) => `
    <article class="favorite"><img class="tiny-cover" src="assets/livro_ukraine_exemplo.png" alt="Capa ilustrativa">
      <div><b>${escapeHtml(book.titulo)}</b><small>Autor: ${escapeHtml(book.autor)}</small></div></article>`).join('')
    : '<p class="empty-cart">Você ainda não favoritou nenhum livro.</p>';
}

function applyFilters() {
  const query = (one('#catalogo .search input')?.value || '').trim().toLocaleLowerCase('pt-BR');
  all('#catalogo .book').forEach((book) => {
    const matchesFilters = Object.entries(selectedFilters)
      .every(([group, value]) => !value || !book.dataset[group] || book.dataset[group] === value);
    const matchesKind = !activeKind || book.dataset.kind === activeKind;
    const searchable = `${book.dataset.title || ''} ${book.dataset.author || ''}`.toLocaleLowerCase('pt-BR');
    book.classList.toggle('is-filtered-out', !(matchesFilters && matchesKind && (!query || searchable.includes(query))));
  });
}

function renderFilters() {
  filterGroups.forEach(([group, values]) => {
    const section = one(`[data-filter-group="${group}"]`);
    if (!section) return;
    section.innerHTML = values.map((value) => `
      <button type="button" class="filter-option" data-group="${group}" data-value="${value}" aria-pressed="false">${value}</button>`).join('');
  });
}

function renderFooter() {
  const footerMarkup = `
    <div class="site-footer"><div class="footer-grid">
      <section class="footer-col"><h3>Institucional</h3><a href="#" data-static-link>Quem somos?</a>
        <a href="#" data-static-link>Trabalhe Conosco</a><p>Acompanhe nossas redes sociais</p></section>
      <section class="footer-col"><h3>Precisa de ajuda?</h3><a href="#" data-static-link>Termos de Uso e Navegação</a>
        <a href="#" data-static-link>Fale com o DPO/LGPD</a><a href="#" data-static-link>Aviso sobre cookies</a></section>
      <section class="footer-col"><h3>UNIDADE</h3><p>Eng. Eusébio Stevaux, 823<br>Santo Amaro, São Paulo - SP,<br>04696-000</p></section>
      <section class="footer-col"><h3>HORÁRIO DE ATENDIMENTO</h3><p>De segunda a sexta das 9h às 17h<br>(Exceto feriados)</p>
        <h3>ATENDIMENTO TELEFÔNICO</h3><p>4002-8922<br>(11) 98298-4263</p></section></div>
      <div class="footer-bottom"><img class="footer-social" src="assets/redes_sociais.png" alt="Instagram, TikTok e YouTube">
        <img class="footer-logo" src="assets/logo_completa.png" alt="Lê+">
        <small class="footer-copy">Copyright© 2026 Lê+<br>Todos os direitos reservados</small></div></div>`;
  all('footer').forEach((footer) => { footer.innerHTML = footerMarkup; });
}

async function loadCatalog(query = '') {
  const sequence = ++searchSequence;
  try {
    const [livros, copias] = await Promise.all([api.books(query), api.exemplars()]);
    if (sequence !== searchSequence) return;
    books = livros;
    exemplars = copias;
    renderBooks();
    renderDetails();
    renderFavorites();
    renderExemplarBookOptions();
  } catch (error) {
    if (sequence === searchSequence) notify(error.message);
  }
}

function renderDetails() {
  const book = books[0];
  if (!book) return;
  const copies = exemplarList(book.id);
  const available = copies.filter((copy) => copy.status === 'DISPONIVEL');
  const borrowed = copies.filter((copy) => copy.status === 'EMPRESTADO');
  ['#detalhe', '#detalhe-indisponivel'].forEach((selector) => {
    const page = one(selector);
    if (!page) return;
    const details = one('.detail-info', page);
    if (!details) return;
    one('h1', details).textContent = book.titulo;
    const paragraphs = all(':scope > p', details);
    if (paragraphs[0]) paragraphs[0].innerHTML = `<b>Autor:</b> ${escapeHtml(book.autor)}`;
    ['Editora', 'Ano', 'Conservação da capa', 'Conservação do miolo'].forEach((label, index) => {
      if (paragraphs[index + 1]) paragraphs[index + 1].innerHTML = `<b>${label}:</b> Não informado pela API`;
    });
    const tags = all('.detail-tags .tag', details);
    if (tags[1]) tags[1].textContent = available.length ? 'Disponível' : 'Indisponível';
    const star = one('.detail-tags .star', details);
    if (star) {
      star.dataset.favorite = String(book.id);
      star.setAttribute('aria-pressed', String(readFavorites().includes(Number(book.id))));
      star.textContent = readFavorites().includes(Number(book.id)) ? '★' : '☆';
    }
    const stock = one('.stock-info', details);
    if (stock) stock.innerHTML = `<p>Exemplares emprestados atualmente: <b>${borrowed.length}</b></p>
      <p>Exemplares disponíveis para empréstimo: <em>${available.length}</em></p>`;
    const action = one('.rent-button, .unavailable-action', page);
    if (action) {
      if (available.length) {
        action.outerHTML = '<button class="rent-button" type="button">Alugar</button>';
        one('.rent-button', page).dataset.rent = String(book.id);
      } else {
        action.outerHTML = '<div class="unavailable-action">INDISPONÍVEL</div>';
      }
    }
  });
}

function renderActiveLoans() {
  const container = one('[data-loans]');
  if (!container) return;
  if (!activeLoans.length) {
    container.innerHTML = '<p class="empty-cart">Você não possui empréstimos ativos.</p>';
    const warning = one('#perfil .warning');
    if (warning) warning.hidden = true;
    return;
  }
  container.innerHTML = activeLoans.map((loan) => {
    const daysRemaining = daysUntilDate(loan.dataLimiteDevolver);
    const late = daysRemaining < 0;
    const canRenew = loan.renovacoes === 0 && daysRemaining >= 0 && daysRemaining <= 2;
    return `<article class="loan-row"><img class="tiny-cover" src="assets/livro_ukraine_exemplo.png" alt="Capa ilustrativa">
      <div class="loan-copy"><b>${escapeHtml(loan.exemplar.livro.titulo)}</b>
        <small>Autor: ${escapeHtml(loan.exemplar.livro.autor)}<br>Código único (ID): ${loan.exemplar.id}</small>
        <em>Devolver até ${formatDate(loan.dataLimiteDevolver)}</em></div>
      ${canRenew
        ? `<button type="button" class="extend-button" data-renew="${loan.exemplar.id}">Renovar</button>`
        : late ? '<strong class="overdue-label">ATRASADO</strong>'
          : loan.renovacoes > 0 ? '<strong class="overdue-label">RENOVADO</strong>' : ''}
    </article>`;
  }).join('');
  const warning = one('#perfil .warning');
  const overdue = activeLoans.filter((loan) => daysUntilDate(loan.dataLimiteDevolver) < 0);
  if (warning) {
    warning.hidden = !overdue.length;
    warning.textContent = overdue.length
      ? `Você tem ${overdue.length} empréstimo(s) em atraso. A multa será calculada na devolução.` : '';
  }
}

function formatDate(value) {
  if (!value) return '';
  const [year, month, day] = value.split('-');
  return `${day}/${month}/${year}`;
}

function daysUntilDate(value) {
  const [year, month, day] = value.split('-').map(Number);
  const dueDate = Date.UTC(year, month - 1, day);
  const today = new Date();
  const todayDate = Date.UTC(today.getFullYear(), today.getMonth(), today.getDate());
  return Math.round((dueDate - todayDate) / 86400000);
}

async function refreshProfile() {
  if (!currentUser || currentUser.perfil !== 'ALUNO') return;
  try {
    [activeLoans, activeReservations] = await Promise.all([
      api.activeLoans(currentUser.id), api.reservations(currentUser.id),
    ]);
    renderActiveLoans();
    renderReservations();
    renderFavorites();
  } catch (error) {
    notify(error.message);
  }
}

function renderReservations() {
  const container = one('#history .reservation-list');
  if (!container) return;
  const reservations = activeReservations.filter((reservation) => reservation.ativa);
  container.innerHTML = reservations.length ? reservations.map((reservation) => `
    <article class="history-row"><b>${escapeHtml(reservation.exemplar.livro.titulo)}</b>
      <span>Código único (ID): ${reservation.exemplar.id} · reserva ativa
        <button type="button" data-rent="${reservation.exemplar.livro.id}">Retirar</button>
        <button type="button" data-cancel-reservation="${reservation.id}">Cancelar</button></span></article>`).join('')
    : '<p class="empty-cart">Você não possui reservas ativas.</p>';
}

function renderExemplarBookOptions() {
  const select = one('[data-exemplar-book]');
  if (!select) return;
  const current = select.value;
  select.innerHTML = '<option value="">Selecione um livro</option>' + books.map((book) =>
    `<option value="${book.id}">${escapeHtml(book.titulo)}</option>`).join('');
  if (books.some((book) => String(book.id) === current)) select.value = current;
}

async function refreshAdmin() {
  if (currentUser?.perfil !== 'BIBLIOTECARIO') {
    notify('O painel está disponível para usuários com perfil de bibliotecário.');
    showPage('login');
    return;
  }
  try {
    const [loans, overdue] = await Promise.all([api.activeLoans(), api.overdueLoans()]);
    activeLoans = loans;
    renderAdminLoans(loans, '[data-admin-loans]');
    renderAdminLoans(overdue, '[data-admin-overdue]', true);
    const totals = all('#painel .dashboard b');
    if (totals[0]) totals[0].textContent = String(loans.length);
    if (totals[1]) totals[1].textContent = String(overdue.length);
    if (totals[2]) totals[2].textContent = String(overdue.length);
  } catch (error) {
    notify(error.message);
  }
}

function renderAdminLoans(loans, selector, lateOnly = false) {
  const container = one(selector);
  if (!container) return;
  const sectionCount = container.closest('.admin-card')?.querySelector('.admin-section-heading span');
  if (sectionCount) sectionCount.textContent = `${loans.length} registros`;
  container.innerHTML = loans.length ? loans.map((loan) => {
    const late = daysUntilDate(loan.dataLimiteDevolver) < 0;
    const lateDays = late ? Math.ceil((Date.now() - new Date(`${loan.dataLimiteDevolver}T00:00:00`)) / 86400000) : 0;
    return `<article class="admin-row" data-loan-row><div><b>${escapeHtml(loan.usuario.nome)}</b>
      <small>${escapeHtml(loan.exemplar.livro.titulo)} · Código único (ID): ${loan.exemplar.id}</small>
      <em>${late ? `Atrasado ${lateDays} dia(s)` : `Devolver até ${formatDate(loan.dataLimiteDevolver)}`}</em></div>
      ${lateOnly ? `<span>Multa estimada: R$ ${(lateDays * 2).toFixed(2)}</span>`
        : `<button type="button" data-return="${loan.exemplar.id}">Devolver</button>`}</article>`;
  }).join('') : '<p class="empty-cart">Nenhum empréstimo ativo.</p>';
}

function beginBorrow(bookId) {
  if (!requireStudent()) return;
  const book = books.find((item) => Number(item.id) === Number(bookId));
  const copies = exemplarList(bookId);
  const copy = copies.find((item) => item.status === 'DISPONIVEL'
    && !cart.some((selected) => selected.exemplar.id === item.id))
    || copies.find((item) => item.status === 'RESERVADO'
      && activeReservations.some((reservation) => reservation.ativa
        && Number(reservation.exemplar.id) === Number(item.id)));
  if (!book || !copy) {
    notify('Não há exemplares disponíveis para este livro.');
    return;
  }
  if (cart.length >= 3) {
    notify('Você pode selecionar no máximo três livros por vez.');
    return;
  }
  cart.push({ book, exemplar: copy });
  pendingReservation = null;
  renderCart();
  setConfirmation('Confirmar empréstimo?', 'O exemplar será registrado em seu nome e deverá ser devolvido no prazo indicado.');
  openModal('confirm');
}

function beginReservation(bookId) {
  if (!requireStudent()) return;
  const book = books.find((item) => Number(item.id) === Number(bookId));
  const copy = exemplarList(bookId).find((item) => item.status === 'DISPONIVEL');
  if (!book || !copy) {
    notify('Não há exemplares disponíveis para reservar.');
    return;
  }
  pendingReservation = { book, exemplar: copy };
  setConfirmation('Confirmar reserva?', 'O exemplar disponível ficará reservado para você.');
  openModal('confirm');
}

function requireStudent() {
  if (!currentUser) {
    notify('Entre na sua conta antes de solicitar livros.');
    showPage('login');
    return false;
  }
  if (currentUser.perfil !== 'ALUNO') {
    notify('Esta operação exige uma conta de aluno.');
    return false;
  }
  return true;
}

function setConfirmation(title, description) {
  one('#confirm-title').textContent = title;
  one('#confirm .modal-card > p').textContent = description;
}

async function confirmOperation() {
  if (!requireStudent()) return;
  const button = one('#confirm-rental');
  button.disabled = true;
  try {
    if (pendingReservation) {
      await api.reserve({ exemplarId: pendingReservation.exemplar.id, alunoId: currentUser.id });
      one('#success-title').textContent = 'Reserva confirmada!';
      one('#success .modal-card > p').textContent = 'Sua reserva foi registrada. Você pode consultá-la ou cancelá-la pelo menu de histórico.';
      pendingReservation = null;
    } else {
      if (!cart.length) {
        notify('Selecione ao menos um livro antes de continuar.');
        return;
      }
      const failures = [];
      for (const item of [...cart]) {
        try {
          await api.borrow({ exemplarId: item.exemplar.id, alunoId: currentUser.id });
          cart = cart.filter((selected) => selected.exemplar.id !== item.exemplar.id);
        } catch (error) {
          failures.push(`${item.book.titulo}: ${error.message}`);
        }
      }
      if (failures.length) {
        notify(failures.join(' | '));
        renderCart();
        await Promise.all([loadCatalog(), refreshProfile()]);
        return;
      }
      one('#success-title').textContent = 'Empréstimo confirmado!';
      one('#success .modal-card > p').textContent = 'Seu empréstimo foi registrado. Consulte o prazo de devolução no seu perfil.';
    }
    renderCart();
    closeModals();
    openModal('success');
    await Promise.all([loadCatalog(), refreshProfile()]);
  } catch (error) {
    notify(error.message);
  } finally {
    button.disabled = false;
  }
}

function toggleFavorite(bookId, button) {
  if (!currentUser) {
    notify('Entre na sua conta para salvar favoritos.');
    showPage('login');
    return;
  }
  const key = `biblioteca.favoritos.${currentUser.id}`;
  const favorites = readFavorites();
  const id = Number(bookId);
  const index = favorites.indexOf(id);
  if (index < 0) favorites.push(id);
  else favorites.splice(index, 1);
  localStorage.setItem(key, JSON.stringify(favorites));
  const selected = index < 0;
  all(`[data-favorite="${id}"]`).forEach((favoriteButton) => {
    favoriteButton.setAttribute('aria-pressed', String(selected));
    favoriteButton.textContent = selected ? '★' : '☆';
  });
  renderFavorites();
}

function openDetails(bookId) {
  const book = books.find((item) => Number(item.id) === Number(bookId));
  if (!book) return;
  const copies = exemplarList(bookId);
  const available = copies.some((item) => item.status === 'DISPONIVEL');
  const borrowed = copies.filter((item) => item.status === 'EMPRESTADO').length;
  const page = one(available ? '#detalhe' : '#detalhe-indisponivel');
  const details = one('.detail-info', page);
  one('h1', details).textContent = book.titulo;
  const paragraphs = all(':scope > p', details);
  const author = paragraphs[0];
  if (author) author.innerHTML = `<b>Autor:</b> ${escapeHtml(book.autor)}`;
  ['Editora', 'Ano', 'Conservação da capa', 'Conservação do miolo'].forEach((label, index) => {
    if (paragraphs[index + 1]) paragraphs[index + 1].innerHTML = `<b>${label}:</b> Não informado pela API`;
  });
  const tags = all('.detail-tags .tag', details);
  if (tags[1]) tags[1].textContent = available ? 'Disponível' : 'Indisponível';
  const star = one('.detail-tags .star', details);
  if (star) {
    star.dataset.favorite = String(book.id);
    const favorite = readFavorites().includes(Number(book.id));
    star.setAttribute('aria-pressed', String(favorite));
    star.textContent = favorite ? '★' : '☆';
  }
  const stock = one('.stock-info', details);
  if (stock) stock.innerHTML = `<p>Exemplares emprestados atualmente: <b>${borrowed}</b></p>
    <p>Exemplares disponíveis para empréstimo: <em>${copies.filter((item) => item.status === 'DISPONIVEL').length}</em></p>`;
  const action = one('.rent-button, .unavailable-action', page);
  if (action) {
    action.outerHTML = available
      ? '<button class="rent-button" type="button">Alugar</button>'
      : '<div class="unavailable-action">INDISPONÍVEL</div>';
    const updatedAction = one('.rent-button, .unavailable-action', page);
    if (available && updatedAction) updatedAction.dataset.rent = String(book.id);
  }
  showPage(available ? 'detalhe' : 'detalhe-indisponivel');
}

function renderFooterAndInitialUi() {
  renderFilters();
  renderFooter();
  renderCart();
  const catalog = one('#catalogo .books');
  if (catalog) catalog.innerHTML = '<p class="empty-cart">Carregando catálogo...</p>';
  if (currentUser) updateSession(currentUser);
  updateLibrarianKeyField();
}

function updateLibrarianKeyField() {
  const profile = one('[data-profile-type]');
  const field = one('[data-librarian-key-field]');
  const key = one('[name="chaveBibliotecario"]');
  if (!profile || !field || !key) return;
  const isLibrarian = profile.value === 'BIBLIOTECARIO';
  field.hidden = !isLibrarian;
  key.disabled = !isLibrarian;
  key.required = isLibrarian;
}

function logout() {
  currentUser = null;
  localStorage.removeItem('biblioteca.usuario');
  cart = [];
  pendingReservation = null;
  activeLoans = [];
  activeReservations = [];
  pageHistory.length = 0;
  renderCart();
  all('.profile span').forEach((label) => { label.innerHTML = 'Fazer<br>Login ou Cadastro'; });
  showPage('login', false);
  notify('Você saiu da sua conta.');
}

document.addEventListener('click', async (event) => {
  const button = event.target.closest('button');
  if (!button) {
    if (event.target.closest('[data-static-link]')) event.preventDefault();
    return;
  }
  if (button.dataset.logout !== undefined) {
    logout();
  } else if (button.dataset.back !== undefined) {
    goBack();
  } else if (button.dataset.page) {
    showPage(button.dataset.page);
  } else if (button.dataset.close !== undefined) {
    closeModals();
  } else if (button.dataset.removeCart !== undefined) {
    cart.splice(Number(button.dataset.removeCart), 1);
    renderCart();
  } else if (button.dataset.rent) {
    beginBorrow(button.dataset.rent);
  } else if (button.dataset.reserve) {
    beginReservation(button.dataset.reserve);
  } else if (button.dataset.detail) {
    openDetails(button.dataset.detail);
  } else if (button.id === 'confirm-rental') {
    await confirmOperation();
  } else if (button.dataset.modal) {
    if (button.dataset.modal === 'confirm' && !pendingReservation && !cart.length) {
      notify('Selecione ao menos um livro antes de continuar.');
    } else {
      if (button.dataset.modal === 'history') void refreshProfile();
      openModal(button.dataset.modal);
    }
  } else if (button.classList.contains('password-toggle')) {
    const input = button.parentElement.querySelector('input');
    if (input) {
      const show = input.type === 'password';
      input.type = show ? 'text' : 'password';
      button.setAttribute('aria-pressed', String(show));
      button.setAttribute('aria-label', show ? 'Ocultar senha' : 'Mostrar senha');
      button.textContent = show ? '◎' : '◉';
    }
  } else if (button.classList.contains('filter-option')) {
    const { group, value } = button.dataset;
    if (books.some((book) => !book[group])) {
      notify('A API não fornece metadados para este filtro. Use a busca por título ou autor.');
      return;
    }
    selectedFilters[group] = selectedFilters[group] === value ? '' : value;
    all(`.filter-option[data-group="${group}"]`).forEach((option) => {
      const selected = option.dataset.value === selectedFilters[group];
      option.classList.toggle('is-selected', selected);
      option.setAttribute('aria-pressed', String(selected));
    });
    applyFilters();
  } else if (button.dataset.kind) {
    if (button.dataset.kind !== 'Livro') {
      notify('A API atual disponibiliza somente livros no catálogo.');
      return;
    }
    activeKind = activeKind === button.dataset.kind ? '' : button.dataset.kind;
    all('.category-nav button').forEach((item) => item.classList.toggle('is-current', item.dataset.kind === activeKind));
    applyFilters();
  } else if (button.dataset.favorite) {
    toggleFavorite(button.dataset.favorite, button);
  } else if (button.dataset.renew) {
    if (!requireStudent()) return;
    try {
      await api.renew(Number(button.dataset.renew), currentUser.id);
      notify('Empréstimo renovado por mais sete dias.');
      await Promise.all([refreshProfile(), loadCatalog()]);
    } catch (error) {
      notify(error.message);
    }
  } else if (button.dataset.cancelReservation) {
    if (!currentUser) return;
    try {
      await api.cancelReservation(Number(button.dataset.cancelReservation), currentUser.id);
      notify('Reserva cancelada.');
      await Promise.all([refreshProfile(), loadCatalog()]);
    } catch (error) {
      notify(error.message);
    }
  } else if (button.dataset.return) {
    try {
      const loan = await api.returnCopy(Number(button.dataset.return));
      notify(`Devolução registrada. Multa: R$ ${Number(loan.multa).toFixed(2)}.`);
      await Promise.all([refreshAdmin(), loadCatalog()]);
    } catch (error) {
      notify(error.message);
    }
  } else if (button.classList.contains('save')) {
    if (!currentUser) return;
    const nome = one('.profile-data [name="nome"]')?.value.trim();
    const telefone = [one('[data-phone-area]')?.value, one('[data-phone-number]')?.value]
      .map((part) => String(part || '').replace(/\D/g, '')).join('');
    try {
      updateSession(await api.updateProfile(currentUser.id, { nome, telefone }));
      notify('Dados do perfil atualizados.');
    } catch (error) {
      notify(error.message);
    }
  } else if (button.classList.contains('load-more')) {
    notify('Todos os livros retornados pela API estão exibidos.');
  }
});

document.addEventListener('input', (event) => {
  if (event.target.matches('.search input')) {
    const catalogSearch = one('#catalogo .search input');
    if (catalogSearch && catalogSearch !== event.target) {
      catalogSearch.value = event.target.value;
      showPage('catalogo');
    }
    window.clearTimeout(searchTimer);
    searchTimer = window.setTimeout(() => { void loadCatalog(event.target.value.trim()); }, 250);
  }
  if (event.target.matches('#return-search')) {
    const query = event.target.value.trim().toLocaleLowerCase('pt-BR');
    all('[data-loan-row]').forEach((row) => {
      row.hidden = !row.textContent.toLocaleLowerCase('pt-BR').includes(query);
    });
  }
});

document.addEventListener('change', (event) => {
  if (event.target.matches('[data-profile-type]')) updateLibrarianKeyField();
});

document.addEventListener('submit', async (event) => {
  const form = event.target;
  if (form.matches('#login .login-box')) {
    event.preventDefault();
    const data = new FormData(form);
    try {
      updateSession(await api.login({ email: data.get('email'), senha: data.get('senha') || data.get('password') }));
      pageHistory.length = 0;
      showPage(currentUser.perfil === 'BIBLIOTECARIO' ? 'painel' : 'catalogo', false);
      await Promise.all([loadCatalog(), currentUser.perfil === 'ALUNO' ? refreshProfile() : Promise.resolve()]);
      notify(`Bem-vindo(a), ${currentUser.nome}!`);
    } catch (error) {
      notify(error.message);
    }
  } else if (form.matches('#cadastro .form-card')) {
    event.preventDefault();
    const data = new FormData(form);
    const password = data.get('senha');
    if (password !== data.get('confirmarSenha')) {
      notify('As senhas informadas não coincidem.');
      form.elements.confirmarSenha.focus();
      return;
    }
    if (String(password).length < 8 || !/[a-z]/.test(password) || !/[A-Z]/.test(password)
      || !/[^A-Za-z0-9]/.test(password)) {
      notify('A senha deve ter pelo menos oito caracteres, uma letra minúscula, uma maiúscula e um caractere especial.');
      return;
    }
    try {
      const cadastro = {
        nome: data.get('nome'),
        email: data.get('email'),
        senha: password,
        telefone: String(data.get('celular') || '').replace(/\D/g, ''),
      };
      const user = data.get('perfil') === 'BIBLIOTECARIO'
        ? await api.registerLibrarian({ ...cadastro, chave: data.get('chaveBibliotecario') })
        : await api.register(cadastro);
      updateSession(user);
      form.reset();
      updateLibrarianKeyField();
      pageHistory.length = 0;
      showPage(user.perfil === 'BIBLIOTECARIO' ? 'painel' : 'catalogo', false);
      await Promise.all([loadCatalog(), user.perfil === 'ALUNO' ? refreshProfile() : Promise.resolve()]);
      notify(user.perfil === 'BIBLIOTECARIO'
        ? 'Cadastro de bibliotecário realizado.'
        : 'Cadastro realizado. CPF não é armazenado pela API atual.');
    } catch (error) {
      notify(error.message);
    }
  } else if (form.matches('[data-create-book-form]')) {
    event.preventDefault();
    const data = new FormData(form);
    try {
      await api.createBook({ titulo: data.get('titulo'), autor: data.get('autor') });
      form.reset();
      notify('Livro cadastrado.');
      await loadCatalog();
    } catch (error) {
      notify(error.message);
    }
  } else if (form.matches('[data-create-exemplar-form]')) {
    event.preventDefault();
    const data = new FormData(form);
    try {
      const exemplares = await api.createExemplars(Number(data.get('livroId')),
        { quantidade: Number(data.get('quantidade')) });
      form.reset();
      const quantidade = exemplares.length;
      notify(`${quantidade} ${quantidade === 1 ? 'exemplar foi cadastrado' : 'exemplares foram cadastrados'} na biblioteca.`);
      await loadCatalog();
    } catch (error) {
      notify(error.message);
    }
  }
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

renderFooterAndInitialUi();
if (currentUser) {
  showPage(currentUser.perfil === 'BIBLIOTECARIO' ? 'painel' : 'catalogo', false);
  if (currentUser.perfil === 'ALUNO') void refreshProfile();
}
void api.health().then(() => loadCatalog()).catch((error) => notify(error.message));
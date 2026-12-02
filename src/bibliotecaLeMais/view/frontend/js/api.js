(() => {
  const base = '/api';

  async function request(path, options = {}) {
    const config = { method: options.method || 'GET', headers: {} };
    if (options.body !== undefined) {
      config.headers['Content-Type'] = 'application/json';
      config.body = JSON.stringify(options.body);
    }

    let response;
    try {
      response = await fetch(`${base}${path}`, config);
    } catch (error) {
      throw new Error('Não foi possível conectar à API. Verifique se o servidor Java está em execução.');
    }

    const result = response.status === 204 ? null : await response.json().catch(() => null);
    if (!response.ok) {
      throw new Error(result?.erro || `A API respondeu com o status ${response.status}.`);
    }
    return result;
  }

  window.BibliotecaApi = Object.freeze({
    health: () => request('/health'),
    register: (data) => request('/usuarios', { method: 'POST', body: data }),
    registerLibrarian: (data) => request('/usuarios/bibliotecario', { method: 'POST', body: data }),
    login: (data) => request('/auth/login', { method: 'POST', body: data }),
    updateProfile: (userId, data) => request(`/usuarios/${userId}`, { method: 'PUT', body: data }),
    books: (query = '') => request(`/livros${query ? `?busca=${encodeURIComponent(query)}` : ''}`),
    createBook: (data) => request('/livros', { method: 'POST', body: data }),
    exemplars: () => request('/exemplares'),
    createExemplars: (bookId, data) => request(`/livros/${bookId}/exemplares`, { method: 'POST', body: data }),
    activeLoans: (studentId) => request(`/emprestimos${studentId ? `?alunoId=${studentId}` : ''}`),
    overdueLoans: () => request('/emprestimos/atrasos'),
    borrow: (data) => request('/emprestimos', { method: 'POST', body: data }),
    returnCopy: (exemplarId) => request(`/emprestimos/${exemplarId}/devolucao`, { method: 'POST' }),
    renew: (exemplarId, studentId) => request(`/emprestimos/${exemplarId}/renovacao`, {
      method: 'POST', body: { alunoId: studentId },
    }),
    reservations: (studentId) => request(`/reservas?alunoId=${studentId}`),
    reserve: (data) => request('/reservas', { method: 'POST', body: data }),
    cancelReservation: (reservationId, studentId) => request(
      `/reservas/${reservationId}?alunoId=${studentId}`, { method: 'DELETE' },
    ),
  });
})();
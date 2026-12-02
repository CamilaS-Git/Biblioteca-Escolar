package bibliotecaLeMais.service;

import bibliotecaLeMais.dao.ExemplarDAO;
import bibliotecaLeMais.dao.LivroDAO;
import bibliotecaLeMais.enums.StatusExemplar;
import bibliotecaLeMais.model.Exemplar;
import bibliotecaLeMais.model.Livro;

import java.util.ArrayList;
import java.util.List;

public class LivroService {
    private final LivroDAO livroDAO;
    private final ExemplarDAO exemplarDAO;

    public LivroService() {
        this(new LivroDAO(), new ExemplarDAO());
    }

    public LivroService(LivroDAO livroDAO, ExemplarDAO exemplarDAO) {
        this.livroDAO = livroDAO;
        this.exemplarDAO = exemplarDAO;
    }

    public Livro cadastrarLivro(Livro livro) {
        if (livro == null || vazio(livro.getTitulo()) || vazio(livro.getAutor())) {
            throw new IllegalArgumentException("O título e o autor do livro são obrigatórios.");
        }
        return livroDAO.salvar(livro);
    }

    public List<Exemplar> cadastrarExemplares(int livroId, int quantidade) {
        if (quantidade < 1 || quantidade > 100) {
            throw new IllegalArgumentException("A quantidade deve estar entre 1 e 100 exemplares.");
        }
        Livro livro = livroDAO.buscarPorId(livroId);
        if (livro == null) {
            throw new IllegalArgumentException("O livro informado não está cadastrado.");
        }
        return exemplarDAO.salvarVarios(livro, quantidade);
    }

    public Livro buscarLivroPorId(int id) {
        return livroDAO.buscarPorId(id);
    }

    public Exemplar buscarExemplar(int id) {
        return exemplarDAO.buscarPorId(id);
    }

    public void atualizarStatusExemplar(int id, StatusExemplar status) {
        exemplarDAO.atualizarStatus(id, status);
    }

    public ArrayList<Livro> getListaLivros() {
        return new ArrayList<>(livroDAO.listar());
    }

    public List<Livro> buscarLivros(String termo) {
        return vazio(termo) ? livroDAO.listar() : livroDAO.buscar(termo.trim());
    }

    public List<Exemplar> listarExemplares() {
        return exemplarDAO.listar();
    }

    private boolean vazio(String valor) {
        return valor == null || valor.trim().isEmpty();
    }
}

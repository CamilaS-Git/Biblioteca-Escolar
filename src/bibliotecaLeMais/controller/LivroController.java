package bibliotecaLeMais.controller;

import bibliotecaLeMais.model.Exemplar;
import bibliotecaLeMais.model.Livro;
import bibliotecaLeMais.service.LivroService;

import java.util.List;

public class LivroController {
    private final LivroService livroService;

    public LivroController(LivroService livroService) {
        this.livroService = livroService;
    }

    public Livro cadastrarLivro(String titulo, String autor) {
        return livroService.cadastrarLivro(new Livro(0, titulo, autor));
    }

    public Exemplar cadastrarExemplar(int livroId, String codigo) {
        Livro livro = livroService.buscarLivroPorId(livroId);
        if (livro == null) {
            throw new IllegalArgumentException("Livro não encontrado.");
        }
        return livroService.cadastrarExemplar(new Exemplar(0, codigo, livro));
    }

    public List<Livro> listarLivros() {
        return livroService.getListaLivros();
    }

    public List<Exemplar> listarExemplares() {
        return livroService.listarExemplares();
    }
}
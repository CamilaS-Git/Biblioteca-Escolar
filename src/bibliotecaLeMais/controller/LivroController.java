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

    public List<Exemplar> cadastrarExemplares(int livroId, int quantidade) {
        return livroService.cadastrarExemplares(livroId, quantidade);
    }

    public List<Livro> listarLivros() {
        return livroService.getListaLivros();
    }

    public List<Exemplar> listarExemplares() {
        return livroService.listarExemplares();
    }
}
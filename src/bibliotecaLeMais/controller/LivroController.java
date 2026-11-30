package bibliotecaLeMais.controller;

import bibliotecaLeMais.model.Exemplar;
import bibliotecaLeMais.model.Livro;
import bibliotecaLeMais.service.ExemplarService;
import bibliotecaLeMais.service.LivroService;
import java.util.List;

public class LivroController {
    private LivroService livroService;
    private ExemplarService exemplarService;

    public LivroController(LivroService livroService, ExemplarService exemplarService) {
        this.livroService = livroService;
        this.exemplarService = exemplarService;
    }

    public String cadastrar(String titulo, String autor, int quantidade) {
        try {
            Livro livro = livroService.cadastrar(titulo, autor);
            exemplarService.criarExemplares(livro, quantidade);
            return "Livro cadastrado com " + quantidade + " exemplar(es).";
        } catch (RuntimeException ex) {
            return "Erro: " + ex.getMessage();
        }
    }

    public String listar(String termo) {
        List<Livro> livros = termo.isBlank()
                ? livroService.listar()
                : livroService.buscarPorTitulo(termo);

        if (livros.isEmpty()) {
            return "Nenhum livro encontrado.";
        }

        String texto = "";
        for (Livro l : livros) {
            texto += l.getId() + " | " + l.getTitulo() + " | " + l.getAutor()
                    + " | disponíveis: " + exemplarService.contarDisponiveis(l.getId()) + "\n";
        }
        return texto;
    }

    public String listarExemplares(int livroId) {
        List<Exemplar> lista = exemplarService.listarDoLivro(livroId);
        if (lista.isEmpty()) {
            return "Livro não encontrado ou sem exemplares.";
        }

        String texto = "Exemplares:\n";
        for (Exemplar ex : lista) {
            texto += "  Exemplar " + ex.getId() + " | " + ex.getCodigo()
                    + " | " + ex.getStatus() + "\n";
        }
        return texto;
    }
}
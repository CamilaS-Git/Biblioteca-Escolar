package bibliotecaLeMais.controller;

import bibliotecaLeMais.model.Livro;
import bibliotecaLeMais.service.EmprestimoService;
import bibliotecaLeMais.service.LivroService;
import java.util.List;

public class LivroController {
    private LivroService livroService;
    private EmprestimoService emprestimoService;

    public LivroController(LivroService livroService, EmprestimoService emprestimoService) {
        this.livroService = livroService;
        this.emprestimoService = emprestimoService;
    }

    public String cadastrar(String titulo, String autor, int quantidade) {
        try {
            Livro livro = livroService.cadastrar(titulo, autor);
            emprestimoService.criarExemplares(livro, quantidade);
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
                    + " | disponíveis: " + emprestimoService.contarDisponiveis(l.getId()) + "\n";
        }
        return texto;
    }
}

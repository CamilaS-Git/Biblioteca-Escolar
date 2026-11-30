package bibliotecaLeMais.service;

import bibliotecaLeMais.model.Livro;
import java.util.ArrayList;
import java.util.List;

public class LivroService {
    private List<Livro> livros = new ArrayList<>();

    public Livro cadastrar(String titulo, String autor) {
        if (titulo.isBlank() || autor.isBlank()) {
            throw new RuntimeException("Título e autor são obrigatórios.");
        }
        Livro livro = new Livro(livros.size() + 1, titulo, autor);
        livros.add(livro);
        return livro;
    }

    public List<Livro> listar() {
        return livros;
    }

    public List<Livro> buscarPorTitulo(String termo) {
        List<Livro> encontrados = new ArrayList<>();
        for (Livro l : livros) {
            if (l.getTitulo().toLowerCase().contains(termo.toLowerCase())) {
                encontrados.add(l);
            }
        }
        return encontrados;
    }
}
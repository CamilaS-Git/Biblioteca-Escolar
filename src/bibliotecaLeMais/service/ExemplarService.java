package bibliotecaLeMais.service;

import bibliotecaLeMais.enums.StatusExemplar;
import bibliotecaLeMais.model.Exemplar;
import bibliotecaLeMais.model.Livro;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ExemplarService {
    private Map<Integer, Exemplar> exemplares = new HashMap<>();

    public void criarExemplares(Livro livro, int quantidade) {
        for (int i = 0; i < quantidade; i++) {
            int id = exemplares.size() + 1;
            String codigo = "LIV-" + String.format("%03d", id);
            exemplares.put(id, new Exemplar(id, codigo, livro));
        }
    }

    public Exemplar buscarPorId(int id) {
        return exemplares.get(id);
    }

    public List<Exemplar> listarDoLivro(int livroId) {
        List<Exemplar> lista = new ArrayList<>();
        for (Exemplar ex : exemplares.values()) {
            if (ex.getLivro().getId() == livroId) {
                lista.add(ex);
            }
        }
        return lista;
    }

    public int contarDisponiveis(int livroId) {
        int total = 0;
        for (Exemplar ex : listarDoLivro(livroId)) {
            if (ex.getStatus() == StatusExemplar.DISPONIVEL) {
                total++;
            }
        }
        return total;
    }
}
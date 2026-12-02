package bibliotecaLeMais.model;

import bibliotecaLeMais.enums.StatusExemplar;

public class Exemplar {
    private int id;
    private Livro livro;
    private StatusExemplar status = StatusExemplar.DISPONIVEL;

    public Exemplar(int id, Livro livro) {
        if (livro == null) {
            throw new IllegalArgumentException("O exemplar precisa de um livro.");
        }
        this.id = id;
        this.livro = livro;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public Livro getLivro() {
        return livro;
    }

    public StatusExemplar getStatus() {
        return status;
    }

    public void setStatus(StatusExemplar status) {
        this.status = status;
    }
}
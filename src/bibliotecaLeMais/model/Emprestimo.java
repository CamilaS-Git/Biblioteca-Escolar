package bibliotecaLeMais.model;

import java.time.LocalDate;

public class Emprestimo {
    private int id;
    private Exemplar exemplar;
    private Usuario usuario;
    private LocalDate dataLimiteDevolver;
    private LocalDate dataDevolucao;
    private double multa;
    private int renovacoes;

    public Emprestimo(Exemplar exemplar, Usuario usuario, LocalDate dataLimiteDevolver) {
        this.exemplar = exemplar;
        this.usuario = usuario;
        this.dataLimiteDevolver = dataLimiteDevolver;
    }

    public Exemplar getExemplar() { return exemplar; }
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public Usuario getUsuario() { return usuario; }
    public LocalDate getDataLimiteDevolver() { return dataLimiteDevolver; }
    public void setDataLimiteDevolver(LocalDate dataLimiteDevolver) { this.dataLimiteDevolver = dataLimiteDevolver; }
    public LocalDate getDataDevolucao() { return dataDevolucao; }
    public void setDataDevolucao(LocalDate dataDevolucao) { this.dataDevolucao = dataDevolucao; }
    public double getMulta() { return multa; }
    public void setMulta(double multa) { this.multa = multa; }
    public int getRenovacoes() { return renovacoes; }
    public void setRenovacoes(int renovacoes) { this.renovacoes = renovacoes; }
}

package bibliotecaLeMais.service;

import bibliotecaLeMais.model.*;
import bibliotecaLeMais.enums.StatusExemplar;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

public class EmprestimoService {
    private static final int PRAZO_DIAS = 7;
    private static final double MULTA_POR_DIA = 2.0;

    private Map<Integer, Exemplar> exemplares = new HashMap<>();
    private List<Emprestimo> emprestimos = new ArrayList<>();

    public void cadastrarExemplar(Exemplar exemplar) {
        exemplares.put(exemplar.getId(), exemplar);
    }

    public Emprestimo emprestar(int exemplarId, Usuario aluno) {
        Exemplar exemplar = exemplares.get(exemplarId);

        if (exemplar == null) {
            throw new RuntimeException("Exemplar não encontrado.");
        }
        if (exemplar.getStatus() != StatusExemplar.DISPONIVEL) {
            throw new RuntimeException("Exemplar indisponível.");
        }

        exemplar.setStatus(StatusExemplar.EMPRESTADO);
        Emprestimo emprestimo = new Emprestimo(exemplar, aluno, LocalDate.now().plusDays(PRAZO_DIAS));
        emprestimos.add(emprestimo);
        return emprestimo;
    }

    public Emprestimo devolver(int exemplarId) {
        Emprestimo emprestimo = buscarEmprestimoAberto(exemplarId);
        LocalDate hoje = LocalDate.now();

        long diasAtraso = ChronoUnit.DAYS.between(emprestimo.getDataLimiteDevolver(), hoje);
        if (diasAtraso > 0) {
            emprestimo.setMulta(diasAtraso * MULTA_POR_DIA);
        }

        emprestimo.setDataDevolucao(hoje);
        emprestimo.getExemplar().setStatus(StatusExemplar.DISPONIVEL);
        return emprestimo;
    }

    public List<Emprestimo> listarAtrasos() {
        List<Emprestimo> atrasados = new ArrayList<>();
        for (Emprestimo e : emprestimos) {
            if (e.getDataDevolucao() == null && e.getDataLimiteDevolver().isBefore(LocalDate.now())) {
                atrasados.add(e);
            }
        }
        return atrasados;
    }

    private Emprestimo buscarEmprestimoAberto(int exemplarId) {
        for (Emprestimo e : emprestimos) {
            if (e.getExemplar().getId() == exemplarId && e.getDataDevolucao() == null) {
                return e;
            }
        }
        throw new RuntimeException("Não há empréstimo aberto para este exemplar.");
    }
}
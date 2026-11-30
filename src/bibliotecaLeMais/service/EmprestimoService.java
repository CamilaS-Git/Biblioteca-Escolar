package bibliotecaLeMais.service;

import bibliotecaLeMais.enums.StatusExemplar;
import bibliotecaLeMais.model.Emprestimo;
import bibliotecaLeMais.model.Exemplar;
import bibliotecaLeMais.model.Usuario;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

public class EmprestimoService {
    private static final int PRAZO_DIAS = 7;
    private static final double MULTA_POR_DIA = 2.0;

    private ExemplarService exemplarService;
    private List<Emprestimo> emprestimos = new ArrayList<>();

    public EmprestimoService(ExemplarService exemplarService) {
        this.exemplarService = exemplarService;
    }

    public Emprestimo emprestar(int exemplarId, Usuario aluno) {
        if (aluno == null) {
            throw new RuntimeException("Aluno não encontrado.");
        }

        Exemplar exemplar = exemplarService.buscarPorId(exemplarId);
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
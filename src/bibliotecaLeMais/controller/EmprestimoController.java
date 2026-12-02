package bibliotecaLeMais.controller;

import bibliotecaLeMais.model.*;
import bibliotecaLeMais.service.AuthService;
import bibliotecaLeMais.service.EmprestimoService;
import java.util.List;

public class EmprestimoController {
    private EmprestimoService emprestimoService;
    private AuthService authService;

    public EmprestimoController(EmprestimoService emprestimoService, AuthService authService) {
        this.emprestimoService = emprestimoService;
        this.authService = authService;
    }

    public String emprestar(int exemplarId, int alunoId) {
        try {
            Usuario aluno = authService.buscarPorId(alunoId);
            Emprestimo e = emprestimoService.emprestar(exemplarId, aluno);
            return "Empréstimo registrado. Devolver até " + e.getDataLimiteDevolver();
        } catch (RuntimeException ex) {
            return "Erro: " + ex.getMessage();
        }
    }

    public String devolver(int exemplarId) {
        try {
            Emprestimo e = emprestimoService.devolver(exemplarId);
            return "Devolvido. Multa: R$ " + e.getMulta();
        } catch (RuntimeException ex) {
            return "Erro: " + ex.getMessage();
        }
    }

    public String renovar(int exemplarId, int alunoId) {
        try {
            Usuario aluno = authService.buscarPorId(alunoId);
            Emprestimo emprestimo = emprestimoService.renovar(exemplarId, aluno);
            return "Empréstimo renovado. Devolver até " + emprestimo.getDataLimiteDevolver();
        } catch (RuntimeException ex) {
            return "Erro: " + ex.getMessage();
        }
    }

    public List<Emprestimo> atrasos() {
        return emprestimoService.listarAtrasos();
    }
}
package bibliotecaLeMais.controller;

import bibliotecaLeMais.model.Reserva;
import bibliotecaLeMais.model.Usuario;
import bibliotecaLeMais.service.AuthService;
import bibliotecaLeMais.service.ReservaService;

import java.util.List;

public class ReservaController {
    private final ReservaService reservaService;
    private final AuthService authService;

    public ReservaController(ReservaService reservaService, AuthService authService) {
        this.reservaService = reservaService;
        this.authService = authService;
    }

    public Reserva reservar(int exemplarId, int alunoId) {
        Usuario aluno = buscarAluno(alunoId);
        return reservaService.reservar(exemplarId, aluno);
    }

    public List<Reserva> listarPorAluno(int alunoId) {
        buscarAluno(alunoId);
        return reservaService.listarPorUsuario(alunoId);
    }

    public void cancelar(int reservaId, int alunoId) {
        reservaService.cancelarReserva(reservaId, buscarAluno(alunoId));
    }

    private Usuario buscarAluno(int alunoId) {
        Usuario aluno = authService.buscarPorId(alunoId);
        if (aluno == null) {
            throw new IllegalArgumentException("Aluno não encontrado.");
        }
        return aluno;
    }
}
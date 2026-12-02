package bibliotecaLeMais.service;

import bibliotecaLeMais.dao.EmprestimoDAO;
import bibliotecaLeMais.dao.ReservaDAO;
import bibliotecaLeMais.enums.Perfil;
import bibliotecaLeMais.enums.StatusExemplar;
import bibliotecaLeMais.model.Exemplar;
import bibliotecaLeMais.model.Reserva;
import bibliotecaLeMais.model.Usuario;

import java.util.List;

public class ReservaService {
    private static final int LIMITE_LIVROS = 3;

    private final LivroService livroService;
    private final EmprestimoDAO emprestimoDAO;
    private final ReservaDAO reservaDAO;

    public ReservaService() {
        this(new LivroService(), new EmprestimoDAO(), new ReservaDAO());
    }

    public ReservaService(LivroService livroService, EmprestimoDAO emprestimoDAO, ReservaDAO reservaDAO) {
        this.livroService = livroService;
        this.emprestimoDAO = emprestimoDAO;
        this.reservaDAO = reservaDAO;
    }

    public Reserva reservar(int exemplarId, Usuario aluno) {
        validarAluno(aluno);
        Exemplar exemplar = livroService.buscarExemplar(exemplarId);
        if (exemplar == null) {
            throw new IllegalArgumentException("Exemplar não encontrado.");
        }
        if (exemplar.getStatus() == StatusExemplar.RESERVADO
                || reservaDAO.existeAtivaPorExemplar(exemplarId)) {
            throw new IllegalStateException("Este exemplar já possui uma reserva ativa.");
        }
        if (exemplar.getStatus() != StatusExemplar.DISPONIVEL
                && exemplar.getStatus() != StatusExemplar.EMPRESTADO) {
            throw new IllegalStateException("Este exemplar não pode ser reservado.");
        }
        if (totalNaConta(aluno.getId()) >= LIMITE_LIVROS) {
            throw new IllegalStateException("O aluno já atingiu o limite de três livros entre reservas e empréstimos.");
        }

        return reservaDAO.salvar(new Reserva(0, aluno, exemplar));
    }

    public void cancelarReserva(int reservaId, Usuario aluno) {
        validarAluno(aluno);
        Reserva reserva = reservaDAO.buscarPorId(reservaId);
        if (reserva == null || !reserva.isAtiva()) {
            throw new IllegalArgumentException("Reserva não encontrada ou já encerrada.");
        }
        if (reserva.getUsuario().getId() != aluno.getId()) {
            throw new IllegalStateException("Somente o aluno responsável pode cancelar a reserva.");
        }

        reservaDAO.encerrar(reservaId);
        if (reserva.getExemplar().getStatus() == StatusExemplar.RESERVADO
                && !reservaDAO.existeAtivaPorExemplar(reserva.getExemplar().getId())) {
            livroService.atualizarStatusExemplar(reserva.getExemplar().getId(), StatusExemplar.DISPONIVEL);
        }
    }

    public List<Reserva> listarPorUsuario(int alunoId) {
        return reservaDAO.listarPorUsuario(alunoId);
    }

    private int totalNaConta(int alunoId) {
        return emprestimoDAO.contarAtivosPorUsuario(alunoId) + reservaDAO.contarAtivasPorUsuario(alunoId);
    }

    private void validarAluno(Usuario aluno) {
        if (aluno == null || aluno.getPerfil() != Perfil.ALUNO) {
            throw new IllegalArgumentException("A operação exige um usuário com perfil de aluno.");
        }
    }
}
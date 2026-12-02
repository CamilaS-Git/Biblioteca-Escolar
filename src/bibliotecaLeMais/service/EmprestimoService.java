package bibliotecaLeMais.service;

import bibliotecaLeMais.dao.EmprestimoDAO;
import bibliotecaLeMais.dao.ReservaDAO;
import bibliotecaLeMais.enums.StatusExemplar;
import bibliotecaLeMais.enums.Perfil;
import bibliotecaLeMais.model.Emprestimo;
import bibliotecaLeMais.model.Exemplar;
import bibliotecaLeMais.model.Reserva;
import bibliotecaLeMais.model.Usuario;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

public class EmprestimoService {
    private static final int PRAZO_DIAS = 7;
    private static final int DIAS_ANTECEDENCIA_RENOVACAO = 2;
    private static final int LIMITE_LIVROS = 3;
    private static final double MULTA_POR_DIA = 2.0;

    private final LivroService livroService;
    private final EmprestimoDAO emprestimoDAO;
    private final ReservaDAO reservaDAO;

    public EmprestimoService() {
        this(new LivroService());
    }

    public EmprestimoService(LivroService livroService) {
        this(livroService, new EmprestimoDAO(), new ReservaDAO());
    }

    public EmprestimoService(LivroService livroService, EmprestimoDAO emprestimoDAO, ReservaDAO reservaDAO) {
        this.livroService = livroService;
        this.emprestimoDAO = emprestimoDAO;
        this.reservaDAO = reservaDAO;
    }

    public Emprestimo emprestar(int exemplarId, Usuario aluno) {
        validarAluno(aluno);
        Exemplar exemplar = livroService.buscarExemplar(exemplarId);
        if (exemplar == null) {
            throw new IllegalArgumentException("Exemplar não encontrado.");
        }
        if (emprestimoDAO.buscarAtivoPorExemplar(exemplarId) != null
                || exemplar.getStatus() == StatusExemplar.EMPRESTADO) {
            throw new IllegalStateException("Exemplar indisponível.");
        }

        Reserva reservaAtiva = reservaDAO.buscarAtivaPorExemplar(exemplarId);
        boolean reservaDoAluno = reservaAtiva != null && reservaAtiva.getUsuario().getId() == aluno.getId();
        if (exemplar.getStatus() == StatusExemplar.RESERVADO && !reservaDoAluno) {
            throw new IllegalStateException("Exemplar reservado para outro aluno.");
        }
        if (!reservaDoAluno && totalNaConta(aluno.getId()) >= LIMITE_LIVROS) {
            throw new IllegalStateException("O aluno já atingiu o limite de três livros.");
        }

        Emprestimo emprestimo = new Emprestimo(exemplar, aluno, LocalDate.now().plusDays(PRAZO_DIAS));
        return emprestimoDAO.salvar(emprestimo, reservaDoAluno ? reservaAtiva.getIdReserva() : null);
    }

    public Emprestimo devolver(int exemplarId) {
        Emprestimo emprestimo = emprestimoDAO.buscarAtivoPorExemplar(exemplarId);
        if (emprestimo == null) {
            throw new IllegalStateException("Não há empréstimo aberto para este exemplar.");
        }
        LocalDate hoje = LocalDate.now();

        long diasAtraso = ChronoUnit.DAYS.between(emprestimo.getDataLimiteDevolver(), hoje);
        double multa = 0;
        if (diasAtraso > 0) {
            multa = diasAtraso * MULTA_POR_DIA;
        }

        StatusExemplar status = reservaDAO.existeAtivaPorExemplar(exemplarId)
                ? StatusExemplar.RESERVADO : StatusExemplar.DISPONIVEL;
        emprestimoDAO.registrarDevolucao(emprestimo, hoje, multa, status);
        return emprestimo;
    }

    public Emprestimo renovar(int exemplarId, Usuario aluno) {
        validarAluno(aluno);
        Emprestimo emprestimo = emprestimoDAO.buscarAtivoPorExemplar(exemplarId);
        if (emprestimo == null) {
            throw new IllegalStateException("Não há empréstimo aberto para este exemplar.");
        }
        if (emprestimo.getUsuario().getId() != aluno.getId()) {
            throw new IllegalStateException("Somente o aluno responsável pelo empréstimo pode renová-lo.");
        }
        LocalDate hoje = LocalDate.now();
        if (emprestimo.getDataLimiteDevolver().isBefore(hoje)) {
            throw new IllegalStateException("Empréstimos atrasados não podem ser renovados.");
        }
        long diasAteVencimento = ChronoUnit.DAYS.between(hoje, emprestimo.getDataLimiteDevolver());
        if (diasAteVencimento > DIAS_ANTECEDENCIA_RENOVACAO) {
            throw new IllegalStateException("A renovação fica disponível nos dois dias anteriores ao vencimento.");
        }
        if (emprestimo.getRenovacoes() > 0) {
            throw new IllegalStateException("Este empréstimo já foi renovado.");
        }
        Reserva reserva = reservaDAO.buscarAtivaPorExemplar(exemplarId);
        if (reserva != null && reserva.getUsuario().getId() != aluno.getId()) {
            throw new IllegalStateException("O exemplar possui uma reserva de outro aluno.");
        }

        LocalDate novoPrazo = emprestimo.getDataLimiteDevolver().plusDays(PRAZO_DIAS);
        if (!emprestimoDAO.renovar(emprestimo.getId(), novoPrazo)) {
            throw new IllegalStateException("Não foi possível renovar este empréstimo.");
        }
        emprestimo.setDataLimiteDevolver(novoPrazo);
        emprestimo.setRenovacoes(emprestimo.getRenovacoes() + 1);
        return emprestimo;
    }

    public List<Emprestimo> listarAtrasos() {
        return emprestimoDAO.listarAtrasos();
    }

    public List<Emprestimo> listarAtivosPorUsuario(int usuarioId) {
        return emprestimoDAO.listarAtivosPorUsuario(usuarioId);
    }

    public List<Emprestimo> listarAtivos() {
        return emprestimoDAO.listarAtivos();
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
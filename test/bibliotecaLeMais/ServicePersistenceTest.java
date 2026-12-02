package bibliotecaLeMais;

import bibliotecaLeMais.api.HttpApiServer;
import bibliotecaLeMais.dao.EmprestimoDAO;
import bibliotecaLeMais.dao.ReservaDAO;
import bibliotecaLeMais.enums.Perfil;
import bibliotecaLeMais.enums.StatusExemplar;
import bibliotecaLeMais.model.Emprestimo;
import bibliotecaLeMais.model.Exemplar;
import bibliotecaLeMais.model.Livro;
import bibliotecaLeMais.model.Reserva;
import bibliotecaLeMais.model.Usuario;
import bibliotecaLeMais.service.AuthService;
import bibliotecaLeMais.service.EmprestimoService;
import bibliotecaLeMais.service.LivroService;
import bibliotecaLeMais.service.ReservaService;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ServicePersistenceTest {
    public static void main(String[] args) throws Exception {
        System.setProperty("biblioteca.h2.url", "jdbc:h2:mem:biblioteca_test;DB_CLOSE_DELAY=-1");

        AuthService authService = new AuthService();
        LivroService livroService = new LivroService();
        EmprestimoService emprestimoService = new EmprestimoService(livroService);
        ReservaService reservaService = new ReservaService(livroService, new EmprestimoDAO(), new ReservaDAO());

        Usuario aluno = authService.cadastrarUsuario(
                new Usuario(0, "Aluno Um", "aluno1@teste.com", "senha", Perfil.ALUNO));
        Livro livro = livroService.cadastrarLivro(new Livro(0, "Livro de teste", "Autora de teste"));
        List<Exemplar> exemplares = new ArrayList<>();
        for (int i = 1; i <= 7; i++) {
            exemplares.add(livroService.cadastrarExemplar(new Exemplar(0, "TESTE-" + i, livro)));
        }

        verificar(livro.getId() > 0, "O ID do livro deve ser gerado pelo banco.");
        verificar(new LivroService().buscarLivroPorId(livro.getId()) != null,
                "O livro deve continuar disponível em outro serviço.");

        emprestimoService.emprestar(exemplares.get(0).getId(), aluno);
        emprestimoService.emprestar(exemplares.get(1).getId(), aluno);
        emprestimoService.emprestar(exemplares.get(2).getId(), aluno);
        esperarFalha(() -> emprestimoService.emprestar(exemplares.get(3).getId(), aluno),
                "O quarto empréstimo deve ser recusado.");

        Emprestimo renovado = emprestimoService.renovar(exemplares.get(0).getId(), aluno);
        verificar(renovado.getDataLimiteDevolver().equals(LocalDate.now().plusDays(14)),
                "A renovação deve estender o prazo por mais sete dias.");
        esperarFalha(() -> new EmprestimoService(livroService).renovar(exemplares.get(0).getId(), aluno),
                "Um empréstimo não pode ser renovado duas vezes.");
        esperarFalha(() -> new EmprestimoService(livroService)
                        .emprestar(exemplares.get(1).getId(), aluno),
                "O empréstimo ativo deve continuar registrado após criar outro serviço.");
        emprestimoService.devolver(exemplares.get(0).getId());
        verificar(new LivroService().buscarExemplar(exemplares.get(0).getId()).getStatus()
                        == StatusExemplar.DISPONIVEL,
                "A devolução deve atualizar o status persistido do exemplar.");

        Usuario segundoAluno = authService.cadastrarUsuario(
                new Usuario(0, "Aluno Dois", "aluno2@teste.com", "senha", Perfil.ALUNO));
        reservaService.reservar(exemplares.get(3).getId(), segundoAluno);
        Reserva segundaReserva = reservaService.reservar(exemplares.get(4).getId(), segundoAluno);
        reservaService.reservar(exemplares.get(5).getId(), segundoAluno);
        esperarFalha(() -> reservaService.reservar(exemplares.get(6).getId(), segundoAluno),
                "A quarta reserva deve ser recusada.");

        emprestimoService.emprestar(exemplares.get(3).getId(), segundoAluno);
        esperarFalha(() -> emprestimoService.emprestar(exemplares.get(6).getId(), segundoAluno),
                "Empréstimos e reservas devem compartilhar o limite de três itens.");
        reservaService.cancelarReserva(segundaReserva.getIdReserva(), segundoAluno);
        boolean reservaCancelada = false;
        for (Reserva reserva : reservaService.listarPorUsuario(segundoAluno.getId())) {
            if (reserva.getIdReserva() == segundaReserva.getIdReserva() && !reserva.isAtiva()) {
                reservaCancelada = true;
            }
        }
        verificar(reservaCancelada,
                "O cancelamento deve persistir o encerramento da reserva.");

        verificar(authService.login("ALUNO1@TESTE.COM", "senha") != null,
                "A autenticação deve consultar os usuários persistidos sem diferenciar caixa no e-mail.");
        verificar(new EmprestimoService(livroService).listarAtrasos() != null,
                "Os empréstimos devem ser consultados a partir de uma nova instância do serviço.");

        verificarApi(authService, livroService, emprestimoService, reservaService);
        System.out.println("ServicePersistenceTest: OK");
    }

    private static void verificarApi(AuthService authService, LivroService livroService,
                                     EmprestimoService emprestimoService, ReservaService reservaService)
            throws IOException {
        try (HttpApiServer server = new HttpApiServer(authService, livroService,
                emprestimoService, reservaService, 0)) {
            server.iniciar();
            String base = "http://127.0.0.1:" + server.getPort() + "/api";
            Resposta health = requisitar(base + "/health", "GET", null);
            verificar(health.status == 200 && health.corpo.contains("\"status\":\"ok\""),
                    "A rota de saúde da API deve responder.");

            Resposta cadastro = requisitar(base + "/usuarios", "POST",
                    "{\"nome\":\"Aluno HTTP\",\"email\":\"http@teste.com\",\"senha\":\"senha\"}");
            verificar(cadastro.status == 201 && cadastro.corpo.contains("\"perfil\":\"ALUNO\""),
                    "A API deve aceitar cadastro JSON e responder sem expor senha.");

            Resposta livro = requisitar(base + "/livros", "POST",
                    "{\"titulo\":\"Livro \\\"JSON\\\"\",\"autor\":\"Autor HTTP\"}");
            verificar(livro.status == 201 && livro.corpo.contains("Livro \\\"JSON\\\""),
                    "A API deve interpretar e serializar strings JSON escapadas.");

            Resposta porTitulo = requisitar(base + "/livros?busca=JSON", "GET", null);
            verificar(porTitulo.status == 200 && porTitulo.corpo.contains("Livro \\\"JSON\\\"")
                            && !porTitulo.corpo.contains("Livro de teste"),
                    "A busca deve filtrar livros pelo título.");

            Resposta porAutor = requisitar(base + "/livros?busca=autor%20http", "GET", null);
            verificar(porAutor.status == 200 && porAutor.corpo.contains("Livro \\\"JSON\\\"")
                            && !porAutor.corpo.contains("Livro de teste"),
                    "A busca deve filtrar livros pelo autor sem diferenciar maiúsculas.");

            Resposta todos = requisitar(base + "/livros", "GET", null);
            verificar(todos.status == 200 && todos.corpo.contains("Livro de teste")
                            && todos.corpo.contains("Livro \\\"JSON\\\""),
                    "A listagem sem busca deve continuar retornando todos os livros.");

            Resposta buscaVazia = requisitar(base + "/livros?busca=%20%20", "GET", null);
            verificar(buscaVazia.status == 200 && buscaVazia.corpo.contains("Livro de teste")
                            && buscaVazia.corpo.contains("Livro \\\"JSON\\\""),
                    "Uma busca em branco deve listar todos os livros.");
        }
    }

    private static Resposta requisitar(String endereco, String metodo, String corpo) throws IOException {
        HttpURLConnection conexao = (HttpURLConnection) URI.create(endereco).toURL().openConnection();
        conexao.setRequestMethod(metodo);
        conexao.setConnectTimeout(3000);
        conexao.setReadTimeout(3000);
        if (corpo != null) {
            conexao.setDoOutput(true);
            conexao.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            byte[] dados = corpo.getBytes(StandardCharsets.UTF_8);
            conexao.getOutputStream().write(dados);
        }
        int status = conexao.getResponseCode();
        byte[] resposta = (status >= 400 ? conexao.getErrorStream() : conexao.getInputStream()).readAllBytes();
        conexao.disconnect();
        return new Resposta(status, new String(resposta, StandardCharsets.UTF_8));
    }

    private static void esperarFalha(Runnable operacao, String mensagem) {
        try {
            operacao.run();
        } catch (RuntimeException esperado) {
            return;
        }
        throw new AssertionError(mensagem);
    }

    private static void verificar(boolean condicao, String mensagem) {
        if (!condicao) {
            throw new AssertionError(mensagem);
        }
    }

    private static class Resposta {
        private final int status;
        private final String corpo;

        private Resposta(int status, String corpo) {
            this.status = status;
            this.corpo = corpo;
        }
    }
}
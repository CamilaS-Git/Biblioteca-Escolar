package bibliotecaLeMais;

import bibliotecaLeMais.api.HttpApiServer;
import bibliotecaLeMais.controller.EmprestimoController;
import bibliotecaLeMais.dao.EmprestimoDAO;
import bibliotecaLeMais.dao.ReservaDAO;
import bibliotecaLeMais.service.AuthService;
import bibliotecaLeMais.service.EmprestimoService;
import bibliotecaLeMais.service.LivroService;
import bibliotecaLeMais.service.ReservaService;
import bibliotecaLeMais.util.DemoDataSeeder;
import bibliotecaLeMais.view.LoginView;

import java.awt.Desktop;
import java.io.IOException;
import java.io.Reader;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Properties;

public class Program {
    public static void main(String[] args) throws IOException {
        carregarConfiguracao();
        if (Boolean.parseBoolean(System.getProperty("biblioteca.dados.demo", "true"))) {
            boolean dadosInseridos = DemoDataSeeder.popularSeNecessario();
            System.out.println(dadosInseridos
                    ? "Dados demonstrativos incluídos: 10 livros, 25 exemplares, contas e operações de exemplo."
                    : "Dados demonstrativos já estavam presentes; nenhum registro foi duplicado.");
        }
        AuthService authService = new AuthService();
        LivroService livroService = new LivroService();
        EmprestimoService emprestimoService = new EmprestimoService(livroService);
        ReservaService reservaService = new ReservaService(livroService, new EmprestimoDAO(), new ReservaDAO());

        int porta = Integer.parseInt(System.getProperty("biblioteca.api.port", "8080"));
        HttpApiServer apiServer = new HttpApiServer(authService, livroService,
                emprestimoService, reservaService, porta);
        apiServer.iniciar();
        String endereco = "http://127.0.0.1:" + apiServer.getPort();
        System.out.println("=== Biblioteca Lê+ iniciada ===");
        System.out.println("Frontend: " + endereco + "/");
        System.out.println("API:      " + endereco + "/api");
        System.out.println("Saúde:    " + endereco + "/api/health");
        System.out.println("Rotas iniciais: POST /api/auth/login | POST /api/usuarios | GET /api/livros");
        System.out.println("              GET /api/exemplares | GET /api/emprestimos/atrasos | GET /api/reservas?alunoId={id}");
        System.out.println(System.getProperty("biblioteca.chave.bibliotecario", "").isBlank()
                ? "Chave de cadastro de bibliotecário: não configurada; revise biblioteca.properties."
                : "Chave de cadastro de bibliotecário: configurada (valor não exibido).");
        System.out.println("Mantenha este processo aberto. Encerre com Ctrl+C.");

        if (!Arrays.asList(args).contains("--api-only")
                && Boolean.parseBoolean(System.getProperty("biblioteca.abrir.navegador", "true"))) {
            abrirNavegador(endereco);
        }
        if (Arrays.asList(args).contains("--console")) {
            EmprestimoController emprestimoController = new EmprestimoController(emprestimoService, authService);
            new LoginView(authService, emprestimoController).exibirLogin();
        }
    }

    private static void carregarConfiguracao() throws IOException {
        Path arquivo = Path.of(System.getProperty("biblioteca.config", "biblioteca.properties"));
        if (!Files.isRegularFile(arquivo)) {
            return;
        }
        Properties propriedades = new Properties();
        try (Reader reader = Files.newBufferedReader(arquivo, StandardCharsets.UTF_8)) {
            propriedades.load(reader);
        }
        propriedades.forEach((chave, valor) -> {
            if (System.getProperty(chave.toString()) == null) {
                System.setProperty(chave.toString(), valor.toString());
            }
        });
    }

    private static void abrirNavegador(String endereco) {
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(URI.create(endereco));
            } else {
                System.out.println("Abra o frontend manualmente no navegador: " + endereco + "/");
            }
        } catch (Exception e) {
            System.out.println("Não foi possível abrir o navegador automaticamente. Acesse: " + endereco + "/");
        }
    }
}
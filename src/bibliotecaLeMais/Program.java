package bibliotecaLeMais;

import bibliotecaLeMais.api.HttpApiServer;
import bibliotecaLeMais.controller.EmprestimoController;
import bibliotecaLeMais.dao.EmprestimoDAO;
import bibliotecaLeMais.dao.ReservaDAO;
import bibliotecaLeMais.service.AuthService;
import bibliotecaLeMais.service.EmprestimoService;
import bibliotecaLeMais.service.LivroService;
import bibliotecaLeMais.service.ReservaService;
import bibliotecaLeMais.view.LoginView;

import java.io.IOException;

public class Program {
    public static void main(String[] args) throws IOException {
        AuthService authService = new AuthService();
        LivroService livroService = new LivroService();
        EmprestimoService emprestimoService = new EmprestimoService(livroService);
        ReservaService reservaService = new ReservaService(livroService, new EmprestimoDAO(), new ReservaDAO());
        EmprestimoController emprestimoController =
                new EmprestimoController(emprestimoService, authService);

        int porta = Integer.parseInt(System.getProperty("biblioteca.api.port", "8080"));
        HttpApiServer apiServer = new HttpApiServer(authService, livroService,
                emprestimoService, reservaService, porta);
        apiServer.iniciar();
        System.out.println("API disponível em http://127.0.0.1:" + porta + "/api");

        if (args.length > 0 && "--api-only".equals(args[0])) {
            return;
        }
        new LoginView(authService, emprestimoController).exibirLogin();
    }
}
package bibliotecaLeMais;

import bibliotecaLeMais.controller.EmprestimoController;
import bibliotecaLeMais.controller.LivroController;
import bibliotecaLeMais.service.AuthService;
import bibliotecaLeMais.service.EmprestimoService;
import bibliotecaLeMais.service.ExemplarService;
import bibliotecaLeMais.service.LivroService;
import bibliotecaLeMais.util.DataInitializer;
import bibliotecaLeMais.view.LoginView;

public class Main {
    public static void main(String[] args) {
        AuthService authService = new AuthService();
        LivroService livroService = new LivroService();
        ExemplarService exemplarService = new ExemplarService();
        EmprestimoService emprestimoService = new EmprestimoService(exemplarService);

        EmprestimoController emprestimoController =
                new EmprestimoController(emprestimoService, authService);
        LivroController livroController =
                new LivroController(livroService, exemplarService);

        DataInitializer.carregar(authService, exemplarService, livroService);

        new LoginView(authService, emprestimoController, livroController).exibirLogin();
    }
}
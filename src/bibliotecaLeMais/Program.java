package bibliotecaLeMais;

import bibliotecaLeMais.controller.EmprestimoController;
import bibliotecaLeMais.controller.LivroController;
import bibliotecaLeMais.service.AuthService;
import bibliotecaLeMais.service.EmprestimoService;
import bibliotecaLeMais.service.LivroService;
import bibliotecaLeMais.util.DataInitializer;
import bibliotecaLeMais.view.LoginView;


public class Program {
    public static void main(String[] args) {
        AuthService authService = new AuthService();
        EmprestimoService emprestimoService = new EmprestimoService();
        LivroService livroService = new LivroService();

        EmprestimoController emprestimoController = new EmprestimoController(emprestimoService, authService);
        LivroController livroController = new LivroController(livroService, emprestimoService);

        DataInitializer.carregar(authService, emprestimoService, livroService);

        new LoginView(authService, emprestimoController, livroController).exibirLogin();
    }
}
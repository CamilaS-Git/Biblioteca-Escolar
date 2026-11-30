package bibliotecaLeMais;

import bibliotecaLeMais.controller.EmprestimoController;
import bibliotecaLeMais.service.AuthService;
import bibliotecaLeMais.service.EmprestimoService;
import bibliotecaLeMais.util.DataInitializer;
import bibliotecaLeMais.view.LoginView;


public class Program {
    public static void main(String[] args) {
        AuthService authService = new AuthService();
        EmprestimoService emprestimoService = new EmprestimoService();
        EmprestimoController emprestimoController =
                new EmprestimoController(emprestimoService, authService);

        DataInitializer.carregar(authService, emprestimoService);

        new LoginView(authService, emprestimoController).exibirLogin();
    }
}
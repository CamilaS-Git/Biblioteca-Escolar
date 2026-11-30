package bibliotecaLeMais;

import bibliotecaLeMais.controller.EmprestimoController;
import bibliotecaLeMais.enums.Perfil;
import bibliotecaLeMais.model.Exemplar;
import bibliotecaLeMais.model.Livro;
import bibliotecaLeMais.model.Usuario;
import bibliotecaLeMais.service.AuthService;
import bibliotecaLeMais.service.EmprestimoService;
import bibliotecaLeMais.util.DataInitializer;
import bibliotecaLeMais.view.LoginView;


public class Main {
    public static void main(String[] args) {
        AuthService authService = new AuthService();
        EmprestimoService emprestimoService = new EmprestimoService();
        EmprestimoController emprestimoController =
                new EmprestimoController(emprestimoService, authService);

        DataInitializer.carregar(authService, emprestimoService);

        new LoginView(authService, emprestimoController).exibirLogin();
    }
}
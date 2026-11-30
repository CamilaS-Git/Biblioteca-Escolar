import controller.EmprestimoController;
import model.*;
import service.*;
import view.LoginView;

public class Main {
    public static void main(String[] args) {
        AuthService authService = new AuthService();
        EmprestimoService emprestimoService = new EmprestimoService();
        EmprestimoController emprestimoController = new EmprestimoController(emprestimoService, authService);

        authService.cadastrarUsuario(new Usuario(1, "Maria", "2024001", "1234", Perfil.ALUNO));
        authService.cadastrarUsuario(new Usuario(2, "Ana", "BIB001", "admin", Perfil.BIBLIOTECARIO));

        Livro livro = new Livro(1, "Dom Casmurro", "Machado de Assis");
        emprestimoService.cadastrarExemplar(new Exemplar(1, "LIV-001", livro));

        new LoginView(authService, emprestimoController).exibir();
    }
}
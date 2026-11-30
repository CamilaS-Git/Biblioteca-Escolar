package bibliotecaLeMais.view;

import bibliotecaLeMais.controller.EmprestimoController;
import bibliotecaLeMais.controller.LivroController;
import bibliotecaLeMais.enums.*;
import bibliotecaLeMais.model.Usuario;
import bibliotecaLeMais.service.AuthService;

import java.util.Scanner;

public class LoginView {
    private AuthService authService;
    private EmprestimoController emprestimoController;
    private LivroController livroController;

    public LoginView(AuthService authService, EmprestimoController emprestimoController,
                     LivroController livroController) {
        this.authService = authService;
        this.emprestimoController = emprestimoController;
        this.livroController = livroController;
    }

    public void exibirLogin() {
        Scanner scanner = new Scanner(System.in);

        System.out.println("=== BIBLIOTECA ESCOLAR ===");
        System.out.print("E-mail: ");
        String email = scanner.nextLine();
        System.out.print("Senha: ");
        String senha = scanner.nextLine();

        Usuario usuario = authService.login(email, senha);

        if (usuario == null) {
            System.out.println("E-mail ou senha inválidos.");
        } else if (usuario.getPerfil() == Perfil.ALUNO) {
            System.out.println("Bem-vindo, " + usuario.getNome() + " (aluno)");
        } else {
            System.out.println("Bem-vindo, " + usuario.getNome() + " (bibliotecário)");
            new MenuBibliotecario(emprestimoController, livroController).exibir();
        }
    }
}
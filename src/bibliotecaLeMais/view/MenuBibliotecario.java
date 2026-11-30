package bibliotecaLeMais.view;

import bibliotecaLeMais.controller.EmprestimoController;
import bibliotecaLeMais.controller.LivroController;
import bibliotecaLeMais.model.Emprestimo;
import java.util.List;
import java.util.Scanner;

public class MenuBibliotecario{
    private EmprestimoController controller;
    private LivroController livroController;
    private Scanner sc = new Scanner(System.in);

    public MenuBibliotecario(EmprestimoController controller, LivroController livroController) {
        this.controller = controller;
        this.livroController = livroController;
    }

    public void exibir() {
        int opcao;
        do {
            System.out.println("\n=== PAINEL DO BIBLIOTECÁRIO ===");
            System.out.println("1 - Emprestar");
            System.out.println("2 - Devolver");
            System.out.println("3 - Ver atrasos");
            System.out.println("4 - Ver catálogo");
            System.out.println("5 - Cadastrar livro");
            System.out.println("6 - Ver exemplares de um livro");
            System.out.println("0 - Sair");
            opcao = lerInt("Escolha: ");

            if (opcao == 1) {
                int exemplarId = lerInt("ID do exemplar: ");
                int alunoId = lerInt("ID do aluno: ");
                System.out.println(controller.emprestar(exemplarId, alunoId));
            } else if (opcao == 2) {
                int exemplarId = lerInt("ID do exemplar: ");
                System.out.println(controller.devolver(exemplarId));
            } else if (opcao == 3) {
                List<Emprestimo> atrasos = controller.atrasos();
                if (atrasos.isEmpty()) {
                    System.out.println("Nenhum empréstimo em atraso.");
                }
                for (Emprestimo e : atrasos) {
                    System.out.println(e.getExemplar().getLivro().getTitulo()
                            + " | " + e.getUsuario().getNome()
                            + " | venceu em " + e.getDataLimiteDevolver());
                }
            } else if (opcao == 4) {
                System.out.print("Buscar por título (Enter para listar tudo): ");
                String termo = sc.nextLine();
                System.out.println(livroController.listar(termo));
            } else if (opcao == 5) {
                System.out.print("Título: ");
                String titulo = sc.nextLine();
                System.out.print("Autor: ");
                String autor = sc.nextLine();
                int qtd = lerInt("Quantidade de exemplares: ");
                System.out.println(livroController.cadastrar(titulo, autor, qtd));
            } else if (opcao == 6) {
                int livroId = lerInt("ID do livro: ");
                System.out.println(livroController.listarExemplares(livroId));
            }
        } while (opcao != 0);
    }

    private int lerInt(String texto) {
        while (true) {
            System.out.print(texto);
            try {
                return Integer.parseInt(sc.nextLine());
            } catch (NumberFormatException e) {
                System.out.println("Digite um número.");
            }
        }
    }
}
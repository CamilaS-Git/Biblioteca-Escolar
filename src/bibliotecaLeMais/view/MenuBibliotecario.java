package bibliotecaLeMais.view;

import bibliotecaLeMais.controller.EmprestimoController;
import bibliotecaLeMais.model.Emprestimo;
import java.util.Scanner;

public class MenuBibliotecario {
    private EmprestimoController controller;

    public MenuBibliotecario(EmprestimoController controller) {
        this.controller = controller;
    }

    public void exibir() {
        Scanner sc = new Scanner(System.in);
        int opcao;
        do {
            System.out.println("\n=== PAINEL DO BIBLIOTECÁRIO ===");
            System.out.println("1 - Emprestar");
            System.out.println("2 - Devolver");
            System.out.println("3 - Ver atrasos");
            System.out.println("0 - Sair");
            System.out.print("Escolha: ");
            opcao = Integer.parseInt(sc.nextLine());

            if (opcao == 1) {
                System.out.print("ID do exemplar: ");
                int exemplarId = Integer.parseInt(sc.nextLine());
                System.out.print("ID do aluno: ");
                int alunoId = Integer.parseInt(sc.nextLine());
                System.out.println(controller.emprestar(exemplarId, alunoId));
            } else if (opcao == 2) {
                System.out.print("ID do exemplar: ");
                int exemplarId = Integer.parseInt(sc.nextLine());
                System.out.println(controller.devolver(exemplarId));
            } else if (opcao == 3) {
                for (Emprestimo e : controller.atrasos()) {
                    System.out.println(e.getExemplar().getLivro().getTitulo()
                            + " | " + e.getUsuario().getNome()
                            + " | venceu em " + e.getDataLimiteDevolver());
                }
            }
        } while (opcao != 0);
    }
}
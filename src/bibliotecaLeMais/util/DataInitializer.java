package bibliotecaLeMais.util;


import bibliotecaLeMais.enums.Perfil;
import bibliotecaLeMais.model.Exemplar;
import bibliotecaLeMais.model.Livro;
import bibliotecaLeMais.model.Usuario;
import bibliotecaLeMais.service.AuthService;
import bibliotecaLeMais.service.EmprestimoService;

    public class DataInitializer {

        public static void carregar(AuthService authService, EmprestimoService emprestimoService) {

            // Usuários
            authService.cadastrarUsuario(new Usuario(1, "Maria", "maria@aluno.com", "1234", Perfil.ALUNO));
            authService.cadastrarUsuario(new Usuario(2, "João", "joao@aluno.com", "1234", Perfil.ALUNO));
            authService.cadastrarUsuario(new Usuario(3, "Eryka", "eryka@gmail.com", "admin", Perfil.BIBLIOTECARIO));

            // Livros
            Livro domCasmurro = new Livro(1, "Dom Casmurro", "Machado de Assis");
            Livro capitaes = new Livro(2, "Capitães da Areia", "Jorge Amado");
            Livro vidasSecas = new Livro(3, "Vidas Secas", "Graciliano Ramos");

            // Exemplares (um livro pode ter mais de um)
            emprestimoService.cadastrarExemplar(new Exemplar(1, "LIV-001", domCasmurro));
            emprestimoService.cadastrarExemplar(new Exemplar(2, "LIV-002", domCasmurro));
            emprestimoService.cadastrarExemplar(new Exemplar(3, "LIV-003", capitaes));
            emprestimoService.cadastrarExemplar(new Exemplar(4, "LIV-004", vidasSecas));
        }
    }
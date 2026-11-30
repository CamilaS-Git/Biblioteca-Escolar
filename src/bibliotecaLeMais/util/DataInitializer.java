package bibliotecaLeMais.util;


import bibliotecaLeMais.enums.Perfil;
import bibliotecaLeMais.model.Exemplar;
import bibliotecaLeMais.model.Livro;
import bibliotecaLeMais.model.Usuario;
import bibliotecaLeMais.service.AuthService;
import bibliotecaLeMais.service.EmprestimoService;
import bibliotecaLeMais.service.LivroService;

public class DataInitializer {

    public static void carregar(AuthService authService, EmprestimoService emprestimoService,
                                LivroService livroService) {

        authService.cadastrarUsuario(new Usuario(1, "Maria", "maria@escola.com", "1234", Perfil.ALUNO));
        authService.cadastrarUsuario(new Usuario(2, "João", "joao@escola.com", "1234", Perfil.ALUNO));
        authService.cadastrarUsuario(new Usuario(3, "Ana", "ana@escola.com", "admin", Perfil.BIBLIOTECARIO));

        Livro domCasmurro = livroService.cadastrar("Dom Casmurro", "Machado de Assis");
        Livro capitaes = livroService.cadastrar("Capitães da Areia", "Jorge Amado");
        Livro vidasSecas = livroService.cadastrar("Vidas Secas", "Graciliano Ramos");

        emprestimoService.criarExemplares(domCasmurro, 2);
        emprestimoService.criarExemplares(capitaes, 1);
        emprestimoService.criarExemplares(vidasSecas, 1);
    }
}
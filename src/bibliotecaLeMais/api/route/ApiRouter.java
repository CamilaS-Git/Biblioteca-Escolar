package bibliotecaLeMais.api.route;

import bibliotecaLeMais.api.http.ApiResponse;
import bibliotecaLeMais.api.json.ApiJson;
import bibliotecaLeMais.enums.Perfil;
import bibliotecaLeMais.model.Emprestimo;
import bibliotecaLeMais.model.Exemplar;
import bibliotecaLeMais.model.Livro;
import bibliotecaLeMais.model.Reserva;
import bibliotecaLeMais.model.Usuario;
import bibliotecaLeMais.service.AuthService;
import bibliotecaLeMais.service.EmprestimoService;
import bibliotecaLeMais.service.LivroService;
import bibliotecaLeMais.service.ReservaService;

import java.util.Map;

public final class ApiRouter {
    private final AuthService authService;
    private final LivroService livroService;
    private final EmprestimoService emprestimoService;
    private final ReservaService reservaService;

    public ApiRouter(AuthService authService, LivroService livroService,
                     EmprestimoService emprestimoService, ReservaService reservaService) {
        this.authService = authService;
        this.livroService = livroService;
        this.emprestimoService = emprestimoService;
        this.reservaService = reservaService;
    }

    public ApiResponse encaminhar(String metodo, String caminho, Map<String, String> parametros) {
        if (get(metodo, caminho, "/api/health")) {
            return resposta(200, "{\"status\":\"ok\"}");
        }
        if (post(metodo, caminho, "/api/usuarios")) {
            Usuario usuario = authService.cadastrarUsuario(new Usuario(0, requerido(parametros, "nome"),
                    requerido(parametros, "email"), requerido(parametros, "senha"), Perfil.ALUNO,
                    parametros.getOrDefault("telefone", "")));
            return resposta(201, ApiJson.usuario(usuario));
        }
        if (post(metodo, caminho, "/api/usuarios/bibliotecario")) {
            Usuario usuario = authService.cadastrarBibliotecario(requerido(parametros, "nome"),
                    requerido(parametros, "email"), requerido(parametros, "senha"),
                    parametros.getOrDefault("telefone", ""), requerido(parametros, "chave"));
            return resposta(201, ApiJson.usuario(usuario));
        }
        if ("PUT".equalsIgnoreCase(metodo) && caminho.matches("/api/usuarios/\\d+")) {
            int usuarioId = inteiro(caminho.split("/")[3], "usuarioId");
            Usuario usuario = authService.atualizarPerfil(usuarioId, requerido(parametros, "nome"),
                    parametros.getOrDefault("telefone", ""));
            return resposta(200, ApiJson.usuario(usuario));
        }
        if (post(metodo, caminho, "/api/auth/login")) {
            String email = requerido(parametros, "email");
            String senha = requerido(parametros, "senha");
            Usuario usuario;
            try {
                usuario = authService.login(email, senha);
            } catch (IllegalStateException e) {
                return resposta(500, ApiJson.erro("Não foi possível efetuar o login. Tente novamente mais tarde."));
            }
            return usuario == null ? resposta(401, ApiJson.erro("E-mail ou senha inválidos."))
                    : resposta(200, ApiJson.usuario(usuario));
        }
        if (get(metodo, caminho, "/api/livros")) {
            return resposta(200, ApiJson.lista(
                    livroService.buscarLivros(parametros.get("busca")), ApiJson::livro));
        }
        if (post(metodo, caminho, "/api/livros")) {
            Livro livro = livroService.cadastrarLivro(new Livro(0, requerido(parametros, "titulo"),
                    requerido(parametros, "autor")));
            return resposta(201, ApiJson.livro(livro));
        }
        if (get(metodo, caminho, "/api/exemplares")) {
            return resposta(200, ApiJson.lista(livroService.listarExemplares(), ApiJson::exemplar));
        }
        if (postExemplares(metodo, caminho)) {
            String[] partes = caminho.split("/");
            Livro livro = livroService.buscarLivroPorId(inteiro(partes[3], "livroId"));
            if (livro == null) {
                throw new IllegalArgumentException("Livro não encontrado.");
            }
            Exemplar exemplar = livroService.cadastrarExemplar(
                    new Exemplar(0, requerido(parametros, "codigo"), livro));
            return resposta(201, ApiJson.exemplar(exemplar));
        }
        if (get(metodo, caminho, "/api/emprestimos/atrasos")) {
            return resposta(200, ApiJson.lista(emprestimoService.listarAtrasos(), ApiJson::emprestimo));
        }
        if (get(metodo, caminho, "/api/emprestimos")) {
            if (parametros.containsKey("alunoId")) {
                int alunoId = inteiro(requerido(parametros, "alunoId"), "alunoId");
                return resposta(200, ApiJson.lista(
                        emprestimoService.listarAtivosPorUsuario(alunoId), ApiJson::emprestimo));
            }
            return resposta(200, ApiJson.lista(emprestimoService.listarAtivos(), ApiJson::emprestimo));
        }
        if (post(metodo, caminho, "/api/emprestimos")) {
            Usuario aluno = buscarUsuario(inteiro(requerido(parametros, "alunoId"), "alunoId"));
            Emprestimo emprestimo = emprestimoService.emprestar(
                    inteiro(requerido(parametros, "exemplarId"), "exemplarId"), aluno);
            return resposta(201, ApiJson.emprestimo(emprestimo));
        }
        if (postAcao(metodo, caminho, "devolucao")) {
            return resposta(200, ApiJson.emprestimo(emprestimoService.devolver(idDoCaminho(caminho))));
        }
        if (postAcao(metodo, caminho, "renovacao")) {
            Usuario aluno = buscarUsuario(inteiro(requerido(parametros, "alunoId"), "alunoId"));
            return resposta(200, ApiJson.emprestimo(
                    emprestimoService.renovar(idDoCaminho(caminho), aluno)));
        }
        if (post(metodo, caminho, "/api/reservas")) {
            Usuario aluno = buscarUsuario(inteiro(requerido(parametros, "alunoId"), "alunoId"));
            Reserva reserva = reservaService.reservar(
                    inteiro(requerido(parametros, "exemplarId"), "exemplarId"), aluno);
            return resposta(201, ApiJson.reserva(reserva));
        }
        if (get(metodo, caminho, "/api/reservas")) {
            int alunoId = inteiro(requerido(parametros, "alunoId"), "alunoId");
            return resposta(200, ApiJson.lista(reservaService.listarPorUsuario(alunoId), ApiJson::reserva));
        }
        if ("DELETE".equalsIgnoreCase(metodo) && caminho.matches("/api/reservas/\\d+")) {
            int reservaId = idDoCaminho(caminho);
            Usuario aluno = buscarUsuario(inteiro(requerido(parametros, "alunoId"), "alunoId"));
            reservaService.cancelarReserva(reservaId, aluno);
            return resposta(200, "{\"mensagem\":\"Reserva cancelada.\"}");
        }
        return resposta(404, ApiJson.erro("Rota não encontrada."));
    }

    private Usuario buscarUsuario(int id) {
        Usuario usuario = authService.buscarPorId(id);
        if (usuario == null) {
            throw new IllegalArgumentException("Usuário não encontrado.");
        }
        return usuario;
    }

    private boolean get(String metodo, String caminho, String rota) {
        return "GET".equalsIgnoreCase(metodo) && rota.equals(caminho);
    }

    private boolean post(String metodo, String caminho, String rota) {
        return "POST".equalsIgnoreCase(metodo) && rota.equals(caminho);
    }

    private boolean postExemplares(String metodo, String caminho) {
        return "POST".equalsIgnoreCase(metodo) && caminho.matches("/api/livros/\\d+/exemplares");
    }

    private boolean postAcao(String metodo, String caminho, String acao) {
        return "POST".equalsIgnoreCase(metodo) && caminho.matches("/api/emprestimos/\\d+/" + acao);
    }

    private int idDoCaminho(String caminho) {
        return inteiro(caminho.split("/")[3], "exemplarId");
    }

    private String requerido(Map<String, String> parametros, String chave) {
        String valor = parametros.get(chave);
        if (valor == null || valor.trim().isEmpty()) {
            throw new IllegalArgumentException("Campo obrigatório ausente: " + chave);
        }
        return valor;
    }

    private int inteiro(String valor, String campo) {
        try {
            return Integer.parseInt(valor);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Campo inválido: " + campo);
        }
    }

    private ApiResponse resposta(int status, String corpo) {
        return new ApiResponse(status, corpo);
    }
}
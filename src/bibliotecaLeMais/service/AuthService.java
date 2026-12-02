package bibliotecaLeMais.service;

import bibliotecaLeMais.dao.UsuarioDAO;
import bibliotecaLeMais.enums.Perfil;
import bibliotecaLeMais.model.Usuario;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

public class AuthService {
    private final UsuarioDAO usuarioDAO;

    public AuthService() {
        this(new UsuarioDAO());
    }

    public AuthService(UsuarioDAO usuarioDAO) {
        this.usuarioDAO = usuarioDAO;
    }

    public Usuario cadastrarUsuario(Usuario usuario) {
        if (usuario == null || usuario.getNome() == null || usuario.getNome().trim().isEmpty()
                || usuario.getEmail() == null || usuario.getEmail().trim().isEmpty()
                || usuario.getSenha() == null || usuario.getSenha().isEmpty() || usuario.getPerfil() == null) {
            throw new IllegalArgumentException("Nome, e-mail, senha e perfil são obrigatórios.");
        }
        if (usuario.getTelefone() != null && usuario.getTelefone().length() > 30) {
            throw new IllegalArgumentException("O telefone deve ter no máximo 30 caracteres.");
        }
        return usuarioDAO.salvar(usuario);
    }

    public Usuario cadastrarBibliotecario(String nome, String email, String senha, String telefone, String chave) {
        String chaveConfigurada = System.getProperty("biblioteca.chave.bibliotecario", "");
        if (chaveConfigurada.isBlank()) {
            throw new IllegalStateException("O cadastro de bibliotecário não está habilitado.");
        }
        if (chave == null || !MessageDigest.isEqual(chaveConfigurada.getBytes(StandardCharsets.UTF_8),
                chave.getBytes(StandardCharsets.UTF_8))) {
            throw new IllegalArgumentException("Chave de cadastro de bibliotecário inválida.");
        }
        return cadastrarUsuario(new Usuario(0, nome, email, senha, Perfil.BIBLIOTECARIO, telefone));
    }

    public Usuario atualizarPerfil(int id, String nome, String telefone) {
        if (nome == null || nome.trim().isEmpty()) {
            throw new IllegalArgumentException("O nome é obrigatório.");
        }
        String telefoneNormalizado = telefone == null ? "" : telefone.trim();
        if (telefoneNormalizado.length() > 30) {
            throw new IllegalArgumentException("O telefone deve ter no máximo 30 caracteres.");
        }
        Usuario usuario = usuarioDAO.buscarPorId(id);
        if (usuario == null) {
            throw new IllegalArgumentException("Usuário não encontrado.");
        }
        usuario.setNome(nome.trim());
        usuario.setTelefone(telefoneNormalizado);
        return usuarioDAO.atualizarPerfil(usuario);
    }

    public Usuario login(String email, String senha) {
        if (email == null || senha == null) {
            return null;
        }
        return usuarioDAO.buscarPorEmailESenha(email, senha);
    }

    public Usuario buscarPorId(int id) {
        return usuarioDAO.buscarPorId(id);
    }
}
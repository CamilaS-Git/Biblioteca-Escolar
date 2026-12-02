package bibliotecaLeMais.service;

import bibliotecaLeMais.dao.UsuarioDAO;
import bibliotecaLeMais.model.Usuario;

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
        return usuarioDAO.salvar(usuario);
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
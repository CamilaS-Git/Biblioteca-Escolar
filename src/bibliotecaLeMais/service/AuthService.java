package bibliotecaLeMais.service;

import bibliotecaLeMais.model.Usuario;
import java.util.ArrayList;
import java.util.List;

public class AuthService {
    private List<Usuario> usuarios = new ArrayList<>();

    public void cadastrarUsuario(Usuario usuario) {
        usuarios.add(usuario);
    }

    public Usuario login(String matricula, String senha) {
        for (Usuario u : usuarios) {
            if (u.getMatricula().equals(matricula) && u.getSenha().equals(senha)) {
                return u;
            }
        }
        return null;
    }

    public Usuario buscarPorId(int id) {
        for (Usuario u : usuarios) {
            if (u.getId() == id) {
                return u;
            }
        }
        return null;
    }
}
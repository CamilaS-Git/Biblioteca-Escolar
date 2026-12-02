package bibliotecaLeMais.model;

import bibliotecaLeMais.enums.Perfil;

public class Usuario {
    private int id;
    private String nome;
    private String email;
    private String senha;
    private Perfil perfil;

    public Usuario(int id, String nome, String email, String senha, Perfil perfil) {
        this.id = id;
        this.nome = nome;
        this.email = email;
        this.senha = senha;
        this.perfil = perfil;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getNome() { return nome; }
    public String getEmail() { return email; }
    public String getSenha() { return senha; }
    public Perfil getPerfil() { return perfil; }
}
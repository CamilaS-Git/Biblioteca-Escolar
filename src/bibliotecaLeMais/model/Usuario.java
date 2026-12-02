package bibliotecaLeMais.model;

import bibliotecaLeMais.enums.Perfil;

public class Usuario {
    private int id;
    private String nome;
    private String email;
    private String senha;
    private Perfil perfil;
    private String telefone;

    public Usuario(int id, String nome, String email, String senha, Perfil perfil) {
        this(id, nome, email, senha, perfil, "");
    }

    public Usuario(int id, String nome, String email, String senha, Perfil perfil, String telefone) {
        this.id = id;
        this.nome = nome;
        this.email = email;
        this.senha = senha;
        this.perfil = perfil;
        this.telefone = telefone;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getEmail() { return email; }
    public String getSenha() { return senha; }
    public Perfil getPerfil() { return perfil; }
    public String getTelefone() { return telefone; }
    public void setTelefone(String telefone) { this.telefone = telefone; }
}
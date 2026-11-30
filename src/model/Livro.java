package model;

// MVC — Model: representa os dados do cadastro, sem depender da tela Swing.
public class Livro {
    private int id;
    private String nome;

    public Livro(int id, String nome) { this.id = id; this.nome = nome; }
    public int getId() { return id; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
}

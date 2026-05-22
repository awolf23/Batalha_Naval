package jogo;

public class Jogador {
    private int id;
    private String nome;
    private Tabuleiro tabuleiro;

    public Jogador(int id, String nome) {
        this.id = id;
        this.nome = nome;
        this.tabuleiro = new Tabuleiro();
    }

    /**
     * O jogador sofre um tiro
     */
    public TiroResultado sofrerTiro(int linha, int coluna) {
        return tabuleiro.sofrerTiro(linha, coluna);
    }

    /**
     * Verifica se o jogador ainda tem navios
     */
    public boolean temNavios() {
        return tabuleiro.temNavios();
    }

    // Getters
    public int getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public Tabuleiro getTabuleiro() {
        return tabuleiro;
    }
}
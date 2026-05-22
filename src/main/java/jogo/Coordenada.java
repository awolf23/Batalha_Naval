package jogo;

public class Coordenada {
    private char coluna; // A-J (coluna é a letra)
    private int linha; // 1-10 (linha é o número)

    public Coordenada(String coordenada) {
        // Exemplo: "D4" ou "A10"
        if (coordenada.length() < 2 || coordenada.length() > 3) {
            throw new IllegalArgumentException("Coordenada inválida: " + coordenada);
        }

        this.coluna = Character.toUpperCase(coordenada.charAt(0));

        try {
            this.linha = Integer.parseInt(coordenada.substring(1));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Linha inválida: " + coordenada.substring(1));
        }

        validar();
    }

    public Coordenada(char coluna, int linha) {
        this.coluna = Character.toUpperCase(coluna);
        this.linha = linha;
        validar();
    }

    private void validar() {
        if (coluna < 'A' || coluna > 'J') {
            throw new IllegalArgumentException("Coluna deve ser A-J");
        }
        if (linha < 1 || linha > 10) {
            throw new IllegalArgumentException("Linha deve ser 1-10");
        }
    }

    /**
     * Retorna o índice da linha (0-9)
     */
    public int getLinha() {
        return linha - 1;
    }

    /**
     * Retorna o índice da coluna (0-9)
     */
    public int getColuna() {
        return coluna - 'A';
    }

    /**
     * Retorna a coordenada em formato string (A1, B5, etc)
     */
    @Override
    public String toString() {
        return "" + coluna + linha;
    }
}
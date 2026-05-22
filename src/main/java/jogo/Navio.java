package jogo;

public class Navio {

    private int tamanho;
    private boolean[] posicoes; // true = acertado, false = intacto

    public Navio(int tamanho) {
        this.tamanho = tamanho;
        this.posicoes = new boolean[tamanho];
        // Inicializa tudo como false (intacto)
    }

    /**
     * Sofre um tiro. Retorna o resultado.
     */
    public TiroResultado sofrerTiro() {
        // Procura a primeira posição não acertada
        for (int i = 0; i < posicoes.length; i++) {
            if (!posicoes[i]) {
                posicoes[i] = true; // Marca como acertada

                if (afundado()) {
                    return getTiroResultadoAfundado();
                } else {
                    return getTiroResultadoAcertado();
                }
            }
        }
        // Se chegou aqui, todas as posições já tinham sido acertadas
        return null;
    }

    /**
     * Verifica se o navio foi completamente afundado
     */
    public boolean afundado() {
        for (boolean acertado : posicoes) {
            if (!acertado) {
                return false;
            }
        }
        return true;
    }

    /**
     * Retorna o resultado correto baseado no tamanho
     */
    private TiroResultado getTiroResultadoAcertado() {
        return switch(tamanho) {
            case 2 -> TiroResultado.ACERTOU_2CANOS;
            case 3 -> TiroResultado.ACERTOU_3CANOS;
            case 4 -> TiroResultado.ACERTOU_4CANOS;
            case 5 -> TiroResultado.ACERTOU_5CANOS;
            default -> null;
        };
    }

    private TiroResultado getTiroResultadoAfundado() {
        return switch(tamanho) {
            case 1 -> TiroResultado.AFUNDOU_1CANO;
            case 2 -> TiroResultado.AFUNDOU_2CANOS;
            case 3 -> TiroResultado.AFUNDOU_3CANOS;
            case 4 -> TiroResultado.AFUNDOU_4CANOS;
            case 5 -> TiroResultado.AFUNDOU_5CANOS;
            default -> null;
        };
    }

    // Getters
    public int getTamanho() {
        return tamanho;
    }

    public boolean[] getPosicoes() {
        return posicoes;
    }
}
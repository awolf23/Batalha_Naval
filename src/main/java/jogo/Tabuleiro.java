public class Tabuleiro {

    private int[][] grelha;
    private Navio[] navios;
    private static final int TAMANHO = 10;
    private int numNavios = 0;

    public Tabuleiro() {
        this.grelha = new int[TAMANHO][TAMANHO];
        this.navios = new Navio[11]; // 4×1 cano, 3×2 canos, 2×3 canos, 1×4 canos, 1×5 canos
    }

    /**
     * Coloca um navio no tabuleiro
     */
    public boolean colocarNavio(Navio navio, int linha, int coluna, boolean horizontal) {
        // Valida se cabe e não sobrepõe
        if (!validarColocacao(navio, linha, coluna, horizontal)) {
            return false;
        }

        // Marca no grid
        int tamanho = navio.getTamanho();
        if (horizontal) {
            for (int c = coluna; c < coluna + tamanho; c++) {
                grelha[linha][c] = numNavios + 1; // ID do navio (1-11)
            }
        } else {
            for (int r = linha; r < linha + tamanho; r++) {
                grelha[r][coluna] = numNavios + 1;
            }
        }

        navios[numNavios] = navio;
        numNavios++;
        return true;
    }

    /**
     * Valida se o navio cabe e não sobrepõe
     */
    private boolean validarColocacao(Navio navio, int linha, int coluna, boolean horizontal) {
        int tamanho = navio.getTamanho();

        // Verifica se sai do tabuleiro
        if (horizontal && coluna + tamanho > TAMANHO) return false;
        if (!horizontal && linha + tamanho > TAMANHO) return false;

        // Verifica se há sobreposição
        if (horizontal) {
            for (int c = coluna; c < coluna + tamanho; c++) {
                if (grelha[linha][c] != 0) return false;
            }
        } else {
            for (int r = linha; r < linha + tamanho; r++) {
                if (grelha[r][coluna] != 0) return false;
            }
        }

        return true;
    }

    /**
     * Processa um tiro no tabuleiro
     */
    public TiroResultado sofrerTiro(int linha, int coluna) {
        // Verifica se já foi atirado aqui
        if (grelha[linha][coluna] < 0) {
            return TiroResultado.AGUA; // Já foi marcado
        }

        // Se não há navio
        if (grelha[linha][coluna] == 0) {
            grelha[linha][coluna] = -1; // Marca como água
            return TiroResultado.AGUA;
        }

        // Há um navio
        int navioId = grelha[linha][coluna];
        Navio navio = navios[navioId - 1];

        TiroResultado resultado = navio.sofrerTiro();
        grelha[linha][coluna] = -2; // Marca como acertado

        return resultado;
    }

    /**
     * Verifica se ainda há navios não afundados
     */
    public boolean temNavios() {
        for (int i = 0; i < numNavios; i++) {
            if (!navios[i].afundado()) {
                return true;
            }
        }
        return false;
    }

    public int[][] getGrelha() {
        return grelha;
    }

    public Navio[] getNavios() {
        return navios;
    }
}
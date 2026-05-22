package jogo;

public class Tabuleiro {

    private int[][] grelha;
    private int[][] grelhaOriginal;
    private Navio[] navios;
    private static final int TAMANHO = 10;
    private int numNavios = 0;

    public Tabuleiro() {
        this.grelha = new int[TAMANHO][TAMANHO];
        this.grelhaOriginal = new int[TAMANHO][TAMANHO];
        this.navios = new Navio[11];
        inicializarNavios();
    }

    public Tabuleiro(int[][] grelhaPreenchida) {
        this.grelha = new int[TAMANHO][TAMANHO];
        this.grelhaOriginal = new int[TAMANHO][TAMANHO];
        this.navios = new Navio[11];
        numNavios = 0;
        for (int r = 0; r < TAMANHO; r++)
            for (int c = 0; c < TAMANHO; c++) {
                this.grelha[r][c] = grelhaPreenchida[r][c];
                this.grelhaOriginal[r][c] = grelhaPreenchida[r][c];
            }
        reconstruirNavios();
    }

    public Tabuleiro(int[][] original, int[][] atual) {
        this.grelha = new int[TAMANHO][TAMANHO];
        this.grelhaOriginal = new int[TAMANHO][TAMANHO];
        this.navios = new Navio[11];
        numNavios = 0;
        for (int r = 0; r < TAMANHO; r++)
            for (int c = 0; c < TAMANHO; c++) {
                this.grelha[r][c] = original[r][c];
                this.grelhaOriginal[r][c] = original[r][c];
            }
        reconstruirNavios();
        for (int r = 0; r < TAMANHO; r++)
            for (int c = 0; c < TAMANHO; c++)
                if (atual[r][c] < 0) sofrerTiro(r, c);
    }

    public void copiarDe(Tabuleiro outro) {
        int[][] outraGrelha = outro.getGrelha();
        int[][] outraOriginal = outro.getGrelhaOriginal();
        for (int r = 0; r < TAMANHO; r++)
            for (int c = 0; c < TAMANHO; c++) {
                this.grelha[r][c] = outraGrelha[r][c];
                this.grelhaOriginal[r][c] = outraOriginal[r][c];
            }
        Navio[] outrosNavios = outro.getNavios();
        for (int i = 0; i < this.navios.length && i < outrosNavios.length; i++) {
            if (outrosNavios[i] != null) {
                Navio orig = outrosNavios[i];
                Navio copia = new Navio(orig.getTamanho());
                boolean[] pos = orig.getPosicoes();
                for (int j = 0; j < pos.length && j < copia.getPosicoes().length; j++)
                    if (pos[j]) copia.getPosicoes()[j] = true;
                this.navios[i] = copia;
            }
        }
        this.numNavios = outro.numNavios;
    }

    private void reconstruirNavios() {
        boolean[] processados = new boolean[12];
        for (int r = 0; r < TAMANHO; r++) {
            for (int c = 0; c < TAMANHO; c++) {
                int id = grelha[r][c];
                if (id > 0 && !processados[id]) {
                    navios[id - 1] = new Navio(calcularTamanhodoNavio(id));
                    processados[id] = true;
                    numNavios++;
                }
            }
        }
    }

    private int calcularTamanhodoNavio(int navioId) {
        int t = 0;
        for (int r = 0; r < TAMANHO; r++)
            for (int c = 0; c < TAMANHO; c++)
                if (grelha[r][c] == navioId) t++;
        return Math.max(1, t);
    }

    private void inicializarNavios() {
        // Ordem: 1×5canos, 1×4canos, 2×3canos, 3×2canos, 4×1cano
        navios[0]  = new Navio(5);
        navios[1]  = new Navio(4);
        navios[2]  = new Navio(3);
        navios[3]  = new Navio(3);
        navios[4]  = new Navio(2);
        navios[5]  = new Navio(2);
        navios[6]  = new Navio(2);
        navios[7]  = new Navio(1);
        navios[8]  = new Navio(1);
        navios[9]  = new Navio(1);
        navios[10] = new Navio(1);
        numNavios  = 11;
    }

    public void colocarNaviosAleatoriamente(long seed) {
        java.util.Random rand = new java.util.Random(seed);
        int[] tamanhos = {5, 4, 3, 3, 2, 2, 2, 1, 1, 1, 1};
        for (int r = 0; r < TAMANHO; r++)
            for (int c = 0; c < TAMANHO; c++)
                grelha[r][c] = 0;

        int idx = 0;
        for (int tamanho : tamanhos) {
            if (idx >= navios.length) break;
            boolean colocado = false;
            int tentativas = 0;
            while (!colocado && tentativas < 100) {
                int linha = rand.nextInt(TAMANHO);
                int coluna = rand.nextInt(TAMANHO);
                boolean h = rand.nextBoolean();
                if (colocarNavio(navios[idx], linha, coluna, h)) {
                    colocado = true;
                    idx++;
                } else tentativas++;
            }
        }
        numNavios = 11;
        for (int r = 0; r < TAMANHO; r++)
            for (int c = 0; c < TAMANHO; c++)
                grelhaOriginal[r][c] = grelha[r][c];
    }

    /**
     * Coloca um navio no tabuleiro.
     * Se o navio não está registado no array navios[], atribui-o ao próximo
     * slot livre com o mesmo tamanho. Isto permite que o PainelPosicionamento
     * use objetos Navio criados externamente.
     */
    public boolean colocarNavio(Navio navio, int linha, int coluna, boolean horizontal) {
        if (!validarColocacao(navio, linha, coluna, horizontal)) return false;

        int tamanho = navio.getTamanho();
        int navioId = -1;

        // Procura o navio pelo reference
        for (int i = 0; i < navios.length; i++)
            if (navios[i] == navio) { navioId = i + 1; break; }

        // Se não está registado, atribui ao próximo slot livre do mesmo tamanho
        if (navioId == -1) {
            outer:
            for (int i = 0; i < navios.length; i++) {
                if (navios[i] != null && navios[i].getTamanho() == tamanho) {
                    // Verifica se este slot já foi colocado na grelha
                    for (int r = 0; r < TAMANHO; r++)
                        for (int c = 0; c < TAMANHO; c++)
                            if (grelha[r][c] == i + 1) continue outer;
                    // Slot livre — regista o navio aqui
                    navios[i] = navio;
                    navioId = i + 1;
                    break;
                }
            }
        }

        if (navioId == -1) return false;

        if (horizontal)
            for (int c = coluna; c < coluna + tamanho; c++) grelha[linha][c] = navioId;
        else
            for (int r = linha; r < linha + tamanho; r++) grelha[r][coluna] = navioId;

        return true;
    }

    private boolean validarColocacao(Navio navio, int linha, int coluna, boolean horizontal) {
        int tamanho = navio.getTamanho();
        if (horizontal && coluna + tamanho > TAMANHO) return false;
        if (!horizontal && linha + tamanho > TAMANHO) return false;
        if (horizontal) {
            for (int c = coluna; c < coluna + tamanho; c++)
                if (grelha[linha][c] != 0) return false;
        } else {
            for (int r = linha; r < linha + tamanho; r++)
                if (grelha[r][coluna] != 0) return false;
        }
        return true;
    }

    public TiroResultado sofrerTiro(int linha, int coluna) {
        if (linha < 0 || linha >= TAMANHO || coluna < 0 || coluna >= TAMANHO) return null;
        if (grelha[linha][coluna] < 0) return null; // já atingido
        if (grelha[linha][coluna] == 0) {
            grelha[linha][coluna] = -1;
            return TiroResultado.AGUA;
        }
        int navioId = grelha[linha][coluna];
        Navio navio = navios[navioId - 1];
        TiroResultado resultado = navio.sofrerTiro();
        grelha[linha][coluna] = -2;
        return resultado;
    }

    public boolean temNavios() {
        for (int i = 0; i < numNavios; i++)
            if (navios[i] != null && !navios[i].afundado()) return true;
        return false;
    }

    public int[][] getGrelha()         { return grelha; }
    public int[][] getGrelhaOriginal() { return grelhaOriginal; }
    public Navio[] getNavios()         { return navios; }

    public int[][] getMapaNavios() {
        int[][] mapa = new int[TAMANHO][TAMANHO];
        for (int r = 0; r < TAMANHO; r++)
            for (int c = 0; c < TAMANHO; c++)
                if (grelha[r][c] > 0) mapa[r][c] = grelha[r][c];
        return mapa;
    }
}
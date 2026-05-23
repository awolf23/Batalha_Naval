package jogo;

/**
 * Representa o tabuleiro de jogo 10×10 de um jogador.
 *
 * A grelha usa inteiros para codificar o estado de cada célula:
 *   > 0  → ID do navio que ocupa a célula (1–11), ainda não atingido
 *     0  → célula vazia, nunca atingida
 *    -1  → água — célula vazia que foi atingida
 *    -2  → acerto — célula de navio que foi atingida
 *
 * Mantém duas grelhas:
 *   - grelha         → estado atual (com tiros registados)
 *   - grelhaOriginal → estado antes de qualquer tiro (usado nos saves)
 */
public class Tabuleiro {

    private int[][] grelha;
    private int[][] grelhaOriginal;
    private Navio[] navios;
    private static final int TAMANHO = 10;
    private int numNavios = 0;

    /** Cria um tabuleiro vazio com os 11 navios pré-inicializados. */
    public Tabuleiro() {
        this.grelha = new int[TAMANHO][TAMANHO];
        this.grelhaOriginal = new int[TAMANHO][TAMANHO];
        this.navios = new Navio[11];
        inicializarNavios();
    }

    /**
     * Reconstrói o tabuleiro a partir de uma grelha serializada.
     * Usado quando o servidor recebe o tabuleiro posicionado pelo cliente.
     * A grelhaOriginal é definida igual à grelha recebida (sem tiros).
     */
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

    /**
     * Restaura um tabuleiro a partir de um save.
     *
     * @param original grelha antes de qualquer tiro (posições dos navios intactos)
     * @param atual    grelha com o estado atual (inclui -1 e -2 para tiros feitos)
     *
     * Começa do estado original (navios intactos) e reproduz os tiros
     * registados em 'atual', garantindo que os objetos Navio ficam
     * com o número correto de acertos.
     */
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
        // Reproduz os tiros já efetuados para restaurar o estado completo
        for (int r = 0; r < TAMANHO; r++)
            for (int c = 0; c < TAMANHO; c++)
                if (atual[r][c] < 0) sofrerTiro(r, c);
    }

    /**
     * Copia o estado de outro tabuleiro para este.
     * Usado pela GameLogic ao receber os tabuleiros posicionados pelos clientes.
     */
    public void copiarDe(Tabuleiro outro) {
        int[][] outraGrelha = outro.getGrelha();
        int[][] outraOriginal = outro.getGrelhaOriginal();
        for (int r = 0; r < TAMANHO; r++)
            for (int c = 0; c < TAMANHO; c++) {
                this.grelha[r][c] = outraGrelha[r][c];
                this.grelhaOriginal[r][c] = outraOriginal[r][c];
            }
        // Copia os objetos Navio com o estado de acertos preservado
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

    /**
     * Reconstrói o array de navios a partir da grelha.
     * Cada ID positivo na grelha corresponde a um navio — cria um Navio
     * com o tamanho calculado pela contagem de células com esse ID.
     */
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

    /** Conta quantas células da grelha têm o navioId dado. */
    private int calcularTamanhodoNavio(int navioId) {
        int t = 0;
        for (int r = 0; r < TAMANHO; r++)
            for (int c = 0; c < TAMANHO; c++)
                if (grelha[r][c] == navioId) t++;
        return Math.max(1, t);
    }

    /**
     * Cria os 11 navios pré-definidos nas posições do array.
     * O ID na grelha corresponde ao índice + 1:
     *   ID 1  → navios[0]  → 5 canos
     *   ID 2  → navios[1]  → 4 canos
     *   ID 3-4→ navios[2-3]→ 3 canos (×2)
     *   ID 5-7→ navios[4-6]→ 2 canos (×3)
     *   ID 8-11→navios[7-10]→1 cano  (×4)
     */
    private void inicializarNavios() {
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

    /**
     * Coloca os 11 navios em posições aleatórias determinadas pela seed.
     * A mesma seed produz sempre o mesmo layout — útil para testes.
     * Guarda a grelhaOriginal após colocar todos os navios.
     */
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
        // Guarda o estado original (antes de qualquer tiro) para os saves
        for (int r = 0; r < TAMANHO; r++)
            for (int c = 0; c < TAMANHO; c++)
                grelhaOriginal[r][c] = grelha[r][c];
    }

    /**
     * Coloca um navio na posição indicada.
     *
     * Se o navio não está registado em navios[], atribui-o ao próximo slot
     * livre com o mesmo tamanho. Isto permite que PainelPosicionamento use
     * objetos Navio criados externamente sem precisar de os pré-registar.
     *
     * @return true se colocado com sucesso, false se fora dos limites ou sobreposição
     */
    public boolean colocarNavio(Navio navio, int linha, int coluna, boolean horizontal) {
        if (!validarColocacao(navio, linha, coluna, horizontal)) return false;

        int tamanho = navio.getTamanho();
        int navioId = -1;

        // Primeiro tenta encontrar o navio pelo reference no array
        for (int i = 0; i < navios.length; i++)
            if (navios[i] == navio) { navioId = i + 1; break; }

        // Se não está registado, encontra o próximo slot livre com o mesmo tamanho
        if (navioId == -1) {
            outer:
            for (int i = 0; i < navios.length; i++) {
                if (navios[i] != null && navios[i].getTamanho() == tamanho) {
                    for (int r = 0; r < TAMANHO; r++)
                        for (int c = 0; c < TAMANHO; c++)
                            if (grelha[r][c] == i + 1) continue outer; // slot já usado
                    navios[i] = navio;
                    navioId = i + 1;
                    break;
                }
            }
        }

        if (navioId == -1) return false; // sem slots disponíveis para este tamanho

        if (horizontal)
            for (int c = coluna; c < coluna + tamanho; c++) grelha[linha][c] = navioId;
        else
            for (int r = linha; r < linha + tamanho; r++) grelha[r][coluna] = navioId;

        return true;
    }

    /** Verifica se o navio cabe na posição sem sair dos limites nem sobrepor outro. */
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

    /**
     * Regista um tiro na célula indicada e devolve o resultado.
     *
     * @return AGUA se a célula estava vazia, resultado do navio se acertou,
     *         null se a célula já foi atingida anteriormente ou fora dos limites
     */
    public TiroResultado sofrerTiro(int linha, int coluna) {
        if (linha < 0 || linha >= TAMANHO || coluna < 0 || coluna >= TAMANHO) return null;
        if (grelha[linha][coluna] < 0) return null; // já atingido — tiro duplicado
        if (grelha[linha][coluna] == 0) {
            grelha[linha][coluna] = -1; // marca água
            return TiroResultado.AGUA;
        }
        // Acertou num navio — notifica o objeto Navio e marca a célula
        int navioId = grelha[linha][coluna];
        Navio navio = navios[navioId - 1];
        TiroResultado resultado = navio.sofrerTiro();
        grelha[linha][coluna] = -2; // marca acerto
        return resultado;
    }

    /** @return true se ainda existe pelo menos um navio não afundado. */
    public boolean temNavios() {
        for (int i = 0; i < numNavios; i++)
            if (navios[i] != null && !navios[i].afundado()) return true;
        return false;
    }

    /** Grelha atual com tiros registados (valores negativos para células atingidas). */
    public int[][] getGrelha()         { return grelha; }

    /** Grelha original sem tiros — usada para serializar os saves. */
    public int[][] getGrelhaOriginal() { return grelhaOriginal; }

    public Navio[] getNavios()         { return navios; }

    /**
     * Devolve apenas as células com navios intactos (valores > 0).
     * Usado para enviar o mapa de navios ao cliente no início do jogo.
     */
    public int[][] getMapaNavios() {
        int[][] mapa = new int[TAMANHO][TAMANHO];
        for (int r = 0; r < TAMANHO; r++)
            for (int c = 0; c < TAMANHO; c++)
                if (grelha[r][c] > 0) mapa[r][c] = grelha[r][c];
        return mapa;
    }
}
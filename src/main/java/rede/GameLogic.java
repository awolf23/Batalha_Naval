package rede;

import jogo.*;

/**
 * Árbitro do jogo de Batalha Naval.
 * <p>
 * Responsabilidades:
 * - Gerir os tabuleiros dos dois jogadores
 * - Controlar de quem é a vez e quantos tiros foram feitos no turno
 * - Processar tiros e devolver o resultado
 * - Detectar o fim do jogo
 * <p>
 * Cada turno tem 3 tiros. Após o 3º tiro passa ao adversário e a ronda incrementa.
 * O jogador inicial é escolhido aleatoriamente.
 */
public class GameLogic {

    private Jogador[] jogadores;  // índices 1 e 2 (índice 0 não usado)
    private int jogadorTurno;     // 1 ou 2 — de quem é a vez
    private int tirosNoTurno;     // quantos tiros foram feitos no turno atual (0–3)
    private int ronda = 1;        // número da ronda atual
    private static final int TIROS_POR_TURNO = 3;
    private boolean jogoTerminou;
    private int vencedor;         // 1 ou 2, ou -1 se o jogo ainda não terminou

    /**
     * Cria uma nova partida com os tabuleiros posicionados pelos clientes.
     * O jogador inicial é sorteado aleatoriamente.
     */
    public GameLogic(Tabuleiro tabuleiro1, Tabuleiro tabuleiro2) {
        jogadores = new Jogador[3];
        jogadores[1] = new Jogador(1, "Jogador 1");
        jogadores[2] = new Jogador(2, "Jogador 2");

        // Copia os tabuleiros posicionados para os jogadores
        jogadores[1].getTabuleiro().copiarDe(tabuleiro1);
        jogadores[2].getTabuleiro().copiarDe(tabuleiro2);

        jogadorTurno = (Math.random() < 0.5) ? 1 : 2;
        tirosNoTurno = 0;
        jogoTerminou = false;
        vencedor = -1;
    }

    /**
     * Restaura o estado do jogo a partir de um save.
     * Chamado após criar o GameLogic com os tabuleiros do save,
     * para repor o turno, tiros já feitos e ronda corretos.
     */
    public void restaurarEstado(int turno, int tirosNoTurno, int ronda) {
        this.jogadorTurno = turno;
        this.tirosNoTurno = tirosNoTurno;
        this.ronda = ronda;
    }

    /**
     * Processa um tiro do jogador ativo no tabuleiro do adversário.
     * <p>
     * Após cada tiro verifica se o adversário foi derrotado.
     * Quando o jogador usa os 3 tiros do turno, passa a vez ao adversário.
     *
     * @param coordenada string no formato "A1"–"J10"
     * @return resultado do tiro, ou null se coordenada inválida ou jogo terminado
     */
    public TiroResultado processarTiro(String coordenada) {
        if (jogoTerminou) return null;

        int adversario = (jogadorTurno == 1) ? 2 : 1;

        try {
            Coordenada coord = new Coordenada(coordenada);
            TiroResultado resultado = jogadores[adversario].getTabuleiro()
                    .sofrerTiro(coord.getLinha(), coord.getColuna());

            if (resultado != null) {
                tirosNoTurno++;

                // Verifica se o adversário foi completamente derrotado
                if (!jogadores[adversario].temNavios()) {
                    jogoTerminou = true;
                    vencedor = jogadorTurno;
                }

                // Após 3 tiros passa a vez ao adversário
                if (tirosNoTurno >= TIROS_POR_TURNO) mudarTurno();

                return resultado;
            }
        } catch (Exception e) {
            System.err.println("Coordenada inválida: " + coordenada);
        }

        return null; // tiro duplicado ou coordenada inválida
    }

    /**
     * Alterna o jogador ativo, reseta os tiros do turno e incrementa a ronda.
     */
    private void mudarTurno() {
        jogadorTurno = (jogadorTurno == 1) ? 2 : 1;
        tirosNoTurno = 0;
        ronda++;
    }

    // ── Getters ───────────────────────────────────────────────────────

    /**
     * @return o Jogador com o número dado (1 ou 2), ou null se inválido.
     */
    public Jogador getJogador(int n) {
        return (n >= 1 && n <= 2) ? jogadores[n] : null;
    }

    /**
     * @return número do jogador cujo turno é agora (1 ou 2).
     */
    public int getJogadorTurno() {
        return jogadorTurno;
    }

    /**
     * @return quantos tiros foram feitos no turno atual.
     */
    public int getTirosNoTurno() {
        return tirosNoTurno;
    }

    /**
     * @return número da ronda atual.
     */
    public int getRonda() {
        return ronda;
    }

    /**
     * @return quantos tiros o jogador ativo ainda tem disponíveis.
     */
    public int getTirosRestantes() {
        return TIROS_POR_TURNO - tirosNoTurno;
    }

    /**
     * @return true se o jogo terminou (vitória ou rendição).
     */
    public boolean jogoTerminou() {
        return jogoTerminou;
    }

    /**
     * @return número do jogador vencedor (1 ou 2), ou -1 se o jogo ainda decorre.
     */
    public int getVencedor() {
        return vencedor;
    }
}
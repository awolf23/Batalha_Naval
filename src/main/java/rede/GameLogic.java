package rede;

import jogo.*;

public class GameLogic {
    private Jogador[] jogadores;
    private int jogadorTurno;
    private int tirosNoTurno;
    private int ronda = 1;
    private static final int TIROS_POR_TURNO = 3;
    private boolean jogoTerminou;
    private int vencedor;

    public GameLogic(Tabuleiro tabuleiro1, Tabuleiro tabuleiro2) {
        jogadores = new Jogador[3];
        jogadores[1] = new Jogador(1, "Jogador 1");
        jogadores[2] = new Jogador(2, "Jogador 2");
        jogadores[1].getTabuleiro().copiarDe(tabuleiro1);
        jogadores[2].getTabuleiro().copiarDe(tabuleiro2);
        jogadorTurno = (Math.random() < 0.5) ? 1 : 2;
        tirosNoTurno = 0;
        jogoTerminou = false;
        vencedor = -1;
    }

    /** Restaura estado após carregar save. */
    public void restaurarEstado(int turno, int tirosNoTurno, int ronda) {
        this.jogadorTurno = turno;
        this.tirosNoTurno = tirosNoTurno;
        this.ronda = ronda;
    }

    public TiroResultado processarTiro(String coordenada) {
        if (jogoTerminou) return null;
        int adversario = (jogadorTurno == 1) ? 2 : 1;
        try {
            Coordenada coord = new Coordenada(coordenada);
            TiroResultado resultado = jogadores[adversario].getTabuleiro()
                    .sofrerTiro(coord.getLinha(), coord.getColuna());
            if (resultado != null) {
                tirosNoTurno++;
                if (!jogadores[adversario].temNavios()) {
                    jogoTerminou = true;
                    vencedor = jogadorTurno;
                }
                if (tirosNoTurno >= TIROS_POR_TURNO) mudarTurno();
                return resultado;
            }
        } catch (Exception e) {
            System.err.println("Coordenada inválida: " + coordenada);
        }
        return null;
    }

    private void mudarTurno() {
        jogadorTurno = (jogadorTurno == 1) ? 2 : 1;
        tirosNoTurno = 0;
        ronda++;
    }

    public Jogador getJogador(int n)   { return (n >= 1 && n <= 2) ? jogadores[n] : null; }
    public int  getJogadorTurno()      { return jogadorTurno; }
    public int  getTirosNoTurno()      { return tirosNoTurno; }
    public int  getRonda()             { return ronda; }
    public int  getTirosRestantes()    { return TIROS_POR_TURNO - tirosNoTurno; }
    public boolean jogoTerminou()      { return jogoTerminou; }
    public int  getVencedor()          { return vencedor; }
}
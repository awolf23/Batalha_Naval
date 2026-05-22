package rede;

/**
 * Valida a disposição de navios enviada pelo cliente.
 * Regras: 4×1cano, 3×2canos, 2×3canos, 1×4canos, 1×5canos.
 * Cada grupo de células com o mesmo ID deve formar uma linha reta.
 */
public class ValidadorTabuleiro {

    public static boolean validar(int[][] grelha) {
        int[] linhaMin  = new int[12]; int[] linhaMax  = new int[12];
        int[] colunaMin = new int[12]; int[] colunaMax = new int[12];
        int[] contagem  = new int[12];

        java.util.Arrays.fill(linhaMin,  10);
        java.util.Arrays.fill(colunaMin, 10);
        java.util.Arrays.fill(linhaMax,  -1);
        java.util.Arrays.fill(colunaMax, -1);

        for (int r = 0; r < 10; r++) {
            for (int c = 0; c < 10; c++) {
                int id = grelha[r][c];
                if (id < 1 || id > 11) continue;
                contagem[id]++;
                if (r < linhaMin[id])  linhaMin[id]  = r;
                if (r > linhaMax[id])  linhaMax[id]  = r;
                if (c < colunaMin[id]) colunaMin[id] = c;
                if (c > colunaMax[id]) colunaMax[id] = c;
            }
        }

        int[] porTamanho = new int[6]; // porTamanho[1..5]

        for (int id = 1; id <= 11; id++) {
            if (contagem[id] == 0) continue;

            boolean h = linhaMin[id] == linhaMax[id];   // horizontal
            boolean v = colunaMin[id] == colunaMax[id]; // vertical

            // Tem de ser uma linha reta
            if (!h && !v) {
                System.err.println("Validação: navio " + id + " não é linha reta");
                return false;
            }

            // O span tem de corresponder ao número de células
            int tam = contagem[id];
            if (h && (colunaMax[id] - colunaMin[id] + 1 != tam)) {
                System.err.println("Validação: navio " + id + " horizontal tem células em falta");
                return false;
            }
            if (v && !h && (linhaMax[id] - linhaMin[id] + 1 != tam)) {
                System.err.println("Validação: navio " + id + " vertical tem células em falta");
                return false;
            }

            if (tam < 1 || tam > 5) {
                System.err.println("Validação: navio " + id + " tamanho inválido: " + tam);
                return false;
            }
            porTamanho[tam]++;
        }

        // Verifica contagens: 4×1, 3×2, 2×3, 1×4, 1×5
        boolean ok = porTamanho[1] == 4 && porTamanho[2] == 3
                && porTamanho[3] == 2 && porTamanho[4] == 1 && porTamanho[5] == 1;

        if (!ok) System.err.println("Validação: contagens erradas — " +
                porTamanho[1] + "×1, " + porTamanho[2] + "×2, " +
                porTamanho[3] + "×3, " + porTamanho[4] + "×4, " + porTamanho[5] + "×5");

        return ok;
    }
}
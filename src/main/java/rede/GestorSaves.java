package rede;

import java.io.*;
import java.time.*;
import java.time.format.*;
import java.util.*;

/**
 * Gere os ficheiros de jogo guardado no servidor.
 * <p>
 * Cada save é um ficheiro de texto em saves/gameId.txt,
 * com pares chave=valor por linha. O ID é gerado aleatoriamente
 * no formato "g_XXXX" (4 dígitos hexadecimais).
 * <p>
 * Conteúdo do ficheiro:
 * ID, DATA, NOME1, NOME2   — metadados
 * TURNO, RONDA, TIROS      — estado do jogo
 * ORIG1, ORIG2             — grelhas originais (antes de qualquer tiro)
 * ATUAL1, ATUAL2           — grelhas atuais (com tiros registados)
 * <p>
 * As duas grelhas por jogador permitem restaurar corretamente navios
 * parcialmente atingidos — a original dá os tamanhos, a atual os acertos.
 */
public class GestorSaves {

    private static final String DIR = "saves";

    /**
     * Guarda o estado completo do jogo num ficheiro novo.
     *
     * @return ID do save gerado, ou null se ocorrer erro de escrita.
     */
    public static String guardar(int[][] grelhaOriginal1, int[][] grelhaAtual1,
                                 int[][] grelhaOriginal2, int[][] grelhaAtual2,
                                 int turno, int ronda, int tirosNoTurno,
                                 String nome1, String nome2) {
        new File(DIR).mkdirs();
        String id = "g_" + String.format("%04x", (int) (Math.random() * 0xFFFF));

        try (PrintWriter pw = new PrintWriter(new FileWriter(DIR + "/" + id + ".txt"))) {
            pw.println("ID=" + id);
            pw.println("DATA=" + LocalDateTime.now()
                    .format(DateTimeFormatter.ofPattern("dd MMM HH:mm")));
            pw.println("NOME1=" + nome1);
            pw.println("NOME2=" + nome2);
            pw.println("TURNO=" + turno);
            pw.println("RONDA=" + ronda);
            pw.println("TIROS=" + tirosNoTurno);
            // Grelha original: posições dos navios antes de qualquer tiro
            pw.println("ORIG1=" + serial(grelhaOriginal1));
            // Grelha atual: inclui -1 (água) e -2 (acerto) para tiros já feitos
            pw.println("ATUAL1=" + serial(grelhaAtual1));
            pw.println("ORIG2=" + serial(grelhaOriginal2));
            pw.println("ATUAL2=" + serial(grelhaAtual2));
        } catch (IOException e) {
            System.err.println("Erro ao guardar: " + e.getMessage());
            return null;
        }
        return id;
    }

    /**
     * Carrega um save pelo ID.
     *
     * @return mapa de propriedades (chave → valor), ou null se o ficheiro não existir.
     */
    public static Map<String, String> carregar(String id) {
        File f = new File(DIR + "/" + id + ".txt");
        if (!f.exists()) return null;

        Map<String, String> m = new LinkedHashMap<>();
        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String linha;
            while ((linha = br.readLine()) != null) {
                int eq = linha.indexOf('=');
                if (eq > 0) m.put(linha.substring(0, eq), linha.substring(eq + 1));
            }
        } catch (IOException e) {
            System.err.println("Erro ao carregar: " + e.getMessage());
            return null;
        }
        return m;
    }

    /**
     * Serializa uma grelha 10×10 numa string de 100 inteiros separados por vírgula.
     * Usado para guardar no ficheiro de save e para enviar ao cliente via rede.
     */
    public static String serial(int[][] g) {
        StringBuilder sb = new StringBuilder();
        for (int[] row : g) for (int v : row) sb.append(v).append(',');
        return sb.toString();
    }

    /**
     * Desserializa uma string de inteiros separados por vírgula numa grelha 10×10.
     * Valores inválidos ficam a 0 (célula vazia).
     */
    public static int[][] deserial(String s) {
        int[][] g = new int[10][10];
        String[] v = s.split(",");
        int i = 0;
        for (int r = 0; r < 10; r++)
            for (int c = 0; c < 10; c++)
                if (i < v.length) {
                    try {
                        g[r][c] = Integer.parseInt(v[i++]);
                    } catch (NumberFormatException e) {
                    }
                }
        return g;
    }
}
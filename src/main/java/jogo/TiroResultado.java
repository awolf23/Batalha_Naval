package jogo;

public enum TiroResultado {

    AGUA("Água"),
    ACERTOU_2CANOS("Acertou navio de 2 canos"),
    ACERTOU_3CANOS("Acertou navio de 3 canos"),
    ACERTOU_4CANOS("Acertou navio de 4 canos"),
    ACERTOU_5CANOS("Acertou navio de 5 canos"),
    AFUNDOU_1CANO("Afundou navio de 1 cano"),
    AFUNDOU_2CANOS("Afundou navio de 2 canos"),
    AFUNDOU_3CANOS("Afundou navio de 3 canos"),
    AFUNDOU_4CANOS("Afundou navio de 4 canos"),
    AFUNDOU_5CANOS("Afundou navio de 5 canos");

    private final String descricao;
    TiroResultado(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }
}

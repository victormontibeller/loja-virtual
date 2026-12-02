ALTER TABLE skus
    ADD COLUMN imagens varchar(255)[] NOT NULL DEFAULT '{}',
    ADD COLUMN comprimento_peca_cm numeric(6,2),
    ADD COLUMN largura_peca_cm numeric(6,2),
    ADD COLUMN altura_peca_cm numeric(6,2),
    ADD CONSTRAINT ck_skus_galeria CHECK (
        cardinality(imagens) <= 8 AND array_position(imagens, NULL) IS NULL
    ),
    ADD CONSTRAINT ck_skus_medidas_peca CHECK (
        num_nonnulls(comprimento_peca_cm, largura_peca_cm, altura_peca_cm) = 0 OR (
            num_nonnulls(comprimento_peca_cm, largura_peca_cm, altura_peca_cm) = 3
            AND comprimento_peca_cm > 0 AND largura_peca_cm > 0 AND altura_peca_cm > 0
        )
    );

-- Vincula a circulação ao acervo institucional criado na V7.
-- As relações com obras são preservadas enquanto telas e contratos legados
-- ainda usam obra_id.

-- As chaves compostas abaixo permitem que a circulação referencie a cadeia
-- completa. Assim, não basta obra e exemplar pertencerem à mesma biblioteca:
-- o exemplar também precisa pertencer ao registro daquela obra.
ALTER TABLE registros_acervo
    ADD CONSTRAINT uk_registros_acervo_id_obra_biblioteca
        UNIQUE (id, obra_legada_id, biblioteca_id);

ALTER TABLE exemplares
    ADD CONSTRAINT uk_exemplares_id_registro_biblioteca
        UNIQUE (id, registro_acervo_id, biblioteca_id);

ALTER TABLE emprestimos
    ADD COLUMN biblioteca_id BIGINT;

ALTER TABLE emprestimos
    ADD COLUMN registro_acervo_id BIGINT;

ALTER TABLE emprestimos
    ADD COLUMN exemplar_id BIGINT;

UPDATE emprestimos
SET biblioteca_id = (
    SELECT obra.biblioteca_id
    FROM obras obra
    WHERE obra.id = emprestimos.obra_id
);

UPDATE emprestimos
SET registro_acervo_id = (
    SELECT registro.id
    FROM registros_acervo registro
    WHERE registro.obra_legada_id = emprestimos.obra_id
      AND registro.biblioteca_id = emprestimos.biblioteca_id
);

UPDATE emprestimos
SET exemplar_id = (
    SELECT MIN(exemplar.id)
    FROM exemplares exemplar
    WHERE exemplar.registro_acervo_id = emprestimos.registro_acervo_id
      AND exemplar.biblioteca_id = emprestimos.biblioteca_id
);

ALTER TABLE emprestimos
    ALTER COLUMN biblioteca_id SET NOT NULL;

ALTER TABLE emprestimos
    ALTER COLUMN registro_acervo_id SET NOT NULL;

ALTER TABLE emprestimos
    ALTER COLUMN exemplar_id SET NOT NULL;

ALTER TABLE emprestimos
    ADD CONSTRAINT fk_emprestimos_biblioteca
        FOREIGN KEY (biblioteca_id) REFERENCES bibliotecas (id);

ALTER TABLE emprestimos
    ADD CONSTRAINT fk_emprestimos_registro_obra_biblioteca
        FOREIGN KEY (registro_acervo_id, obra_id, biblioteca_id)
        REFERENCES registros_acervo (id, obra_legada_id, biblioteca_id);

ALTER TABLE emprestimos
    ADD CONSTRAINT fk_emprestimos_exemplar_registro_biblioteca
        FOREIGN KEY (exemplar_id, registro_acervo_id, biblioteca_id)
        REFERENCES exemplares (id, registro_acervo_id, biblioteca_id);

CREATE INDEX idx_emprestimos_biblioteca_data
    ON emprestimos (biblioteca_id, data_emprestimo);

CREATE INDEX idx_emprestimos_exemplar_status
    ON emprestimos (exemplar_id, status);

ALTER TABLE reservas
    ADD COLUMN biblioteca_id BIGINT;

ALTER TABLE reservas
    ADD COLUMN registro_acervo_id BIGINT;

UPDATE reservas
SET biblioteca_id = (
    SELECT obra.biblioteca_id
    FROM obras obra
    WHERE obra.id = reservas.obra_id
);

UPDATE reservas
SET registro_acervo_id = (
    SELECT registro.id
    FROM registros_acervo registro
    WHERE registro.obra_legada_id = reservas.obra_id
      AND registro.biblioteca_id = reservas.biblioteca_id
);

ALTER TABLE reservas
    ALTER COLUMN biblioteca_id SET NOT NULL;

ALTER TABLE reservas
    ALTER COLUMN registro_acervo_id SET NOT NULL;

ALTER TABLE reservas
    ADD CONSTRAINT fk_reservas_biblioteca
        FOREIGN KEY (biblioteca_id) REFERENCES bibliotecas (id);

ALTER TABLE reservas
    ADD CONSTRAINT fk_reservas_registro_obra_biblioteca
        FOREIGN KEY (registro_acervo_id, obra_id, biblioteca_id)
        REFERENCES registros_acervo (id, obra_legada_id, biblioteca_id);

CREATE INDEX idx_reservas_biblioteca_criado_em
    ON reservas (biblioteca_id, criado_em);

CREATE INDEX idx_reservas_registro_status
    ON reservas (registro_acervo_id, status);

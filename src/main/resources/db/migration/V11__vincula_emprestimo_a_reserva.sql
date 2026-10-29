-- Preserva a origem dos empréstimos criados a partir de reservas aprovadas.
-- A data efetiva continua em emprestimos.data_emprestimo, permitindo que
-- políticas futuras calculem prazos a partir da retirada real.

ALTER TABLE emprestimos
    ADD COLUMN reserva_id BIGINT;

ALTER TABLE emprestimos
    ADD CONSTRAINT fk_emprestimo_reserva
        FOREIGN KEY (reserva_id) REFERENCES reservas (id);

ALTER TABLE emprestimos
    ADD CONSTRAINT uk_emprestimo_reserva
        UNIQUE (reserva_id);

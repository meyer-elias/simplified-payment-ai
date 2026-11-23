-- Dados de demonstração. Os códigos 4 (comum) e 15 (lojista) batem com o exemplo do desafio:
--   POST /transfer {"value": 100.0, "payer": 4, "payee": 15}
INSERT INTO usuarios (id, codigo, nome, documento, email, tipo)
VALUES ('00000000-0000-0000-0000-000000000001', 1, 'Ana Souza', '52998224725', 'ana@exemplo.com', 'COMUM'),
       ('00000000-0000-0000-0000-000000000002', 2, 'Bruno Lima', '11144477735', 'bruno@exemplo.com', 'COMUM'),
       ('00000000-0000-0000-0000-000000000004', 4, 'Carla Dias', '12345678909', 'carla@exemplo.com', 'COMUM'),
       ('00000000-0000-0000-0000-000000000015', 15, 'Mercado Bom Preço', '11222333000181', 'mercado@exemplo.com', 'LOJISTA'),
       ('00000000-0000-0000-0000-000000000016', 16, 'Padaria Pão Quente', '11444777000161', 'padaria@exemplo.com', 'LOJISTA');

SELECT setval(pg_get_serial_sequence('usuarios', 'codigo'), (SELECT max(codigo) FROM usuarios));

INSERT INTO carteiras (id, usuario_id, tipo_conta, saldo_disponivel)
VALUES ('10000000-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000000001', 'COMUM', 500.00),
       ('10000000-0000-0000-0000-000000000002', '00000000-0000-0000-0000-000000000002', 'COMUM', 50.00),
       ('10000000-0000-0000-0000-000000000004', '00000000-0000-0000-0000-000000000004', 'COMUM', 1000.00),
       ('10000000-0000-0000-0000-000000000015', '00000000-0000-0000-0000-000000000015', 'LOJISTA', 0.00),
       ('10000000-0000-0000-0000-000000000016', '00000000-0000-0000-0000-000000000016', 'LOJISTA', 250.00);

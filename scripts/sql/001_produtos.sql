-- Aplicar explicitamente no banco desejado antes de usar os repositories.
BEGIN;
CREATE TABLE produto_tipo (
    id_produto_tipo BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nome TEXT NOT NULL CHECK (btrim(nome) <> ''),
    ativo CHAR(1) NOT NULL CHECK (ativo IN ('S', 'N'))
);
CREATE TABLE produto (
    id_produto BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nome TEXT NOT NULL CHECK (btrim(nome) <> ''),
    descricao TEXT,
    id_produto_tipo BIGINT NOT NULL REFERENCES produto_tipo(id_produto_tipo),
    unidade TEXT NOT NULL CHECK (btrim(unidade) <> ''),
    preco NUMERIC NOT NULL CHECK (preco >= 0 AND preco < 'Infinity'::numeric),
    custo NUMERIC NOT NULL CHECK (custo >= 0 AND custo < 'Infinity'::numeric),
    codigo TEXT NOT NULL UNIQUE CHECK (btrim(codigo) <> '')
);
COMMIT;

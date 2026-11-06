-- All checks and updates run in one Flyway/PostgreSQL transaction.
-- Never include a CPF or an affected record in migration error messages.
LOCK TABLE clientes IN SHARE ROW EXCLUSIVE MODE;

DO $$
DECLARE
  cpf_normalizado text;
  soma integer;
  primeiro integer;
  segundo integer;
BEGIN
  IF EXISTS (
    SELECT 1 FROM clientes
    WHERE cpf_cnpj IS NOT NULL AND btrim(cpf_cnpj) <> ''
      AND cpf_cnpj !~ '^([0-9]{11}|[0-9]{3}\.[0-9]{3}\.[0-9]{3}-[0-9]{2})$'
  ) THEN
    RAISE EXCEPTION 'CPF_MIGRACAO_INVALIDO: corrigir os documentos invalidos por procedimento administrativo antes de reaplicar a migracao.';
  END IF;

  FOR cpf_normalizado IN
    SELECT translate(cpf_cnpj, '.-', '') FROM clientes
    WHERE cpf_cnpj IS NOT NULL AND btrim(cpf_cnpj) <> ''
  LOOP
    IF cpf_normalizado ~ '^([0-9])\1{10}$' THEN
      RAISE EXCEPTION 'CPF_MIGRACAO_INVALIDO: corrigir os documentos invalidos por procedimento administrativo antes de reaplicar a migracao.';
    END IF;
    SELECT sum(substring(cpf_normalizado FROM i FOR 1)::integer * (11 - i))
      INTO soma FROM generate_series(1, 9) AS i;
    primeiro := CASE WHEN soma % 11 < 2 THEN 0 ELSE 11 - soma % 11 END;
    SELECT sum(substring(cpf_normalizado FROM i FOR 1)::integer * (12 - i))
      INTO soma FROM generate_series(1, 10) AS i;
    segundo := CASE WHEN soma % 11 < 2 THEN 0 ELSE 11 - soma % 11 END;
    IF primeiro <> substring(cpf_normalizado FROM 10 FOR 1)::integer
        OR segundo <> substring(cpf_normalizado FROM 11 FOR 1)::integer THEN
      RAISE EXCEPTION 'CPF_MIGRACAO_INVALIDO: corrigir os documentos invalidos por procedimento administrativo antes de reaplicar a migracao.';
    END IF;
  END LOOP;

  IF EXISTS (
    SELECT 1 FROM clientes
    WHERE cpf_cnpj IS NOT NULL AND btrim(cpf_cnpj) <> ''
    GROUP BY translate(cpf_cnpj, '.-', '') HAVING count(*) > 1
  ) THEN
    RAISE EXCEPTION 'CPF_MIGRACAO_COLISAO: resolver documentos duplicados por procedimento administrativo antes de reaplicar a migracao; nenhum cadastro foi apagado ou mesclado.';
  END IF;
END $$;

UPDATE clientes
SET cpf_cnpj = CASE WHEN btrim(cpf_cnpj) = '' THEN NULL ELSE translate(cpf_cnpj, '.-', '') END
WHERE cpf_cnpj IS NOT NULL;

-- V1 already provides UNIQUE(cpf_cnpj), including arbitration of concurrent writes.
ALTER TABLE clientes ADD CONSTRAINT clientes_cpf_canonico_check
  CHECK (cpf_cnpj IS NULL OR cpf_cnpj ~ '^[0-9]{11}$');

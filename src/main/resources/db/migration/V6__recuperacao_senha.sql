ALTER TABLE usuarios ADD COLUMN versao_sessao bigint NOT NULL DEFAULT 0;

CREATE TABLE recuperacoes_senha (
 id uuid PRIMARY KEY,
 usuario_id bigint REFERENCES usuarios(id),
 token_hash varchar(64) NOT NULL UNIQUE,
 versao_sessao bigint NOT NULL,
 criado_em timestamp with time zone NOT NULL,
 expira_em timestamp with time zone NOT NULL,
 encerrada_em timestamp with time zone
);
CREATE INDEX recuperacao_usuario_idx ON recuperacoes_senha(usuario_id);
CREATE INDEX recuperacao_expiracao_idx ON recuperacoes_senha(expira_em);

CREATE TABLE emails_pendentes (
 id uuid PRIMARY KEY,
 recuperacao_id uuid REFERENCES recuperacoes_senha(id),
 payload_cifrado text,
 estado varchar(20) NOT NULL,
 tentativas integer NOT NULL DEFAULT 0,
 proxima_tentativa timestamp with time zone NOT NULL,
 lease_ate timestamp with time zone,
 lease_token uuid,
 expira_em timestamp with time zone NOT NULL,
 ultimo_erro varchar(60)
);
CREATE INDEX email_proxima_tentativa_idx ON emails_pendentes(estado, proxima_tentativa);
CREATE INDEX email_recuperacao_idx ON emails_pendentes(recuperacao_id);

CREATE TABLE limites_recuperacao (
 chave varchar(100) PRIMARY KEY,
 inicio timestamp with time zone NOT NULL,
 ultimo_permitido timestamp with time zone,
 quantidade integer NOT NULL DEFAULT 0
);

-- Inicialização de um schema novo. O Flyway cria e seleciona o schema configurado.

CREATE TABLE perfil (
                          id UUID DEFAULT gen_random_uuid() PRIMARY KEY,
                          nome VARCHAR(100) NOT NULL,
                          chave VARCHAR(100) NOT NULL,
                          descricao VARCHAR(255),
                          ativo BOOLEAN NOT NULL DEFAULT TRUE,
                          created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                          updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                          CONSTRAINT uk_profiles_key UNIQUE (chave)
);

INSERT INTO perfil (
    id,
    nome,
    chave,
    descricao,
    ativo
)
VALUES (
        'a747e317-12b2-4e97-82ac-d583ea704141',
           'ADMIN',
           'ADMIN',
           'Perfil de administrador do sistema',
           TRUE
       );

CREATE TABLE usuario (
                       id UUID DEFAULT gen_random_uuid() PRIMARY KEY,
                       cpf VARCHAR(11) UNIQUE NOT NULL,
                       password VARCHAR(255) NOT NULL,
                       name VARCHAR(150) NOT NULL,
                       profile_id UUID NOT NULL,
                       active BOOLEAN NOT NULL DEFAULT TRUE,
                       CONSTRAINT fk_users_profile
                           FOREIGN KEY (profile_id)
                            REFERENCES perfil (id)
);


CREATE TABLE recurso (
                           id UUID DEFAULT gen_random_uuid() PRIMARY KEY,
                           nome VARCHAR(100) NOT NULL,
                           chave VARCHAR(100) NOT NULL,
                           descricao VARCHAR(255),
                           ativo BOOLEAN NOT NULL DEFAULT TRUE,
                           created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                           updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                           CONSTRAINT uk_resources_key UNIQUE (chave)
);


INSERT INTO recurso
(id, nome, chave, descricao, ativo, created_at, updated_at)
VALUES('f66f9494-0f1d-460d-a29c-288b99a5ca44'::uuid, 'Usuario', 'USUARIO', 'Gerenciamento de usuários', true, '2026-08-20 10:56:02.237', '2026-08-20 10:56:02.237');
INSERT INTO recurso
(id, nome, chave, descricao, ativo, created_at, updated_at)
VALUES('380664a0-be26-44c5-b54e-3016e36c076c'::uuid, 'Perfil', 'PERFIL', 'Gerenciamento de perfies', true, '2026-08-20 10:56:02.237', '2026-08-20 10:56:02.237');
INSERT INTO recurso
(id, nome, chave, descricao, ativo, created_at, updated_at)
VALUES('6670892a-3b3c-42a5-b7f8-6008367632e2'::uuid, 'Permissoes', 'PERMISSOES', 'Gerenciamento de permissões', true, '2026-08-20 10:56:02.237', '2026-08-20 10:56:02.237');
INSERT INTO recurso
(id, nome, chave, descricao, ativo, created_at, updated_at)
VALUES('99258ad9-42d6-44ae-a9bb-4177bec0b837'::uuid, 'Recurso', 'RECURSO', 'Gerenciamento de recursos', true, '2026-08-20 10:56:02.237', '2026-08-20 10:56:02.237');

CREATE TABLE permissao (
                             id UUID DEFAULT gen_random_uuid() PRIMARY KEY,
                             nome VARCHAR(100) NOT NULL,
                             chave VARCHAR(50) NOT NULL,
                             descricao VARCHAR(255),
                             ativo BOOLEAN NOT NULL DEFAULT TRUE,
                             created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                             updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                             CONSTRAINT uk_permissions_key UNIQUE (chave)
);

INSERT INTO permissao (
    id,
    nome,
    chave,
    descricao
)
VALUES
    (
     '948ee5dc-e134-44df-a0a6-cc5e02524e18',
        'Visualizar',
        'VIEW',
        'Permite visualizar o recurso'
    ),
    (
     'bf29ea49-b5d5-4f10-8ce7-bd01aa32172b',
        'Criar',
        'CREATE',
        'Permite criar registros do recurso'
    ),
    (
     '63a8171b-67c3-4b6b-b69e-6ad2d09fe04d',
        'Atualizar',
        'UPDATE',
        'Permite atualizar registros do recurso'
    ),
    (
     '42d0a8ac-11f5-4435-a1c6-bf810a56f4f2',
        'Deletar',
        'DELETE',
        'Permite deletar registros do recurso'
    );

 CREATE TABLE perfil_recurso (
                                   id UUID DEFAULT gen_random_uuid() PRIMARY KEY,
                                   perfil_id UUID NOT NULL,
                                   recurso_id UUID NOT NULL,
                                   created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                   CONSTRAINT fk_perfil_recurso_perfil
                                       FOREIGN KEY (perfil_id)
                                           REFERENCES perfil (id),
                                   CONSTRAINT fk_perfil_recurso_recurso
                                       FOREIGN KEY (recurso_id)
                                           REFERENCES recurso (id),
                                   CONSTRAINT uk_perfil_recurso
                                       UNIQUE (perfil_id, recurso_id)
);

 INSERT INTO perfil_recurso
 (id, perfil_id, recurso_id, created_at)
 VALUES('c368acbf-af77-4513-a9e9-48f8831f7ac1'::uuid, 'a747e317-12b2-4e97-82ac-d583ea704141'::uuid, 'f66f9494-0f1d-460d-a29c-288b99a5ca44'::uuid, '2026-08-20 18:36:40.527');
 INSERT INTO perfil_recurso
 (id, perfil_id, recurso_id, created_at)
 VALUES('4f48133e-2cc5-425f-9a1a-4a8de5cb038c'::uuid, 'a747e317-12b2-4e97-82ac-d583ea704141'::uuid, '380664a0-be26-44c5-b54e-3016e36c076c'::uuid, '2026-08-20 17:18:55.458');
 INSERT INTO perfil_recurso
 (id, perfil_id, recurso_id, created_at)
 VALUES('be6bf59b-88d1-4f9b-8ac0-3eb5d6bd4668'::uuid, 'a747e317-12b2-4e97-82ac-d583ea704141'::uuid, '99258ad9-42d6-44ae-a9bb-4177bec0b837'::uuid, '2026-08-20 17:18:55.458');
 INSERT INTO perfil_recurso
 (id, perfil_id, recurso_id, created_at)
 VALUES('d1e80411-a511-4b85-b904-49e02c98b76e'::uuid, 'a747e317-12b2-4e97-82ac-d583ea704141'::uuid, '6670892a-3b3c-42a5-b7f8-6008367632e2'::uuid, '2026-08-20 17:18:55.458');

CREATE TABLE perfil_recurso_permissao (
                                                perfil_recurso_id UUID NOT NULL,
                                                permissao_id UUID NOT NULL,
                                                created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                                CONSTRAINT pk_perfil_recurso_permissao
                                                    PRIMARY KEY (
                                                                 perfil_recurso_id,
                                                                 permissao_id
                                                        ),
                                                CONSTRAINT fk_prp_perfil_recurso
                                                    FOREIGN KEY (perfil_recurso_id)
                                                        REFERENCES perfil_recurso (id)
                                                        ON DELETE CASCADE,
                                                CONSTRAINT fk_prp_permissao
                                                    FOREIGN KEY (permissao_id)
                                                        REFERENCES permissao (id)
  );

INSERT INTO perfil_recurso_permissao
(perfil_recurso_id, permissao_id, created_at)
VALUES('c368acbf-af77-4513-a9e9-48f8831f7ac1'::uuid, '948ee5dc-e134-44df-a0a6-cc5e02524e18'::uuid, '2026-08-25 14:50:51.418');
INSERT INTO perfil_recurso_permissao
(perfil_recurso_id, permissao_id, created_at)
VALUES('4f48133e-2cc5-425f-9a1a-4a8de5cb038c'::uuid, 'bf29ea49-b5d5-4f10-8ce7-bd01aa32172b'::uuid, '2026-08-25 14:50:51.418');
INSERT INTO perfil_recurso_permissao
(perfil_recurso_id, permissao_id, created_at)
VALUES('be6bf59b-88d1-4f9b-8ac0-3eb5d6bd4668'::uuid, '63a8171b-67c3-4b6b-b69e-6ad2d09fe04d'::uuid, '2026-08-25 14:50:51.418');
INSERT INTO perfil_recurso_permissao
(perfil_recurso_id, permissao_id, created_at)
VALUES('d1e80411-a511-4b85-b904-49e02c98b76e'::uuid, '42d0a8ac-11f5-4435-a1c6-bf810a56f4f2'::uuid, '2026-08-25 14:50:51.418');
INSERT INTO perfil_recurso_permissao
(perfil_recurso_id, permissao_id, created_at)
VALUES('c368acbf-af77-4513-a9e9-48f8831f7ac1'::uuid, 'bf29ea49-b5d5-4f10-8ce7-bd01aa32172b'::uuid, '2026-08-25 14:50:51.418');
INSERT INTO perfil_recurso_permissao
(perfil_recurso_id, permissao_id, created_at)
VALUES('c368acbf-af77-4513-a9e9-48f8831f7ac1'::uuid, '63a8171b-67c3-4b6b-b69e-6ad2d09fe04d'::uuid, '2026-08-25 14:50:51.418');
INSERT INTO perfil_recurso_permissao
(perfil_recurso_id, permissao_id, created_at)
VALUES('c368acbf-af77-4513-a9e9-48f8831f7ac1'::uuid, '42d0a8ac-11f5-4435-a1c6-bf810a56f4f2'::uuid, '2026-08-25 14:50:51.418');
INSERT INTO perfil_recurso_permissao
(perfil_recurso_id, permissao_id, created_at)
VALUES('4f48133e-2cc5-425f-9a1a-4a8de5cb038c'::uuid, '948ee5dc-e134-44df-a0a6-cc5e02524e18'::uuid, '2026-08-25 14:50:51.418');
INSERT INTO perfil_recurso_permissao
(perfil_recurso_id, permissao_id, created_at)
VALUES('4f48133e-2cc5-425f-9a1a-4a8de5cb038c'::uuid, '42d0a8ac-11f5-4435-a1c6-bf810a56f4f2'::uuid, '2026-08-25 14:50:51.418');
INSERT INTO perfil_recurso_permissao
(perfil_recurso_id, permissao_id, created_at)
VALUES('4f48133e-2cc5-425f-9a1a-4a8de5cb038c'::uuid, '63a8171b-67c3-4b6b-b69e-6ad2d09fe04d'::uuid, '2026-08-25 14:50:51.418');
INSERT INTO perfil_recurso_permissao
(perfil_recurso_id, permissao_id, created_at)
VALUES('d1e80411-a511-4b85-b904-49e02c98b76e'::uuid, 'bf29ea49-b5d5-4f10-8ce7-bd01aa32172b'::uuid, '2026-08-25 14:50:51.418');
INSERT INTO perfil_recurso_permissao
(perfil_recurso_id, permissao_id, created_at)
VALUES('d1e80411-a511-4b85-b904-49e02c98b76e'::uuid, '948ee5dc-e134-44df-a0a6-cc5e02524e18'::uuid, '2026-08-25 14:50:51.418');
INSERT INTO perfil_recurso_permissao
(perfil_recurso_id, permissao_id, created_at)
VALUES('d1e80411-a511-4b85-b904-49e02c98b76e'::uuid, '63a8171b-67c3-4b6b-b69e-6ad2d09fe04d'::uuid, '2026-08-25 14:50:51.418');
INSERT INTO perfil_recurso_permissao
(perfil_recurso_id, permissao_id, created_at)
VALUES('be6bf59b-88d1-4f9b-8ac0-3eb5d6bd4668'::uuid, '42d0a8ac-11f5-4435-a1c6-bf810a56f4f2'::uuid, '2026-08-25 14:50:51.418');
INSERT INTO perfil_recurso_permissao
(perfil_recurso_id, permissao_id, created_at)
VALUES('be6bf59b-88d1-4f9b-8ac0-3eb5d6bd4668'::uuid, '948ee5dc-e134-44df-a0a6-cc5e02524e18'::uuid, '2026-08-25 14:50:51.418');
INSERT INTO perfil_recurso_permissao
(perfil_recurso_id, permissao_id, created_at)
VALUES('be6bf59b-88d1-4f9b-8ac0-3eb5d6bd4668'::uuid, 'bf29ea49-b5d5-4f10-8ce7-bd01aa32172b'::uuid, '2026-08-25 14:50:51.418');

ALTER TABLE usuario RENAME COLUMN name TO nome;
ALTER TABLE usuario RENAME COLUMN password TO senha;
ALTER TABLE usuario RENAME COLUMN active TO ativo;
ALTER TABLE usuario RENAME COLUMN profile_id TO perfil_id;


INSERT INTO recurso (nome, chave, descricao, ativo)
VALUES ('Dashboard', 'DASHBOARD', 'Visualização do resumo de usuários e perfis', true)
;

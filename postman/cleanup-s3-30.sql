-- Limpa os dados que a coleção Postman deixa na base de demonstração (S3-30 e S3-38).
-- A API não tem pedidos DELETE, por isso a limpeza faz-se na base de dados.
--
-- Cada corrida cria estudantes, contextos e utilizadores com números e nomes únicos (levam a hora da corrida),
-- por isso a coleção pode correr várias vezes seguidas sem limpar. Limpar só serve para a base não crescer.
--
-- Só apaga dados de teste, pelos prefixos que a coleção usa. Os estudantes e utilizadores do perfil demo
-- (DEMO001 a DEMO023, demo.sa, demo.docente1, ...) não são tocados.
--
-- Uso, a partir da raiz do projeto (pede a palavra-passe do MySQL):
--   mysql -u root -p studymatch_demo < postman/cleanup-s3-30.sql

-- 1. contextos de teste: apagam também as gerações, os grupos e os membros (ON DELETE CASCADE)
DELETE FROM grouping_context WHERE name LIKE 'PMF-%';

-- 2. estudantes de teste: apagam também as notas e as ligações aos contextos (ON DELETE CASCADE)
DELETE FROM student
WHERE number LIKE 'PMF%'
   OR number LIKE 'PMS%'
   OR number LIKE 'PMP%'
   OR number LIKE 'PMI%'
   OR number LIKE 'SEC%';

-- 3. utilizadores criados pelos testes de segurança
DELETE FROM app_user WHERE username LIKE 'sec.docente.%';

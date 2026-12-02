-- O docente que criou o contexto passa a ser o seu "dono".
-- Fica a NULL nos contextos que já existiam: esses não têm dono.
ALTER TABLE grouping_context
  ADD COLUMN owner_user_id BIGINT NULL;

-- A coluna aponta para um utilizador.
-- Se o utilizador for apagado, o contexto mantém-se, mas fica sem dono.
ALTER TABLE grouping_context
  ADD CONSTRAINT fk_grouping_context_owner
    FOREIGN KEY (owner_user_id) REFERENCES app_user (id)
      ON DELETE SET NULL;

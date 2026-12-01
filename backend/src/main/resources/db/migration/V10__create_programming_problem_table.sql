-- Dados próprios dos problemas de Programação.
-- O enunciado, o nível (1 a 4) e a variante ficam na tabela question.
CREATE TABLE programming_problem (
                                   question_id  VARCHAR(60)  NOT NULL PRIMARY KEY,
                                   signature    VARCHAR(300) NOT NULL,
                                   method_name  VARCHAR(60)  NOT NULL,
  -- exemplos visíveis e testes ocultos, guardados em JSON
                                   examples     TEXT         NOT NULL,
                                   hidden_tests TEXT         NOT NULL,

                                   CONSTRAINT fk_programming_problem_question
                                     FOREIGN KEY (question_id) REFERENCES question(id) ON DELETE CASCADE
);

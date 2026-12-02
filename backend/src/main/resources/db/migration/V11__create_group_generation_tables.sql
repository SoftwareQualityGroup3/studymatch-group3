-- Uma geração é uma execução do agrupamento num contexto.
CREATE TABLE group_generation (
  id                  BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
  grouping_context_id BIGINT       NOT NULL,
  generated_at        TIMESTAMP(6) NOT NULL,
  strategy            VARCHAR(50)  NOT NULL,
  CONSTRAINT fk_group_generation_context
    FOREIGN KEY (grouping_context_id) REFERENCES grouping_context (id) ON DELETE CASCADE
);

CREATE TABLE student_group (
  id            BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  generation_id BIGINT NOT NULL,
  group_number  INT    NOT NULL,
  score         INT    NOT NULL,
  explanation   JSON   NOT NULL,
  CONSTRAINT uk_student_group_number UNIQUE (generation_id, group_number),
  CONSTRAINT uk_student_group_generation UNIQUE (id, generation_id),
  CONSTRAINT chk_student_group_score CHECK (score BETWEEN 0 AND 100),
  CONSTRAINT fk_student_group_generation
    FOREIGN KEY (generation_id) REFERENCES group_generation (id) ON DELETE CASCADE
);

CREATE TABLE student_group_member (
  id            BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  generation_id BIGINT NOT NULL,
  group_id      BIGINT NOT NULL,
  student_id    BIGINT NOT NULL,
  -- um estudante só pode estar num grupo em cada geração
  CONSTRAINT uk_group_member_generation_student UNIQUE (generation_id, student_id),
  -- garante que o grupo pertence mesmo à geração indicada
  CONSTRAINT fk_group_member_group
    FOREIGN KEY (group_id, generation_id)
      REFERENCES student_group (id, generation_id) ON DELETE CASCADE,
  CONSTRAINT fk_group_member_student
    FOREIGN KEY (student_id) REFERENCES student (id)
);

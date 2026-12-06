package pt.studymatch.security;

import pt.studymatch.domain.Role;

/** Quem faz o pedido nos testes de segurança (S3-27). */
enum Who {
    ESTUDANTE_A("mx-est-a", Role.ESTUDANTE),
    ESTUDANTE_B("mx-est-b", Role.ESTUDANTE),
    DOCENTE_DONO("mx-doc-dono", Role.DOCENTE),
    DOCENTE_OUTRO("mx-doc-outro", Role.DOCENTE),
    SERVICOS("mx-servicos", Role.SERVICOS_ACADEMICOS);

    final String username;
    final Role role;

    Who(String username, Role role) {
        this.username = username;
        this.role = role;
    }
}

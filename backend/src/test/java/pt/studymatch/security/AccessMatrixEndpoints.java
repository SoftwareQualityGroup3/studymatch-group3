package pt.studymatch.security;

import java.util.List;
import java.util.Set;

/**
 * As operações da matriz de acesso do ADR-006, usadas pelos dois testes da matriz:
 * AccessMatrixWebMvcTest (só a camada web, com os serviços simulados, sem base de dados)
 * e AccessMatrixIntegrationTest (a aplicação inteira, com MySQL).
 *
 * Os pedidos com corpo levam um corpo válido, porque o Spring valida o corpo antes de a
 * segurança do método ser avaliada: com um corpo inválido o resultado seria 400, não 403.
 */
final class AccessMatrixEndpoints {

    /**
     * @param allowed   quem a segurança deixa passar
     * @param status    o que a operação devolve a quem é permitido, com os dados do teste de integração
     * @param webStatus o que devolve a quem é permitido com os serviços simulados (200, ou 201 se cria)
     */
    record Endpoint(String method, String url, String body, Set<Who> allowed, int status, int webStatus) {

        Endpoint(String method, String url, String body, Set<Who> allowed, int status) {
            this(method, url, body, allowed, status, status);
        }

        @Override
        public String toString() {
            return method + " " + url;
        }
    }

    private static final Set<Who> ALL = SecurityIntegrationTestSupport.ALL;
    private static final Set<Who> ONLY_SERVICOS = Set.of(Who.SERVICOS);
    private static final Set<Who> ONLY_STUDENT_A = Set.of(Who.ESTUDANTE_A);
    private static final Set<Who> A_OR_SERVICOS = Set.of(Who.ESTUDANTE_A, Who.SERVICOS);
    // o docente dono tem o estudante A no seu contexto
    private static final Set<Who> A_OWNER_OR_SERVICOS =
        Set.of(Who.ESTUDANTE_A, Who.DOCENTE_DONO, Who.SERVICOS);
    private static final Set<Who> TEACHERS = Set.of(Who.DOCENTE_DONO, Who.DOCENTE_OUTRO);
    private static final Set<Who> TEACHERS_OR_SERVICOS =
        Set.of(Who.DOCENTE_DONO, Who.DOCENTE_OUTRO, Who.SERVICOS);
    private static final Set<Who> OWNER_OR_SERVICOS = Set.of(Who.DOCENTE_DONO, Who.SERVICOS);
    private static final Set<Who> OWNER = Set.of(Who.DOCENTE_DONO);

    private AccessMatrixEndpoints() {
    }

    static List<Endpoint> all() {
        return List.of(
            new Endpoint("GET", "/api/me", null, ALL, 200),
            new Endpoint("GET", "/api/course-units", null, ALL, 200),
            new Endpoint("POST", "/api/users", """
                {"username": "mx-criado", "password": "segredo123", "role": "DOCENTE"}""",
                ONLY_SERVICOS, 201),

            new Endpoint("POST", "/api/students", """
                {"number": "MX-NEW", "name": "Novo", "course": "Curso MX", "curricularYear": 1}""",
                ONLY_SERVICOS, 201),
            new Endpoint("PUT", "/api/students/{a}", """
                {"number": "MX-A", "name": "Estudante MX A", "course": "Curso MX", "curricularYear": 1}""",
                ONLY_SERVICOS, 200),
            new Endpoint("GET", "/api/students", null, TEACHERS_OR_SERVICOS, 200),
            new Endpoint("GET", "/api/students/{a}", null, A_OWNER_OR_SERVICOS, 200),
            new Endpoint("GET", "/api/students/{a}/profile", null, A_OWNER_OR_SERVICOS, 200),
            new Endpoint("GET", "/api/students/{b}", null, Set.of(Who.ESTUDANTE_B, Who.SERVICOS), 200),

            new Endpoint("GET", "/api/students/{a}/records", null, A_OR_SERVICOS, 200),
            // PROG1 vem da migração V4, por isso a UC existe
            new Endpoint("POST", "/api/students/{a}/records", """
                {"courseUnitCode": "PROG1", "grade": 15, "academicYear": "2024/25", "semester": 1}""",
                ONLY_SERVICOS, 201),

            new Endpoint("GET", "/api/students/{a}/self-assessment", null, A_OR_SERVICOS, 200),
            new Endpoint("PUT", "/api/students/{a}/self-assessment", """
                {"programming": 3}""", ONLY_STUDENT_A, 200),

            new Endpoint("GET", "/api/students/{a}/tests", null, ONLY_STUDENT_A, 200),
            // sem Docker (o CodeRunner é simulado como indisponível): iniciar Programação dá 503
            new Endpoint("POST", "/api/students/{a}/tests/PROGRAMMING", null, ONLY_STUDENT_A, 503, 200),
            // ainda não há sessão de teste: 404
            new Endpoint("GET", "/api/students/{a}/tests/PROGRAMMING", null, ONLY_STUDENT_A, 404, 200),
            new Endpoint("PUT", "/api/students/{a}/tests/PROGRAMMING/answer", """
                {"position": 1, "answer": "A"}""", ONLY_STUDENT_A, 404, 200),
            new Endpoint("PUT", "/api/students/{a}/tests/PROGRAMMING/code", """
                {"position": 1, "code": "int x = 1;"}""", ONLY_STUDENT_A, 404, 200),

            new Endpoint("POST", "/api/grouping-contexts", """
                {"name": "mx-novo-contexto", "studentIds": [{a}]}""", TEACHERS, 201),
            new Endpoint("GET", "/api/grouping-contexts", null, TEACHERS_OR_SERVICOS, 200),
            new Endpoint("GET", "/api/grouping-contexts/{ctx}", null, OWNER_OR_SERVICOS, 200),
            // contexto criado antes da V9, sem dono: só os Serviços Académicos
            new Endpoint("GET", "/api/grouping-contexts/{ownerless}", null, ONLY_SERVICOS, 200),
            new Endpoint("PUT", "/api/grouping-contexts/{ctx}/students", """
                {"studentIds": [{a}]}""", OWNER, 200),
            // o contexto só tem 1 estudante: não dá para formar grupos de 4 ou 5 (422)
            new Endpoint("POST", "/api/grouping-contexts/{ctx}/generate", null, OWNER, 422, 201),
            new Endpoint("GET", "/api/grouping-contexts/{ctx}/generations", null, OWNER_OR_SERVICOS, 200),
            // geração inexistente: a política deixa passar os docentes e a resposta é 404
            new Endpoint("GET", "/api/generations/999999999", null, TEACHERS_OR_SERVICOS, 404, 200),
            new Endpoint("GET", "/api/me/groups", null, Set.of(Who.ESTUDANTE_A, Who.ESTUDANTE_B), 200));
    }
}

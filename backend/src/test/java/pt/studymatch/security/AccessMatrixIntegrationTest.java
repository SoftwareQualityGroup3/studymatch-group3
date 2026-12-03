package pt.studymatch.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.test.web.servlet.MvcResult;

/**
 * Matriz de acesso do ADR-006: cada papel × cada operação.
 * - Sem credenciais: 401 com o corpo de erro da API.
 * - Papel ou dono errado: 403 (e nunca 404 a esconder o recurso).
 * - Quem é permitido: não é bloqueado pela segurança (o que a operação devolve a seguir
 *   é testado nos testes de cada controller).
 *
 * Os pedidos com corpo levam um corpo válido, porque o Spring valida o corpo antes de a
 * segurança do método ser avaliada: com um corpo inválido o resultado seria 400, não 403.
 */
class AccessMatrixIntegrationTest extends SecurityIntegrationTestSupport {

    record Endpoint(String method, String url, String body, Set<Who> allowed) {

        @Override
        public String toString() {
            return method + " " + url;
        }
    }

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

    static List<Endpoint> endpoints() {
        return List.of(
            new Endpoint("GET", "/api/me", null, ALL),
            new Endpoint("GET", "/api/course-units", null, ALL),
            new Endpoint("POST", "/api/users", """
                {"username": "mx-criado", "password": "segredo123", "role": "DOCENTE"}""",
                ONLY_SERVICOS),

            new Endpoint("POST", "/api/students", """
                {"number": "MX-NEW", "name": "Novo", "course": "Curso MX", "curricularYear": 1}""",
                ONLY_SERVICOS),
            new Endpoint("PUT", "/api/students/{a}", """
                {"number": "MX-A", "name": "Estudante MX A", "course": "Curso MX", "curricularYear": 1}""",
                ONLY_SERVICOS),
            new Endpoint("GET", "/api/students", null, TEACHERS_OR_SERVICOS),
            new Endpoint("GET", "/api/students/{a}", null, A_OWNER_OR_SERVICOS),
            new Endpoint("GET", "/api/students/{a}/profile", null, A_OWNER_OR_SERVICOS),
            new Endpoint("GET", "/api/students/{b}", null, Set.of(Who.ESTUDANTE_B, Who.SERVICOS)),

            new Endpoint("GET", "/api/students/{a}/records", null, A_OR_SERVICOS),
            new Endpoint("POST", "/api/students/{a}/records", """
                {"courseUnitCode": "MX-UC", "grade": 15, "academicYear": "2024/25", "semester": 1}""",
                ONLY_SERVICOS),

            new Endpoint("GET", "/api/students/{a}/self-assessment", null, A_OR_SERVICOS),
            new Endpoint("PUT", "/api/students/{a}/self-assessment", """
                {"programming": 3}""", ONLY_STUDENT_A),

            new Endpoint("GET", "/api/students/{a}/tests", null, ONLY_STUDENT_A),
            new Endpoint("POST", "/api/students/{a}/tests/PROGRAMMING", null, ONLY_STUDENT_A),
            new Endpoint("GET", "/api/students/{a}/tests/PROGRAMMING", null, ONLY_STUDENT_A),
            new Endpoint("PUT", "/api/students/{a}/tests/PROGRAMMING/answer", """
                {"position": 1, "answer": "A"}""", ONLY_STUDENT_A),
            new Endpoint("PUT", "/api/students/{a}/tests/PROGRAMMING/code", """
                {"position": 1, "code": "int x = 1;"}""", ONLY_STUDENT_A),

            new Endpoint("POST", "/api/grouping-contexts", """
                {"name": "mx-novo-contexto", "studentIds": [{a}]}""", TEACHERS),
            new Endpoint("GET", "/api/grouping-contexts", null, TEACHERS_OR_SERVICOS),
            new Endpoint("GET", "/api/grouping-contexts/{ctx}", null, OWNER_OR_SERVICOS),
            // contexto criado antes da V9, sem dono: só os Serviços Académicos
            new Endpoint("GET", "/api/grouping-contexts/{ownerless}", null, ONLY_SERVICOS),
            new Endpoint("PUT", "/api/grouping-contexts/{ctx}/students", """
                {"studentIds": [{a}]}""", OWNER),
            new Endpoint("POST", "/api/grouping-contexts/{ctx}/generate", null, OWNER),
            new Endpoint("GET", "/api/grouping-contexts/{ctx}/generations", null, OWNER_OR_SERVICOS),
            // geração inexistente: a política deixa passar os docentes (a resposta é 404)
            new Endpoint("GET", "/api/generations/999999999", null, TEACHERS_OR_SERVICOS),
            new Endpoint("GET", "/api/me/groups", null, Set.of(Who.ESTUDANTE_A, Who.ESTUDANTE_B)));
    }

    static Stream<Arguments> endpointsAndUsers() {
        return endpoints().stream()
            .flatMap(endpoint -> Stream.of(Who.values())
                .map(who -> Arguments.of(endpoint, who)));
    }

    @ParameterizedTest(name = "{0} como {1}")
    @MethodSource("endpointsAndUsers")
    void eachRoleGetsTheExpectedAccess(Endpoint endpoint, Who who) throws Exception {
        MvcResult result = perform(
            build(endpoint.method(), endpoint.url(), endpoint.body()).with(as(who)));

        if (endpoint.allowed().contains(who)) {
            assertFalse(blockedBySecurity(result),
                who + " devia poder fazer " + endpoint + ", mas foi bloqueado");
        } else {
            assertNotNull(result, who + " não devia chegar à lógica de " + endpoint);
            assertEquals(403, result.getResponse().getStatus(),
                who + " não devia poder fazer " + endpoint);
            assertTrue(result.getResponse().getContentAsString().contains("Access denied"));
        }
    }

    @ParameterizedTest(name = "{0} sem credenciais")
    @MethodSource("endpoints")
    void withoutCredentialsEveryEndpointReturns401(Endpoint endpoint) throws Exception {
        MvcResult result = perform(build(endpoint.method(), endpoint.url(), endpoint.body()));

        assertNotNull(result);
        assertEquals(401, result.getResponse().getStatus(), endpoint.toString());
        assertTrue(result.getResponse().getContentAsString().contains("Authentication is required"));
    }

    @Test
    void healthIsPublic() throws Exception {
        MvcResult result = perform(build("GET", "/api/health", null));

        assertNotEquals(401, result.getResponse().getStatus());
        assertNotEquals(403, result.getResponse().getStatus());
    }
}

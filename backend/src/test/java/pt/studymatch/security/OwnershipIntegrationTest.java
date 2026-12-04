package pt.studymatch.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/**
 * Quem pode ver o quê, com dados reais: um estudante só vê os seus dados, um docente só vê
 * os contextos que criou e os estudantes que estão nesses contextos, e nunca vê o email.
 * Os dados de cada teste estão descritos em SecurityIntegrationTestSupport.
 */
class OwnershipIntegrationTest extends SecurityIntegrationTestSupport {

    private MvcResult get(String url, Who who) throws Exception {
        MvcResult result = perform(build("GET", url, null).with(as(who)));
        assertNotNull(result, "GET " + url + " como " + who + " devia ter uma resposta");
        return result;
    }

    private String body(MvcResult result) throws Exception {
        return result.getResponse().getContentAsString();
    }

    // --- estudantes ---

    @Test
    void studentReadsItsOwnData() throws Exception {
        MvcResult result = get("/api/students/{a}", Who.ESTUDANTE_A);

        assertEquals(200, result.getResponse().getStatus());
        assertTrue(body(result).contains("Estudante MX A"));
    }

    @Test
    void studentCannotReadAnotherStudentAndNothingLeaks() throws Exception {
        for (String url : new String[] {
            "/api/students/{b}", "/api/students/{b}/profile", "/api/students/{b}/records",
            "/api/students/{b}/self-assessment", "/api/students/{b}/tests"}) {

            MvcResult result = get(url, Who.ESTUDANTE_A);

            assertEquals(403, result.getResponse().getStatus(), url);
            assertFalse(body(result).contains("Estudante MX B"), url);
            assertFalse(body(result).contains("mx-b@example.com"), url);
        }
    }

    @Test
    void studentCannotChangeAnotherStudentsSelfAssessment() throws Exception {
        MvcResult result = perform(
            build("PUT", "/api/students/{b}/self-assessment", "{\"programming\": 5}")
                .with(as(Who.ESTUDANTE_A)));

        assertNotNull(result);
        assertEquals(403, result.getResponse().getStatus());
    }

    @Test
    void studentWithoutGroupsGetsAnEmptyList() throws Exception {
        MvcResult result = get("/api/me/groups", Who.ESTUDANTE_B);

        assertEquals(200, result.getResponse().getStatus());
        assertEquals("[]", body(result).trim());
    }

    // --- docentes ---

    @Test
    void teacherSeesOnlyStudentsOfItsOwnContexts() throws Exception {
        // o estudante A está no contexto do docente "dono"; o B não está em nenhum
        assertEquals(200, get("/api/students/{a}", Who.DOCENTE_DONO).getResponse().getStatus());
        assertEquals(403, get("/api/students/{b}", Who.DOCENTE_DONO).getResponse().getStatus());
        assertEquals(403, get("/api/students/{a}", Who.DOCENTE_OUTRO).getResponse().getStatus());
    }

    @Test
    void teacherCannotSeeAnotherTeachersContext() throws Exception {
        MvcResult other = get("/api/grouping-contexts/{ctx}", Who.DOCENTE_OUTRO);
        MvcResult owner = get("/api/grouping-contexts/{ctx}", Who.DOCENTE_DONO);

        assertEquals(403, other.getResponse().getStatus());
        assertFalse(body(other).contains("mx-contexto-do-dono"));
        assertEquals(200, owner.getResponse().getStatus());
        assertTrue(body(owner).contains("mx-contexto-do-dono"));
    }

    @Test
    void teacherCannotGenerateOrReadGenerationsOfAnotherTeachersContext() throws Exception {
        MvcResult generate = perform(
            build("POST", "/api/grouping-contexts/{ctx}/generate", null).with(as(Who.DOCENTE_OUTRO)));

        assertNotNull(generate);
        assertEquals(403, generate.getResponse().getStatus());
        assertEquals(403,
            get("/api/grouping-contexts/{ctx}/generations", Who.DOCENTE_OUTRO).getResponse().getStatus());
    }

    @Test
    void contextListShowsEachTeacherOnlyItsOwnContexts() throws Exception {
        String owner = body(get("/api/grouping-contexts", Who.DOCENTE_DONO));
        String other = body(get("/api/grouping-contexts", Who.DOCENTE_OUTRO));
        String servicos = body(get("/api/grouping-contexts", Who.SERVICOS));

        assertTrue(owner.contains("mx-contexto-do-dono"));
        assertFalse(other.contains("mx-contexto-do-dono"));
        assertTrue(servicos.contains("mx-contexto-do-dono"));
    }

    @Test
    void contextWithoutOwnerIsOnlyForServicosAcademicos() throws Exception {
        assertEquals(403, get("/api/grouping-contexts/{ownerless}", Who.DOCENTE_DONO)
            .getResponse().getStatus());
        assertEquals(200, get("/api/grouping-contexts/{ownerless}", Who.SERVICOS)
            .getResponse().getStatus());
    }

    @Test
    void teacherNeverSeesTheStudentsEmailButServicosDo() throws Exception {
        String teacher = body(get("/api/students", Who.DOCENTE_DONO));
        String servicos = body(get("/api/students", Who.SERVICOS));

        assertTrue(teacher.contains("Estudante MX A"));
        assertFalse(teacher.contains("mx-a@example.com"));
        assertFalse(teacher.contains("\"email\""));

        assertTrue(servicos.contains("mx-a@example.com"));
    }

    @Test
    void teacherCannotSearchByEmail() throws Exception {
        // a pesquisa por email dava a volta à regra "o docente não vê o email"
        String found = body(get("/api/students?q=mx-a@example.com", Who.DOCENTE_DONO));

        assertFalse(found.contains("Estudante MX A"));
    }
}

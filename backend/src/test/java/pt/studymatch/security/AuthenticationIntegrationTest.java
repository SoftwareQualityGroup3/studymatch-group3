package pt.studymatch.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import pt.studymatch.domain.AppUser;
import pt.studymatch.domain.Role;

/**
 * Autenticação com HTTP Basic a sério (BCrypt incluído): login, credenciais inválidas,
 * criação de utilizadores e GET /api/me.
 */
class AuthenticationIntegrationTest extends SecurityIntegrationTestSupport {

    private static final String NEW_USER = """
        {"username": "mx-novo-utilizador", "password": "segredo123", "role": "DOCENTE"}""";

    private MvcResult me(String username, String password) throws Exception {
        MvcResult result = perform(build("GET", "/api/me", null).with(httpBasic(username, password)));
        assertNotNull(result);
        return result;
    }

    private String body(MvcResult result) throws Exception {
        return result.getResponse().getContentAsString();
    }

    // --- login e GET /api/me ---

    @Test
    void validCredentialsReturnTheUserAndTheRoleButNeverThePassword() throws Exception {
        MvcResult result = me(Who.DOCENTE_DONO.username, PASSWORD);

        assertEquals(200, result.getResponse().getStatus());
        assertTrue(body(result).contains("\"username\":\"mx-doc-dono\""));
        assertTrue(body(result).contains("\"role\":\"DOCENTE\""));
        assertFalse(body(result).toLowerCase().contains("password"));
        assertFalse(body(result).contains("$2"));
    }

    @Test
    void meOfAStudentIncludesTheLinkedStudentId() throws Exception {
        MvcResult result = me(Who.ESTUDANTE_A.username, PASSWORD);

        assertEquals(200, result.getResponse().getStatus());
        assertTrue(body(result).contains("\"studentId\":" + studentA.getId()));
    }

    @Test
    void wrongPasswordReturns401() throws Exception {
        MvcResult result = me(Who.DOCENTE_DONO.username, "palavra-passe-errada");

        assertEquals(401, result.getResponse().getStatus());
        assertTrue(body(result).contains("Authentication is required"));
    }

    @Test
    void unknownUserAndWrongPasswordGetTheSameResponse() throws Exception {
        // a resposta não pode revelar se o utilizador existe
        MvcResult wrongPassword = me(Who.DOCENTE_DONO.username, "palavra-passe-errada");
        MvcResult unknownUser = me("mx-nao-existe", PASSWORD);

        assertEquals(401, unknownUser.getResponse().getStatus());
        assertEquals(body(wrongPassword), body(unknownUser));
    }

    @Test
    void anEmptyPasswordIsNotAccepted() throws Exception {
        assertEquals(401, me(Who.DOCENTE_DONO.username, "").getResponse().getStatus());
    }

    // --- criação de utilizadores ---

    @Test
    void createdUserIsStoredWithABcryptHashAndNeverInPlainText() throws Exception {
        MvcResult created = perform(build("POST", "/api/users", NEW_USER).with(as(Who.SERVICOS)));

        assertNotNull(created);
        assertEquals(201, created.getResponse().getStatus());
        assertFalse(body(created).contains("segredo123"));

        AppUser stored = users.findByUsername("mx-novo-utilizador").orElseThrow();
        assertNotEquals("segredo123", stored.getPasswordHash());
        assertTrue(stored.getPasswordHash().startsWith("$2"), "devia ser um hash BCrypt");
        assertTrue(passwordEncoder.matches("segredo123", stored.getPasswordHash()));
        assertFalse(passwordEncoder.matches("outra-palavra", stored.getPasswordHash()));
    }

    @Test
    void theSamePasswordEncodedTwiceGivesDifferentHashes() {
        // o BCrypt usa um salt aleatório: duas palavras-passe iguais não dão o mesmo hash
        String first = passwordEncoder.encode(PASSWORD);
        String second = passwordEncoder.encode(PASSWORD);

        assertNotEquals(first, second);
        assertTrue(passwordEncoder.matches(PASSWORD, first));
        assertTrue(passwordEncoder.matches(PASSWORD, second));
    }

    @Test
    void aUserCreatedByServicosCanLogInRightAway() throws Exception {
        MvcResult created = perform(build("POST", "/api/users", NEW_USER).with(as(Who.SERVICOS)));
        assertNotNull(created);
        assertEquals(201, created.getResponse().getStatus());

        MvcResult login = me("mx-novo-utilizador", PASSWORD);

        assertEquals(200, login.getResponse().getStatus());
        assertTrue(body(login).contains("\"role\":\"DOCENTE\""));
    }

    @Test
    void duplicateUsernameReturns409() throws Exception {
        MvcResult first = perform(build("POST", "/api/users", NEW_USER).with(as(Who.SERVICOS)));
        MvcResult second = perform(build("POST", "/api/users", NEW_USER).with(as(Who.SERVICOS)));

        assertNotNull(first);
        assertNotNull(second);
        assertEquals(201, first.getResponse().getStatus());
        assertEquals(409, second.getResponse().getStatus());
        assertEquals(1, users.findAll().stream()
            .filter(user -> user.getUsername().equals("mx-novo-utilizador")).count());
    }

    @Test
    void studentIdOnlyAcceptedForTheStudentRole() throws Exception {
        String body = "{\"username\": \"mx-docente-com-aluno\", \"password\": \"segredo123\", "
            + "\"role\": \"DOCENTE\", \"studentId\": {b}}";

        MvcResult result = perform(build("POST", "/api/users", body).with(as(Who.SERVICOS)));

        assertNotNull(result);
        assertEquals(400, result.getResponse().getStatus());
        assertTrue(users.findByUsername("mx-docente-com-aluno").isEmpty());
    }

    @Test
    void aStudentCannotHaveTwoUsers() throws Exception {
        // o estudante A já tem utilizador
        String body = "{\"username\": \"mx-segundo-utilizador\", \"password\": \"segredo123\", "
            + "\"role\": \"ESTUDANTE\", \"studentId\": {a}}";

        MvcResult result = perform(build("POST", "/api/users", body).with(as(Who.SERVICOS)));

        assertNotNull(result);
        assertEquals(400, result.getResponse().getStatus());
        assertTrue(users.findByUsername("mx-segundo-utilizador").isEmpty());
    }

    @Test
    void shortPasswordIsRejected() throws Exception {
        String body = "{\"username\": \"mx-pass-curta\", \"password\": \"123\", \"role\": \"DOCENTE\"}";

        MvcResult result = perform(build("POST", "/api/users", body).with(as(Who.SERVICOS)));

        assertNotNull(result);
        assertEquals(400, result.getResponse().getStatus());
        assertTrue(users.findByUsername("mx-pass-curta").isEmpty());
    }

    @Test
    void everyRoleCanBeCreated() throws Exception {
        for (Role role : Role.values()) {
            String body = "{\"username\": \"mx-papel-" + role.name().toLowerCase()
                + "\", \"password\": \"segredo123\", \"role\": \"" + role.name() + "\"}";

            MvcResult result = perform(build("POST", "/api/users", body).with(as(Who.SERVICOS)));

            assertNotNull(result);
            assertEquals(201, result.getResponse().getStatus(), role.name());
        }
    }
}

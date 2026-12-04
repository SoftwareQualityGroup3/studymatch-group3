package pt.studymatch.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.test.web.servlet.MvcResult;

import pt.studymatch.security.AccessMatrixEndpoints.Endpoint;

/**
 * Matriz de acesso do ADR-006 com a aplicação inteira e MySQL: cada papel × cada operação.
 * - Sem credenciais: 401 com o corpo de erro da API.
 * - Papel ou dono errado: 403 (e nunca 404 a esconder o recurso).
 * - Quem é permitido: recebe o estado exato da operação (200, 201, ou 404, 422 e 503 nos
 *   casos justificados em AccessMatrixEndpoints). Uma exceção sem tratamento faz o teste falhar.
 *
 * A mesma matriz, só com a camada web, está em AccessMatrixWebMvcTest.
 */
class AccessMatrixIntegrationTest extends SecurityIntegrationTestSupport {

    static Stream<Endpoint> endpoints() {
        return AccessMatrixEndpoints.all().stream();
    }

    static Stream<Arguments> endpointsAndUsers() {
        return endpoints()
            .flatMap(endpoint -> Stream.of(Who.values())
                .map(who -> Arguments.of(endpoint, who)));
    }

    @ParameterizedTest(name = "{0} como {1}")
    @MethodSource("endpointsAndUsers")
    void eachRoleGetsTheExpectedAccess(Endpoint endpoint, Who who) throws Exception {
        MvcResult result = perform(
            build(endpoint.method(), endpoint.url(), endpoint.body()).with(as(who)));

        int status = result.getResponse().getStatus();
        String body = result.getResponse().getContentAsString();

        if (endpoint.allowed().contains(who)) {
            assertEquals(endpoint.status(), status,
                who + " em " + endpoint + ": esperado " + endpoint.status()
                    + ", recebido " + status + " " + body);
        } else {
            assertEquals(403, status, who + " não devia poder fazer " + endpoint);
            assertTrue(body.contains("Access denied"), body);
        }
    }

    @ParameterizedTest(name = "{0} sem credenciais")
    @MethodSource("endpoints")
    void withoutCredentialsEveryEndpointReturns401(Endpoint endpoint) throws Exception {
        MvcResult result = perform(build(endpoint.method(), endpoint.url(), endpoint.body()));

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

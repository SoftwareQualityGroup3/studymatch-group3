package pt.studymatch.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import java.util.Optional;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import pt.studymatch.config.SecurityConfig;
import pt.studymatch.domain.AppUser;
import pt.studymatch.domain.GroupingContext;
import pt.studymatch.domain.Student;
import pt.studymatch.repository.AppUserRepository;
import pt.studymatch.repository.GroupGenerationRepository;
import pt.studymatch.repository.GroupingContextRepository;
import pt.studymatch.security.AccessMatrixEndpoints.Endpoint;
import pt.studymatch.service.AcademicRecordService;
import pt.studymatch.service.CourseUnitService;
import pt.studymatch.service.GroupGenerationService;
import pt.studymatch.service.GroupingContextService;
import pt.studymatch.service.HealthService;
import pt.studymatch.service.LevelTestService;
import pt.studymatch.service.ProfileService;
import pt.studymatch.service.SelfAssessmentService;
import pt.studymatch.service.StudentService;
import pt.studymatch.service.UserService;

/**
 * A mesma matriz de acesso do ADR-006, só com a camada web: todos os controllers com a segurança
 * a sério (SecurityConfig, @PreAuthorize e as políticas de propriedade) e os serviços e
 * repositórios simulados. Não precisa de base de dados e corre em segundos.
 *
 * Com os serviços simulados quem é permitido recebe sempre 200 (ou 201 se a operação cria).
 * A matriz com MySQL e os estados reais está em AccessMatrixIntegrationTest.
 *
 * Dados simulados: o estudante A (id 1) está no contexto 10, que é do docente dono; o estudante B
 * (id 2) não está em nenhum; o contexto 11 não tem dono.
 */
@WebMvcTest
@Import({SecurityConfig.class, AccessPolicy.class, GenerationAccessPolicy.class})
class AccessMatrixWebMvcTest {

    private static final long STUDENT_A = 1L;
    private static final long STUDENT_B = 2L;
    private static final long OWNED_CONTEXT = 10L;
    private static final long OWNERLESS_CONTEXT = 11L;
    private static final long OWNER_USER_ID = 103L;

    @Autowired
    private MockMvc mockMvc;

    // repositórios que as políticas de acesso e o login usam
    @MockitoBean
    private AppUserRepository users;

    @MockitoBean
    private GroupingContextRepository contexts;

    @MockitoBean
    private GroupGenerationRepository generations;

    // um serviço simulado por controller
    @MockitoBean
    private StudentService studentService;

    @MockitoBean
    private ProfileService profileService;

    @MockitoBean
    private AcademicRecordService academicRecordService;

    @MockitoBean
    private SelfAssessmentService selfAssessmentService;

    @MockitoBean
    private LevelTestService levelTestService;

    @MockitoBean
    private GroupingContextService groupingContextService;

    @MockitoBean
    private GroupGenerationService groupGenerationService;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private CourseUnitService courseUnitService;

    @MockitoBean
    private HealthService healthService;

    @BeforeEach
    void setUp() {
        givenUser(Who.ESTUDANTE_A, 101L, STUDENT_A);
        givenUser(Who.ESTUDANTE_B, 102L, STUDENT_B);
        givenUser(Who.DOCENTE_DONO, OWNER_USER_ID, null);
        givenUser(Who.DOCENTE_OUTRO, 104L, null);
        givenUser(Who.SERVICOS, 105L, null);

        // o estudante A está num contexto do docente dono
        when(contexts.existsByOwnerUserIdAndEligibleStudentsId(OWNER_USER_ID, STUDENT_A))
            .thenReturn(true);
        givenContext(OWNED_CONTEXT, OWNER_USER_ID);
        givenContext(OWNERLESS_CONTEXT, null);
    }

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
        MvcResult result = mockMvc.perform(
            build(endpoint).with(user(who.username).roles(who.role.name()))).andReturn();

        int status = result.getResponse().getStatus();
        String body = result.getResponse().getContentAsString();

        if (endpoint.allowed().contains(who)) {
            assertEquals(endpoint.webStatus(), status,
                who + " em " + endpoint + ": esperado " + endpoint.webStatus()
                    + ", recebido " + status + " " + body);
        } else {
            assertEquals(403, status, who + " não devia poder fazer " + endpoint);
            assertTrue(body.contains("Access denied"), body);
        }
    }

    @ParameterizedTest(name = "{0} sem credenciais")
    @MethodSource("endpoints")
    void withoutCredentialsEveryEndpointReturns401(Endpoint endpoint) throws Exception {
        MvcResult result = mockMvc.perform(build(endpoint)).andReturn();

        assertEquals(401, result.getResponse().getStatus(), endpoint.toString());
        assertTrue(result.getResponse().getContentAsString().contains("Authentication is required"));
    }

    private static MockHttpServletRequestBuilder build(Endpoint endpoint) {
        MockHttpServletRequestBuilder builder =
            request(HttpMethod.valueOf(endpoint.method()), resolve(endpoint.url()));
        if (endpoint.body() != null) {
            builder.contentType(MediaType.APPLICATION_JSON).content(resolve(endpoint.body()));
        }
        return builder;
    }

    private static String resolve(String template) {
        return template
            .replace("{a}", String.valueOf(STUDENT_A))
            .replace("{b}", String.valueOf(STUDENT_B))
            .replace("{ctx}", String.valueOf(OWNED_CONTEXT))
            .replace("{ownerless}", String.valueOf(OWNERLESS_CONTEXT));
    }

    private void givenUser(Who who, long userId, Long studentId) {
        AppUser appUser = mock(AppUser.class);
        when(appUser.getId()).thenReturn(userId);
        if (studentId != null) {
            Student student = mock(Student.class);
            when(student.getId()).thenReturn(studentId);
            when(appUser.getStudent()).thenReturn(student);
        }
        when(users.findByUsername(who.username)).thenReturn(Optional.of(appUser));
    }

    private void givenContext(long contextId, Long ownerUserId) {
        GroupingContext context = new GroupingContext("Contexto " + contextId, null);
        if (ownerUserId != null) {
            context.assignOwner(ownerUserId);
        }
        when(contexts.findById(contextId)).thenReturn(Optional.of(context));
    }
}

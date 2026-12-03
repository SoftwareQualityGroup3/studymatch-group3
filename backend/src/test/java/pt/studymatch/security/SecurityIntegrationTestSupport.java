package pt.studymatch.security;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import java.util.Set;

import jakarta.servlet.ServletException;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import pt.studymatch.domain.AppUser;
import pt.studymatch.domain.GroupingContext;
import pt.studymatch.domain.Role;
import pt.studymatch.domain.Student;
import pt.studymatch.repository.AppUserRepository;
import pt.studymatch.repository.GroupingContextRepository;
import pt.studymatch.repository.StudentRepository;

/**
 * Base dos testes de segurança (S3-27): a aplicação inteira, com a segurança e a base de dados
 * a sério (precisa de MySQL, DB_NAME=studymatch_test). No fim de cada teste a transação é anulada.
 *
 * Dados de cada teste:
 *   estudante A (com utilizador) está no contexto do docente "dono";
 *   estudante B (com utilizador) não está em nenhum contexto;
 *   docente "outro" não tem contextos; existe também um contexto sem dono.
 */
@SpringBootTest(properties = {
    "studymatch.bootstrap.admin-username=",
    "studymatch.bootstrap.admin-password="
})
@Transactional
abstract class SecurityIntegrationTestSupport {

    protected static final String PASSWORD = "segredo123";

    /** Quem faz o pedido. */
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

    protected static final Set<Who> ALL = Set.of(Who.values());

    @Autowired
    private WebApplicationContext context;

    @Autowired
    protected StudentRepository students;

    @Autowired
    protected AppUserRepository users;

    @Autowired
    protected GroupingContextRepository contexts;

    @Autowired
    protected PasswordEncoder passwordEncoder;

    protected MockMvc mockMvc;

    protected Student studentA;
    protected Student studentB;
    protected GroupingContext ownedContext;
    protected GroupingContext ownerlessContext;

    @BeforeEach
    void setUpFixture() {
        // a cadeia de filtros de segurança é a real (springSecurity)
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();

        studentA = students.saveAndFlush(
            new Student("MX-A", "Estudante MX A", "mx-a@example.com", "Curso MX", 1));
        studentB = students.saveAndFlush(
            new Student("MX-B", "Estudante MX B", "mx-b@example.com", "Curso MX", 1));

        users.saveAndFlush(newUser(Who.ESTUDANTE_A, studentA));
        users.saveAndFlush(newUser(Who.ESTUDANTE_B, studentB));
        AppUser owner = users.saveAndFlush(newUser(Who.DOCENTE_DONO, null));
        users.saveAndFlush(newUser(Who.DOCENTE_OUTRO, null));
        users.saveAndFlush(newUser(Who.SERVICOS, null));

        GroupingContext owned = new GroupingContext("mx-contexto-do-dono", null);
        owned.replaceEligibleStudents(Set.of(studentA));
        owned.assignOwner(owner.getId());
        ownedContext = contexts.saveAndFlush(owned);

        ownerlessContext = contexts.saveAndFlush(new GroupingContext("mx-contexto-sem-dono", null));
    }

    // o BCrypt é lento de propósito: calcula-se o hash uma só vez para todos os testes
    private static String passwordHash;

    private AppUser newUser(Who who, Student student) {
        if (passwordHash == null) {
            passwordHash = passwordEncoder.encode(PASSWORD);
        }
        return new AppUser(who.username, passwordHash, who.role, student);
    }

    /** Autentica o pedido como este utilizador (sem passar pelo BCrypt, para ser rápido). */
    protected org.springframework.test.web.servlet.request.RequestPostProcessor as(Who who) {
        return user(who.username).roles(who.role.name());
    }

    /** Substitui {a}, {b}, {ctx} e {ownerless} pelos ids criados no teste. */
    protected String resolve(String template) {
        return template
            .replace("{a}", String.valueOf(studentA.getId()))
            .replace("{b}", String.valueOf(studentB.getId()))
            .replace("{ctx}", String.valueOf(ownedContext.getId()))
            .replace("{ownerless}", String.valueOf(ownerlessContext.getId()));
    }

    protected MockHttpServletRequestBuilder build(String method, String url, String body) {
        MockHttpServletRequestBuilder builder = request(HttpMethod.valueOf(method), resolve(url));
        if (body != null) {
            builder.contentType(MediaType.APPLICATION_JSON).content(resolve(body));
        }
        return builder;
    }

    /**
     * Executa o pedido e devolve o resultado. Se a segurança deixou passar e a lógica de negócio
     * falhou com uma exceção sem tratamento, devolve null: o que interessa nestes testes é que
     * não foi o 401 nem o 403.
     */
    protected MvcResult perform(MockHttpServletRequestBuilder builder) throws Exception {
        try {
            return mockMvc.perform(builder).andReturn();
        } catch (ServletException exception) {
            return null;
        }
    }

    /** 401 e 403 são as respostas da segurança; qualquer outra coisa quer dizer que passou. */
    protected static boolean blockedBySecurity(MvcResult result) {
        return result != null
            && (result.getResponse().getStatus() == 401 || result.getResponse().getStatus() == 403);
    }
}

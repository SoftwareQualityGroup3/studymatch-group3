package pt.studymatch.security;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.Authentication;
import pt.studymatch.domain.AppUser;
import pt.studymatch.domain.GroupingContext;
import pt.studymatch.domain.Student;
import pt.studymatch.repository.AppUserRepository;
import pt.studymatch.repository.GroupingContextRepository;

// testa as regras de propriedade sem Spring nem base de dados
class AccessPolicyTest {

    private final AppUserRepository users = mock(AppUserRepository.class);
    private final GroupingContextRepository contexts = mock(GroupingContextRepository.class);
    private final AccessPolicy policy = new AccessPolicy(users, contexts);

    // utilizador "autenticado" chamado ana, com id 7
    private final Authentication ana = new TestingAuthenticationToken("ana", "x");
    private final AppUser anaUser = mock(AppUser.class);

    // corre antes de cada teste
    @BeforeEach
    void setUp() {
        when(anaUser.getId()).thenReturn(7L);
        when(users.findByUsername("ana")).thenReturn(Optional.of(anaUser));
    }

    // liga a ana a um estudante
    private void givenAnaIsStudent(Long studentId) {
        Student student = mock(Student.class);
        when(student.getId()).thenReturn(studentId);
        when(anaUser.getStudent()).thenReturn(student);
    }

    // cria o contexto 3 com o dono indicado
    private void givenContextOwnedBy(Long ownerId) {
        GroupingContext context = new GroupingContext("Trabalho 1", null);
        context.assignOwner(ownerId);
        when(contexts.findById(3L)).thenReturn(Optional.of(context));
    }

    @Test
    void ownStudentIsAllowed() {
        givenAnaIsStudent(5L);
        assertTrue(policy.isOwnStudent(ana, 5L));
    }

    @Test
    void anotherStudentIsDenied() {
        givenAnaIsStudent(5L);
        assertFalse(policy.isOwnStudent(ana, 6L));
    }

    @Test
    void userWithoutStudentIsDenied() {
        assertFalse(policy.isOwnStudent(ana, 5L));
    }

    @Test
    void unknownUserIsDenied() {
        when(users.findByUsername("ana")).thenReturn(Optional.empty());
        assertFalse(policy.isOwnStudent(ana, 5L));
    }

    @Test
    void missingAuthenticationIsDenied() {
        assertFalse(policy.isOwnStudent(null, 5L));
    }

    @Test
    void studentInMyContextIsAllowed() {
        when(contexts.existsByOwnerUserIdAndEligibleStudentsId(7L, 5L)).thenReturn(true);
        assertTrue(policy.isStudentInMyContexts(ana, 5L));
    }

    @Test
    void studentOutsideMyContextsIsDenied() {
        assertFalse(policy.isStudentInMyContexts(ana, 5L));
    }

    @Test
    void contextOwnerIsAllowed() {
        givenContextOwnedBy(7L);
        assertTrue(policy.isContextOwner(ana, 3L));
    }

    @Test
    void anotherTeachersContextIsDenied() {
        givenContextOwnedBy(8L);
        assertFalse(policy.isContextOwner(ana, 3L));
    }

    @Test
    void contextWithoutOwnerIsDenied() {
        givenContextOwnedBy(null);
        assertFalse(policy.isContextOwner(ana, 3L));
    }
}

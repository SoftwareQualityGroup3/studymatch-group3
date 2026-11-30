package pt.studymatch.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import pt.studymatch.domain.Competency;
import pt.studymatch.domain.Student;
import pt.studymatch.domain.TestSession;
import pt.studymatch.exception.StudentNotFoundException;
import pt.studymatch.repository.AcademicRecordRepository;
import pt.studymatch.repository.StudentRepository;
import pt.studymatch.repository.TestSessionRepository;

// verifica que o perfil lê os resultados dos testes terminados
class ProfileServiceTest {

    private final StudentRepository students = mock(StudentRepository.class);
    private final AcademicRecordRepository records = mock(AcademicRecordRepository.class);
    private final TestSessionRepository sessions = mock(TestSessionRepository.class);

    private final ProfileService service =
        new ProfileService(students, records, new ProfileCalculator(), sessions);

    // sessão do estudante 1; termina se receber uma nota
    private void givenSession(String score) {
        when(students.existsById(1L)).thenReturn(true);
        TestSession session =
            new TestSession(mock(Student.class), Competency.DATABASES, Instant.EPOCH);
        if (score != null) {
            session.finish(new BigDecimal(score), Instant.EPOCH);
        }
        when(sessions.findByStudentId(1L)).thenReturn(List.of(session));
    }

    @Test
    void aFinishedTestCountsAsEvidence() {
        givenSession("15.00");

        var result = service.getProfileForStudent(1L).getProfile(Competency.DATABASES);

        assertEquals(15.0, result.score(), 0.001);
        assertEquals(1, result.evidenceCount());
    }

    @Test
    void anUnfinishedTestIsIgnored() {
        givenSession(null);

        var result = service.getProfileForStudent(1L).getProfile(Competency.DATABASES);

        assertNull(result.score());
        assertEquals(0, result.evidenceCount());
    }

    @Test
    void unknownStudentIsRejected() {
        assertThrows(StudentNotFoundException.class, () -> service.getProfileForStudent(9L));
    }
}

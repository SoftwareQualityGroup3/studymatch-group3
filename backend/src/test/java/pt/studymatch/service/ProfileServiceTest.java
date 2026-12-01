package pt.studymatch.service;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import pt.studymatch.domain.AcademicRecord;
import pt.studymatch.domain.AcademicYear;
import pt.studymatch.domain.Competency;
import pt.studymatch.domain.CourseUnit;
import pt.studymatch.domain.ProfileSource;
import pt.studymatch.domain.Student;
import pt.studymatch.domain.StudentProfile;
import pt.studymatch.domain.TestSession;
import pt.studymatch.exception.StudentNotFoundException;
import pt.studymatch.repository.AcademicRecordRepository;
import pt.studymatch.repository.StudentRepository;
import pt.studymatch.repository.TestSessionRepository;

@ExtendWith(MockitoExtension.class)
class ProfileServiceTest {

    private static final Long STUDENT_ID = 42L;
    private static final Instant STARTED_AT =
        Instant.parse("2026-01-01T10:00:00Z");

    @Mock
    private StudentRepository studentRepository;

    @Mock
    private AcademicRecordRepository academicRecordRepository;

    @Mock
    private TestSessionRepository testSessionRepository;

    private ProfileService profileService;

    @BeforeEach
    void setUp() {
        profileService = new ProfileService(
            studentRepository,
            academicRecordRepository,
            new ProfileCalculator(),
            testSessionRepository);
    }

    @Test
    void throwsWhenStudentDoesNotExist() {
        when(studentRepository.existsById(STUDENT_ID)).thenReturn(false);

        assertThrows(
            StudentNotFoundException.class,
            () -> profileService.getProfileForStudent(STUDENT_ID));

        verifyNoInteractions(
            academicRecordRepository,
            testSessionRepository);
    }

    @Test
    void calculatesProfileFromAcademicRecordsOnly() {
        Student student = student();
        when(studentRepository.existsById(STUDENT_ID)).thenReturn(true);
        when(academicRecordRepository.findByStudent_Id(STUDENT_ID))
            .thenReturn(List.of(academicRecord(student, 16)));
        when(testSessionRepository.findByStudentId(STUDENT_ID))
            .thenReturn(List.of());

        StudentProfile profile =
            profileService.getProfileForStudent(STUDENT_ID);
        StudentProfile.CompetencyResult result =
            profile.getProfile(Competency.PROGRAMMING);

        assertAll(
            () -> assertEquals(16.0, result.score(), 0.0001),
            () -> assertEquals(1, result.evidenceCount()),
            () -> assertEquals(ProfileSource.ACADEMIC, result.source()));
    }

    @Test
    void calculatesProfileFromFinishedTestOnly() {
        Student student = student();
        when(studentRepository.existsById(STUDENT_ID)).thenReturn(true);
        when(academicRecordRepository.findByStudent_Id(STUDENT_ID))
            .thenReturn(List.of());
        when(testSessionRepository.findByStudentId(STUDENT_ID))
            .thenReturn(List.of(finishedTest(student, 18)));

        StudentProfile profile =
            profileService.getProfileForStudent(STUDENT_ID);
        StudentProfile.CompetencyResult result =
            profile.getProfile(Competency.PROGRAMMING);

        assertAll(
            () -> assertEquals(18.0, result.score(), 0.0001),
            () -> assertEquals(1, result.evidenceCount()),
            () -> assertEquals(ProfileSource.TEST, result.source()));
    }

    @Test
    void combinesAcademicRecordsAndFinishedTest() {
        Student student = student();
        when(studentRepository.existsById(STUDENT_ID)).thenReturn(true);
        when(academicRecordRepository.findByStudent_Id(STUDENT_ID))
            .thenReturn(List.of(academicRecord(student, 16)));
        when(testSessionRepository.findByStudentId(STUDENT_ID))
            .thenReturn(List.of(finishedTest(student, 18)));

        StudentProfile profile =
            profileService.getProfileForStudent(STUDENT_ID);
        StudentProfile.CompetencyResult result =
            profile.getProfile(Competency.PROGRAMMING);

        assertAll(
            () -> assertEquals(16.6, result.score(), 0.0001),
            () -> assertEquals(2, result.evidenceCount()),
            () -> assertEquals(ProfileSource.MIXED, result.source()));
    }

    @Test
    void returnsEmptyProfileWhenThereIsNoEvidence() {
        Student student = student();
        TestSession unfinishedTest =
            new TestSession(student, Competency.PROGRAMMING, STARTED_AT);

        when(studentRepository.existsById(STUDENT_ID)).thenReturn(true);
        when(academicRecordRepository.findByStudent_Id(STUDENT_ID))
            .thenReturn(List.of());
        when(testSessionRepository.findByStudentId(STUDENT_ID))
            .thenReturn(List.of(unfinishedTest));

        StudentProfile profile =
            profileService.getProfileForStudent(STUDENT_ID);

        for (Competency competency : Competency.values()) {
            StudentProfile.CompetencyResult result =
                profile.getProfile(competency);
            assertNull(result.score());
            assertNull(result.source());
            assertEquals(0, result.evidenceCount());
        }
    }

    private static AcademicRecord academicRecord(
        Student student,
        int grade) {
        CourseUnit courseUnit = new CourseUnit(
            "UC-TEST",
            "Unidade de Teste",
            6,
            Map.of(Competency.PROGRAMMING, 1.0));

        return new AcademicRecord(
            student,
            courseUnit,
            new AcademicYear("2026/27"),
            1,
            BigDecimal.valueOf(grade));
    }

    private static TestSession finishedTest(Student student, int score) {
        TestSession session =
            new TestSession(student, Competency.PROGRAMMING, STARTED_AT);
        session.finish(
            BigDecimal.valueOf(score),
            STARTED_AT.plusSeconds(60));
        return session;
    }

    private static Student student() {
        return new Student(
            "TEST-SERVICE-1",
            "Estudante de Teste",
            "estudante.teste@example.com",
            "Curso de Teste",
            3);
    }
}

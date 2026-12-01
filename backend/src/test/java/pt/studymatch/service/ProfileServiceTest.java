package pt.studymatch.service;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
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
import pt.studymatch.domain.SelfAssessment;
import pt.studymatch.domain.Student;
import pt.studymatch.domain.StudentProfile;
import pt.studymatch.exception.StudentNotFoundException;
import pt.studymatch.repository.AcademicRecordRepository;
import pt.studymatch.repository.SelfAssessmentRepository;
import pt.studymatch.repository.StudentRepository;

@ExtendWith(MockitoExtension.class)
class ProfileServiceTest {

    @Mock
    private StudentRepository studentRepository;

    @Mock
    private AcademicRecordRepository academicRecordRepository;

    @Mock
    private SelfAssessmentRepository selfAssessmentRepository;

    private ProfileService profileService;

    @BeforeEach
    void setUp() {
        profileService = new ProfileService(
            studentRepository,
            academicRecordRepository,
            new ProfileCalculator(),
            selfAssessmentRepository);
    }

    @Test
    void throwsWhenStudentDoesNotExist() {
        when(studentRepository.existsById(42L)).thenReturn(false);

        assertThrows(
            StudentNotFoundException.class,
            () -> profileService.getProfileForStudent(42L));

        verifyNoInteractions(
            academicRecordRepository,
            selfAssessmentRepository);
    }

    @Test
    void combinesAcademicRecordsAndSelfAssessments() {
        Student student = student();
        AcademicRecord record = new AcademicRecord(
            student,
            new CourseUnit(
                "UC1",
                "Unidade 1",
                6,
                Map.of(
                    Competency.PROGRAMMING, 1.0,
                    Competency.DATABASES, 0.5)),
            new AcademicYear("2026/27"),
            1,
            BigDecimal.valueOf(16));

        List<AcademicRecord> records = List.of(record);
        List<SelfAssessment> assessments = List.of(
            new SelfAssessment(student, Competency.PROGRAMMING, 3),
            new SelfAssessment(student, Competency.MATHEMATICS, 5));

        when(studentRepository.existsById(42L)).thenReturn(true);
        when(academicRecordRepository.findByStudent_Id(42L))
            .thenReturn(records);
        when(selfAssessmentRepository.findByStudentId(42L))
            .thenReturn(assessments);

        StudentProfile profile = profileService.getProfileForStudent(42L);

        assertAll(
            () -> {
                StudentProfile.CompetencyResult result =
                    profile.getProfile(Competency.PROGRAMMING);
                assertEquals(ProfileSource.MIXED, result.source());
                assertEquals(44.0 / 3.0, result.score(), 0.0001);
            },
            () -> {
                StudentProfile.CompetencyResult result =
                    profile.getProfile(Competency.MATHEMATICS);
                assertEquals(ProfileSource.SELF_ASSESSMENT, result.source());
                assertEquals(20.0, result.score(), 0.0001);
            },
            () -> {
                StudentProfile.CompetencyResult result =
                    profile.getProfile(Competency.DATABASES);
                assertEquals(ProfileSource.ACADEMIC, result.source());
                assertEquals(16.0, result.score(), 0.0001);
            });
    }

    @Test
    void returnsEmptyProfileWhenStudentHasNoEvidence() {
        when(studentRepository.existsById(42L)).thenReturn(true);
        when(academicRecordRepository.findByStudent_Id(42L))
            .thenReturn(List.of());
        when(selfAssessmentRepository.findByStudentId(42L))
            .thenReturn(List.of());

        StudentProfile profile = profileService.getProfileForStudent(42L);

        for (Competency competency : Competency.values()) {
            assertNull(profile.getProfile(competency).score());
        }
    }

    private static Student student() {
        return new Student(
            "51732",
            "Joao Xavier",
            "joao@example.com",
            "Engenharia Informatica",
            3);
    }
}

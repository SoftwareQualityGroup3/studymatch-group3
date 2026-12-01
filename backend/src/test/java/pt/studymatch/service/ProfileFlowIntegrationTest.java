package pt.studymatch.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import pt.studymatch.StudyMatchApplication;
import pt.studymatch.domain.AcademicRecord;
import pt.studymatch.domain.AcademicYear;
import pt.studymatch.domain.Competency;
import pt.studymatch.domain.CourseUnit;
import pt.studymatch.domain.ProfileSource;
import pt.studymatch.domain.Student;
import pt.studymatch.domain.StudentProfile;
import pt.studymatch.repository.AcademicRecordRepository;
import pt.studymatch.repository.CourseUnitRepository;
import pt.studymatch.repository.StudentRepository;

@SpringBootTest(
    classes = StudyMatchApplication.class,
    properties = {
        "studymatch.bootstrap.admin-username=",
        "studymatch.bootstrap.admin-password="
    })
@Transactional
class ProfileFlowIntegrationTest {

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private CourseUnitRepository courseUnitRepository;

    @Autowired
    private AcademicRecordRepository academicRecordRepository;

    @Autowired
    private ProfileService profileService;

    @Test
    void calculatesProfileFromPersistedAcademicRecord() {
        Student student = studentRepository.saveAndFlush(
            new Student(
                "TEST-PROFILE-1",
                "Estudante de Teste",
                "estudante.teste@example.com",
                "Curso de Teste",
                3));

        CourseUnit courseUnit = courseUnitRepository.saveAndFlush(
            new CourseUnit(
                "TEST-PROFILE-UC",
                "Unidade de Teste",
                6,
                Map.of(Competency.PROGRAMMING, 1.0)));

        academicRecordRepository.saveAndFlush(
            new AcademicRecord(
                student,
                courseUnit,
                new AcademicYear("2026/27"),
                1,
                BigDecimal.valueOf(18)));

        StudentProfile profile =
            profileService.getProfileForStudent(student.getId());
        StudentProfile.CompetencyResult result =
            profile.getProfile(Competency.PROGRAMMING);

        assertEquals(18.0, result.score(), 0.0001);
        assertEquals(1, result.evidenceCount());
        assertEquals(ProfileSource.ACADEMIC, result.source());
    }
}

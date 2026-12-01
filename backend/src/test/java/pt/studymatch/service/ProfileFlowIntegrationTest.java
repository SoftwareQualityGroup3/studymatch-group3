package pt.studymatch.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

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
        "spring.datasource.url=jdbc:h2:mem:profile-flow;DB_CLOSE_DELAY=-1;MODE=MySQL;NON_KEYWORDS=VALUE",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "studymatch.bootstrap.admin-username=",
        "studymatch.bootstrap.admin-password="
    })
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
                "51732",
                "Joao Xavier",
                "joao@example.com",
                "Engenharia Informatica",
                3));

        CourseUnit courseUnit = courseUnitRepository.saveAndFlush(
            new CourseUnit(
                "UC1",
                "Unidade 1",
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

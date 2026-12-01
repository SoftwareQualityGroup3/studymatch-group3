package pt.studymatch.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.Map;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import pt.studymatch.domain.AcademicRecord;
import pt.studymatch.domain.AcademicYear;
import pt.studymatch.domain.Competency;
import pt.studymatch.domain.CourseUnit;
import pt.studymatch.domain.Student;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

@DataJpaTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:academic-repositories;DB_CLOSE_DELAY=-1;NON_KEYWORDS=VALUE",
    "spring.flyway.enabled=false",
    "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class AcademicRepositoriesTest {

    @Autowired
    private AcademicRecordRepository academicRecordRepository;

    @Autowired
    private CourseUnitRepository courseUnitRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void findsAcademicRecordsAndCourseUnitById() {
        Student student = studentRepository.saveAndFlush(student());
        CourseUnit courseUnit = courseUnitRepository.saveAndFlush(
            courseUnit("UC1"));

        academicRecordRepository.saveAndFlush(
            record(student, courseUnit, 16));

        entityManager.clear();

        assertEquals(
            1,
            academicRecordRepository.findByStudent_Id(student.getId()).size());
        assertTrue(academicRecordRepository
            .existsByStudent_IdAndCourseUnit_Code(
                student.getId(), "UC1"));

        CourseUnit loaded = courseUnitRepository.findById("UC1").orElseThrow();
        assertEquals(
            1.0,
            loaded.weightFor(Competency.PROGRAMMING),
            0.0001);
    }

    @Test
    void rejectsDuplicateStudentAndCourseUnitRecord() {
        Student student = studentRepository.saveAndFlush(student());
        CourseUnit courseUnit = courseUnitRepository.saveAndFlush(
            courseUnit("UC1"));

        academicRecordRepository.saveAndFlush(
            record(student, courseUnit, 16));

        assertThrows(
            DataIntegrityViolationException.class,
            () -> academicRecordRepository.saveAndFlush(
                record(student, courseUnit, 18)));
    }

    private static Student student() {
        return new Student(
            "51732",
            "Joao Xavier",
            "joao@example.com",
            "Engenharia Informatica",
            3);
    }

    private static CourseUnit courseUnit(String code) {
        return new CourseUnit(
            code,
            "Unidade " + code,
            6,
            Map.of(Competency.PROGRAMMING, 1.0));
    }

    private static AcademicRecord record(
        Student student,
        CourseUnit courseUnit,
        int grade) {
        return new AcademicRecord(
            student,
            courseUnit,
            new AcademicYear("2026/27"),
            1,
            BigDecimal.valueOf(grade));
    }
}

package pt.studymatch.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.Map;

import jakarta.persistence.EntityManager;

import org.hibernate.SessionFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DataIntegrityViolationException;

import pt.studymatch.domain.AcademicRecord;
import pt.studymatch.domain.AcademicYear;
import pt.studymatch.domain.Competency;
import pt.studymatch.domain.CourseUnit;
import pt.studymatch.domain.Student;

@DataJpaTest(properties = {
    "spring.jpa.hibernate.ddl-auto=validate",
    "spring.jpa.properties.hibernate.generate_statistics=true"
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
        Student student = studentRepository.saveAndFlush(student("TEST-REPO-1"));
        Student otherStudent =
            studentRepository.saveAndFlush(student("TEST-REPO-2"));
        CourseUnit courseUnit = courseUnitRepository.saveAndFlush(
            courseUnit("TEST-UC-1"));

        academicRecordRepository.saveAndFlush(
            record(student, courseUnit, 16));
        academicRecordRepository.saveAndFlush(
            record(otherStudent, courseUnit, 18));

        entityManager.clear();

        var records = academicRecordRepository
            .findByStudent_Id(student.getId());
        assertEquals(1, records.size());
        assertEquals(student.getId(), records.get(0).getStudent().getId());
        assertTrue(academicRecordRepository
            .existsByStudent_IdAndCourseUnit_Code(
                student.getId(), "TEST-UC-1"));

        CourseUnit loaded = courseUnitRepository.findById("TEST-UC-1")
            .orElseThrow();
        assertEquals(
            1.0,
            loaded.weightFor(Competency.PROGRAMMING),
            0.0001);
    }

    @Test
    void loadsAcademicRecordsWithASingleQuery() {
        Student student = studentRepository.saveAndFlush(student("TEST-REPO-N1"));
        for (int i = 1; i <= 5; i++) {
            CourseUnit courseUnit = courseUnitRepository.saveAndFlush(
                courseUnit("TEST-UC-N1-" + i));
            academicRecordRepository.saveAndFlush(
                record(student, courseUnit, 10 + i));
        }
        entityManager.clear();

        var statistics = entityManager.getEntityManagerFactory()
            .unwrap(SessionFactory.class)
            .getStatistics();
        statistics.clear();

        var records = academicRecordRepository
            .findByStudent_Id(student.getId());
        // acede a tudo o que o cálculo do perfil usa
        records.forEach(r -> {
            r.getStudent().getId();
            r.getCourseUnit().weightFor(Competency.PROGRAMMING);
        });

        assertEquals(5, records.size());
        assertEquals(1, statistics.getPrepareStatementCount());
    }

    @Test
    void rejectsDuplicateStudentAndCourseUnitRecord() {
        Student student = studentRepository.saveAndFlush(student("TEST-REPO-3"));
        CourseUnit courseUnit = courseUnitRepository.saveAndFlush(
            courseUnit("TEST-UC-2"));

        academicRecordRepository.saveAndFlush(
            record(student, courseUnit, 16));

        assertThrows(
            DataIntegrityViolationException.class,
            () -> academicRecordRepository.saveAndFlush(
                record(student, courseUnit, 18)));
    }

    private static Student student(String number) {
        return new Student(
            number,
            "Estudante de Teste",
            "estudante.teste@example.com",
            "Curso de Teste",
            3);
    }

    private static CourseUnit courseUnit(String code) {
        return new CourseUnit(
            code,
            "Unidade de Teste",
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

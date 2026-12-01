package pt.studymatch.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import pt.studymatch.domain.AcademicRecord;
import pt.studymatch.domain.AcademicYear;
import pt.studymatch.domain.Competency;
import pt.studymatch.domain.CourseUnit;
import pt.studymatch.domain.ProfileSource;
import pt.studymatch.domain.Student;
import pt.studymatch.domain.StudentProfile;

// substitui os testes da autoavaliação: a regra mudou com o ADR-004
class ProfileCalculatorColdStartTest {

    private final ProfileCalculator calculator = new ProfileCalculator();

    private StudentProfile.CompetencyResult programming(List<AcademicRecord> records,
                                                        Map<Competency, Double> tests) {
        return calculator.calculate(records, tests).getProfile(Competency.PROGRAMMING);
    }

    @Test
    void usesTheTestWhenThereAreNoGrades() {
        var result = programming(List.of(), Map.of(Competency.PROGRAMMING, 16.0));

        assertEquals(16.0, result.score(), 0.001);
        assertEquals(1, result.evidenceCount());
        assertEquals(ProfileSource.TEST, result.source());
        assertEquals(0.3333, result.confidence(), 0.001);
    }

    @Test
    void mixesGradesAndTest() {
        var result = programming(List.of(record("UC1", 12)),
            Map.of(Competency.PROGRAMMING, 18.0));

        assertEquals(13.8, result.score(), 0.001);
        assertEquals(2, result.evidenceCount());
        assertEquals(ProfileSource.MIXED, result.source());
        assertEquals(0.5, result.confidence(), 0.001);
    }

    @Test
    void moreGradesRaiseTheConfidenceButNotTheWeights() {
        var result = programming(
            List.of(record("UC1", 12), record("UC2", 12), record("UC3", 12)),
            Map.of(Competency.PROGRAMMING, 18.0));

        // a nota continua 70/30; só a confiança sobe: 4 / 6
        assertEquals(13.8, result.score(), 0.001);
        assertEquals(4, result.evidenceCount());
        assertEquals(0.6667, result.confidence(), 0.001);
    }

    @Test
    void usesOnlyTheGradesWhenThereIsNoTest() {
        var result = programming(List.of(record("UC1", 12)), Map.of());

        assertEquals(12.0, result.score(), 0.001);
        assertEquals(1, result.evidenceCount());
        assertEquals(ProfileSource.ACADEMIC, result.source());
    }

    @Test
    void withoutEvidenceNothingIsInvented() {
        var result = programming(List.of(), Map.of());

        assertNull(result.score());
        assertNull(result.source());
        assertEquals(0, result.evidenceCount());
        assertEquals(0.0, result.confidence(), 0.001);
    }

    @Test
    void aTestOnlyAffectsItsOwnCompetency() {
        StudentProfile profile =
            calculator.calculate(List.of(), Map.of(Competency.DATABASES, 10.0));

        assertEquals(10.0, profile.getProfile(Competency.DATABASES).score(), 0.001);
        assertNull(profile.getProfile(Competency.PROGRAMMING).score());
    }

    // nota numa unidade curricular que só conta para Programação
    private AcademicRecord record(String code, int grade) {
        Student student = new Student("1001", "Ana", "ana@example.com", "LEI", 3);
        CourseUnit courseUnit = new CourseUnit(code, "Unidade " + code, 6,
            Map.of(Competency.PROGRAMMING, 1.0));

        return new AcademicRecord(student, courseUnit, new AcademicYear("2026/27"), 1,
            BigDecimal.valueOf(grade));
    }
}

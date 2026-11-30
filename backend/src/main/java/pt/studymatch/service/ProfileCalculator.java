package pt.studymatch.service;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;
import pt.studymatch.domain.AcademicRecord;
import pt.studymatch.domain.Competency;
import pt.studymatch.domain.ProfileSource;
import pt.studymatch.domain.StudentProfile;
import pt.studymatch.domain.StudentProfile.CompetencyResult;

@Component
public class ProfileCalculator {

    // Regras de combinação e de confiança.
    private final ColdStartCalculator coldStartCalculator = new ColdStartCalculator();

    /** Perfil só com as notas (sem testes). */
    public StudentProfile calculate(List<AcademicRecord> records) {
        return calculate(records, Map.of());
    }

    /**
     * Perfil com as notas e os resultados dos testes terminados.
     *
     * @param testScores resultado (0 a 20) por competência; sem entrada = sem teste
     */
    public StudentProfile calculate(List<AcademicRecord> records,
                                    Map<Competency, Double> testScores) {

        Map<Competency, CompetencyResult> profiles = new EnumMap<>(Competency.class);

        for (Competency competency : Competency.values()) {
            profiles.put(competency,
                calculateForCompetency(records, testScores.get(competency), competency));
        }

        return new StudentProfile(profiles);
    }

    private CompetencyResult calculateForCompetency(List<AcademicRecord> records,
                                                    Double testScore,
                                                    Competency competency) {
        double totalWeightedGrade = 0.0;
        double totalWeight = 0.0;
        int gradeCount = 0;

        for (AcademicRecord record : records) {
            double grade = record.getGrade().doubleValue();

            if (grade < 0 || grade > 20) {
                throw new IllegalArgumentException("Grade must be between 0 and 20");
            }

            if (record.getCourseUnit().getCompetencyWeights().isEmpty()) {
                throw new IllegalArgumentException(
                    "Course unit must have at least one competency weight");
            }

            // O peso está na unidade curricular e depende da competência.
            double weight = record.getCourseUnit().weightFor(competency);

            if (weight < 0 || weight > 1) {
                throw new IllegalArgumentException("Weight must be between 0 and 1");
            }

            if (weight > 0) {
                totalWeightedGrade += grade * weight;
                totalWeight += weight;
                gradeCount++;
            }
        }

        // Média ponderada das notas; null se não houver nenhuma.
        Double academicScore = totalWeight > 0.0 ? totalWeightedGrade / totalWeight : null;

        // E = número de notas, mais 1 se o teste estiver terminado.
        int evidenceCount = gradeCount + (testScore != null ? 1 : 0);

        return new CompetencyResult(
            coldStartCalculator.combine(academicScore, testScore),
            evidenceCount,
            sourceOf(academicScore, testScore),
            coldStartCalculator.confidence(evidenceCount));
    }

    // Sem notas nem teste não há origem.
    private ProfileSource sourceOf(Double academicScore, Double testScore) {
        if (academicScore != null && testScore != null) {
            return ProfileSource.MIXED;
        }
        if (academicScore != null) {
            return ProfileSource.ACADEMIC;
        }
        return testScore != null ? ProfileSource.TEST : null;
    }
}

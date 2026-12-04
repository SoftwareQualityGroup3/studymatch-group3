package pt.studymatch.service.matching;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import pt.studymatch.domain.Competency;
import pt.studymatch.domain.ProfileSource;

/** Os 8 estudantes do exemplo de docs/matching-strategy.md (secção 9). */
final class ExampleStudents {

    static final MatchingStudent ANA = student(1, "Ana", 16, 2, 8, 2, 14, 2);
    static final MatchingStudent BRUNO = student(2, "Bruno", 10, 2, 15, 2, 12, 2);
    static final MatchingStudent CARLA = student(3, "Carla", 18, 1, 12, 2, 6, 2);
    static final MatchingStudent DIOGO = student(4, "Diogo", 15, 6, 7, 2, 13, 2);
    static final MatchingStudent EVA = student(5, "Eva", 9, 2, 16, 6, 5, 2);
    static final MatchingStudent FILIPE = student(6, "Filipe", 7, 2, 13, 2, 15, 2);
    static final MatchingStudent GIL = new MatchingStudent(7L, "Gil", Map.of());
    static final MatchingStudent HELENA = new MatchingStudent(8L, "Helena", Map.of());

    static final List<MatchingStudent> ALL =
        List.of(ANA, BRUNO, CARLA, DIOGO, EVA, FILIPE, GIL, HELENA);

    /** Geração anterior: {Ana, Diogo, Eva, Gil} e {Bruno, Carla, Filipe, Helena}. */
    static final List<Set<Long>> PREVIOUS = List.of(Set.of(1L, 4L, 5L, 7L), Set.of(2L, 3L, 6L, 8L));

    private ExampleStudents() {
        // só tem dados de teste
    }

    /** Cada competência com nível e número de evidências E; Engenharia de Software fica sem dados. */
    static MatchingStudent student(long id, String name,
                                   double programming, int programmingEvidence,
                                   double mathematics, int mathematicsEvidence,
                                   double databases, int databasesEvidence) {
        Map<Competency, CompetencyLevel> levels = new EnumMap<>(Competency.class);
        levels.put(Competency.PROGRAMMING, level(programming, programmingEvidence));
        levels.put(Competency.MATHEMATICS, level(mathematics, mathematicsEvidence));
        levels.put(Competency.DATABASES, level(databases, databasesEvidence));
        return new MatchingStudent(id, name, levels);
    }

    /** T = E / (E + 2), como no ADR-004. */
    static CompetencyLevel level(double level, int evidence) {
        return new CompetencyLevel(level, ProfileSource.MIXED, evidence / (evidence + 2.0));
    }
}

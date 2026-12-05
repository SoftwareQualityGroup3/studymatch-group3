package pt.studymatch.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import pt.studymatch.domain.Competency;
import pt.studymatch.domain.GroupingContext;
import pt.studymatch.domain.ProfileSource;
import pt.studymatch.domain.Student;
import pt.studymatch.domain.StudentProfile;
import pt.studymatch.dto.CompetencySummary;
import pt.studymatch.dto.GenerationResponse;
import pt.studymatch.dto.GroupMemberResponse;
import pt.studymatch.dto.GroupResponse;
import pt.studymatch.repository.GroupingContextRepository;
import pt.studymatch.repository.StudentRepository;
import pt.studymatch.service.matching.GroupExplanation.Resilience;
import pt.studymatch.service.matching.GroupExplanation.Status;

// precisa de MySQL (DB_NAME=studymatch_test); no fim a transação é anulada.
// Os perfis são simulados (ProfileService), para os estudantes terem níveis conhecidos;
// tudo o resto (matcher, gravação em JSON, leitura) é o código real.
@SpringBootTest
@Transactional
class GroupExplanationPersistenceIntegrationTest {

    @MockitoBean
    private ProfileService profiles;

    @Autowired
    private GroupGenerationService service;

    @Autowired
    private StudentRepository students;

    @Autowired
    private GroupingContextRepository contexts;

    @Autowired
    private EntityManager entityManager;

    /** 12 estudantes (3 grupos de 4); o 6.º e o 12.º não têm evidência. */
    private List<Student> twelveStudents() {
        List<Student> saved = new ArrayList<>();
        for (int i = 1; i <= 12; i++) {
            Student student = students.save(new Student("IT134X-" + i, "Aluno IT134X " + i, null, null, 1));
            when(profiles.getProfileForStudent(student.getId())).thenReturn(profile(i));
            saved.add(student);
        }
        return saved;
    }

    private static StudentProfile profile(int i) {
        Map<Competency, StudentProfile.CompetencyResult> results = new EnumMap<>(Competency.class);
        if (i % 6 != 0) {
            for (Competency competency : Competency.values()) {
                int k = competency.ordinal();
                if ((i + k) % 5 == 0) {
                    continue; // competência sem dados
                }
                double level = ((i * 37 + k * 11) % 41) / 2.0; // 0 a 20
                double confidence = 0.2 + ((i * 13 + k * 3) % 9) / 10.0; // 0,2 a 1,0
                results.put(competency, new StudentProfile.CompetencyResult(level, 2, ProfileSource.MIXED, confidence));
            }
        }
        return new StudentProfile(results);
    }

    private Long saveContext(List<Student> eligible) {
        GroupingContext context = new GroupingContext("IT134X contexto", null);
        context.replaceEligibleStudents(new LinkedHashSet<>(eligible));
        return contexts.save(context).getId();
    }

    @Test
    void savedExplanationMatchesTheSavedMembersAfterReloading() {
        List<Student> all = twelveStudents();
        Long contextId = saveContext(all);

        GenerationResponse created = service.generate(contextId);
        entityManager.flush();
        entityManager.clear();

        GenerationResponse loaded = service.findById(created.id());

        assertEquals(3, loaded.groups().size());
        Set<Long> welcomed = new HashSet<>();
        for (GroupResponse group : loaded.groups()) {
            assertExplanationMatchesMembers(group);
            welcomed.addAll(group.explanation().welcomedStudents());
        }
        assertEquals(Set.of(all.get(5).getId(), all.get(11).getId()), welcomed);
    }

    @Test
    void repetitionReasonMatchesTheGroupsOfThePreviousGeneration() {
        Long contextId = saveContext(twelveStudents());

        GenerationResponse first = service.generate(contextId);
        GenerationResponse second = service.generate(contextId);
        entityManager.flush();
        entityManager.clear();

        List<Set<Long>> previous = first.groups().stream().map(GroupExplanationPersistenceIntegrationTest::ids).toList();

        GenerationResponse loaded = service.findById(second.id());
        for (GroupResponse group : loaded.groups()) {
            List<Long> ids = group.members().stream().map(GroupMemberResponse::id).toList();
            int repeated = 0;
            for (int a = 0; a < ids.size(); a++) {
                for (int b = a + 1; b < ids.size(); b++) {
                    Long x = ids.get(a);
                    Long y = ids.get(b);
                    if (previous.stream().anyMatch(old -> old.contains(x) && old.contains(y))) {
                        repeated++;
                    }
                }
            }
            String expected = repeated == 0
                ? "Nenhum par repete a geração anterior."
                : repeated == 1 ? "1 par já junto na geração anterior."
                    : repeated + " pares já juntos na geração anterior.";

            assertTrue(group.explanation().reasons().contains(expected),
                "grupo " + group.number() + ": esperado '" + expected + "' em " + group.explanation().reasons());
        }
    }

    @Test
    void firstGenerationHasNoRepetitionReason() {
        Long contextId = saveContext(twelveStudents());

        GenerationResponse first = service.generate(contextId);
        entityManager.flush();
        entityManager.clear();

        for (GroupResponse group : service.findById(first.id()).groups()) {
            assertFalse(group.explanation().reasons().stream().anyMatch(reason -> reason.contains("geração anterior")),
                "grupo " + group.number());
        }
    }

    private static Set<Long> ids(GroupResponse group) {
        return group.members().stream().map(GroupMemberResponse::id).collect(Collectors.toSet());
    }

    /** Recalcula a resiliência, os acolhidos e o mapa de ajuda a partir dos membros guardados. */
    private static void assertExplanationMatchesMembers(GroupResponse group) {
        String where = "grupo " + group.number();
        List<Resilience> expectedResilience = new ArrayList<>();

        for (Competency competency : Competency.values()) {
            int strong = 0;
            for (GroupMemberResponse member : group.members()) {
                CompetencySummary summary = summaryOf(member, competency);
                if (summary != null && summary.level() >= 12 && summary.confidence() >= 0.4) {
                    strong++;
                }
            }
            expectedResilience.add(new Resilience(competency,
                strong >= 2 ? Status.GREEN : strong == 1 ? Status.YELLOW : Status.RED, strong));
        }
        assertEquals(expectedResilience, group.explanation().resilience(), "resiliência, " + where);

        long red = expectedResilience.stream().filter(item -> item.status() == Status.RED).count();
        long redReasons = group.explanation().reasons().stream()
            .filter(reason -> reason.startsWith("Ninguém no grupo é forte em "))
            .count();
        assertEquals(red, redReasons, "razões de resiliência vermelha, " + where);

        Set<Long> expectedWelcomed = group.members().stream()
            .filter(member -> member.profileSummary().isEmpty())
            .map(GroupMemberResponse::id)
            .collect(Collectors.toSet());
        assertEquals(expectedWelcomed, new HashSet<>(group.explanation().welcomedStudents()), "acolhidos, " + where);

        Set<String> expectedHelp = new HashSet<>();
        for (GroupMemberResponse high : group.members()) {
            for (GroupMemberResponse low : group.members()) {
                for (Competency competency : Competency.values()) {
                    CompetencySummary a = summaryOf(high, competency);
                    CompetencySummary b = summaryOf(low, competency);
                    if (high == low || a == null || b == null) {
                        continue;
                    }
                    double gap = a.level() - b.level();
                    if (gap >= 2 && gap <= 8) {
                        expectedHelp.add(high.name() + ">" + low.name() + ":" + competency + ":" + gap);
                    }
                }
            }
        }
        Set<String> actualHelp = group.explanation().helpMap().stream()
            .map(help -> help.helperName() + ">" + help.helpedName() + ":" + help.competency() + ":" + help.points())
            .collect(Collectors.toSet());
        assertEquals(expectedHelp, actualHelp, "mapa de ajuda, " + where);
    }

    private static CompetencySummary summaryOf(GroupMemberResponse member, Competency competency) {
        return member.profileSummary().stream()
            .filter(summary -> summary.competency() == competency)
            .findFirst()
            .orElse(null);
    }
}

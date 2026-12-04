package pt.studymatch.service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pt.studymatch.domain.AppUser;
import pt.studymatch.domain.Competency;
import pt.studymatch.domain.GroupGeneration;
import pt.studymatch.domain.GroupingContext;
import pt.studymatch.domain.Student;
import pt.studymatch.domain.StudentGroup;
import pt.studymatch.domain.StudentGroupMember;
import pt.studymatch.domain.StudentProfile;
import pt.studymatch.dto.CompetencySummary;
import pt.studymatch.dto.GenerationResponse;
import pt.studymatch.dto.GenerationSummaryResponse;
import pt.studymatch.dto.GroupMemberResponse;
import pt.studymatch.dto.GroupResponse;
import pt.studymatch.dto.GroupSnapshot;
import pt.studymatch.dto.MyGroupResponse;
import pt.studymatch.exception.GroupGenerationNotFoundException;
import pt.studymatch.exception.GroupingContextNotFoundException;
import pt.studymatch.repository.AppUserRepository;
import pt.studymatch.repository.GroupGenerationRepository;
import pt.studymatch.repository.GroupingContextRepository;
import pt.studymatch.repository.StudentGroupMemberRepository;
import pt.studymatch.service.matching.CompetencyLevel;
import pt.studymatch.service.matching.GroupMatcher;
import pt.studymatch.service.matching.MatchedGroup;
import pt.studymatch.service.matching.MatchingRules;
import pt.studymatch.service.matching.MatchingStudent;
import tools.jackson.databind.json.JsonMapper;

/** Gera, guarda e consulta grupos. */
@Service
public class GroupGenerationService {

    private final GroupingContextRepository contextRepository;
    private final GroupGenerationRepository generationRepository;
    private final StudentGroupMemberRepository memberRepository;
    private final AppUserRepository appUserRepository;
    private final ProfileService profileService;
    private final GroupMatcher groupMatcher;
    private final JsonMapper jsonMapper;

    public GroupGenerationService(GroupingContextRepository contextRepository,
                                  GroupGenerationRepository generationRepository,
                                  StudentGroupMemberRepository memberRepository,
                                  AppUserRepository appUserRepository,
                                  ProfileService profileService,
                                  GroupMatcher groupMatcher,
                                  JsonMapper jsonMapper) {
        this.contextRepository = contextRepository;
        this.generationRepository = generationRepository;
        this.memberRepository = memberRepository;
        this.appUserRepository = appUserRepository;
        this.profileService = profileService;
        this.groupMatcher = groupMatcher;
        this.jsonMapper = jsonMapper;
    }

    // Tudo ou nada: se algo falhar, nenhuma linha fica gravada.
    @Transactional
    public GenerationResponse generate(Long contextId) {
        GroupingContext context = contextRepository.findById(contextId)
            .orElseThrow(() -> new GroupingContextNotFoundException(contextId));

        Map<Long, Student> students = context.getEligibleStudents().stream()
            .collect(Collectors.toMap(Student::getId, Function.identity()));

        Map<Long, MatchingStudent> candidates = students.values().stream()
            .map(this::toMatchingStudent)
            .collect(Collectors.toMap(MatchingStudent::id, Function.identity()));

        List<Set<Long>> previousGroups = generationRepository
            .findFirstByContextIdOrderByIdDesc(contextId)
            .map(this::studentIdsByGroup)
            .orElse(List.of());

        List<MatchedGroup> matched = groupMatcher.match(
            candidates.values().stream()
                .sorted(Comparator.comparing(MatchingStudent::id))
                .toList(),
            previousGroups);

        GroupGeneration generation = new GroupGeneration(context, groupMatcher.strategyName());
        int number = 1;

        for (MatchedGroup group : matched) {
            GroupSnapshot snapshot = new GroupSnapshot(
                group.scoreTerms(),
                group.studentIds().stream()
                    .map(id -> toMemberResponse(candidates.get(id)))
                    .toList(),
                group.explanation());

            generation.addGroup(
                number++,
                group.score(),
                jsonMapper.writeValueAsString(snapshot),
                group.studentIds().stream().map(students::get).toList());
        }

        return toResponse(generationRepository.save(generation));
    }

    @Transactional(readOnly = true)
    public List<GenerationSummaryResponse> findByContext(Long contextId) {
        if (!contextRepository.existsById(contextId)) {
            throw new GroupingContextNotFoundException(contextId);
        }

        return generationRepository.findByContextIdOrderByIdDesc(contextId).stream()
            .map(generation -> new GenerationSummaryResponse(
                generation.getId(),
                generation.getGeneratedAt(),
                generation.getStrategy()))
            .toList();
    }

    @Transactional(readOnly = true)
    public GenerationResponse findById(Long generationId) {
        return generationRepository.findById(generationId)
            .map(this::toResponse)
            .orElseThrow(() -> new GroupGenerationNotFoundException(generationId));
    }

    @Transactional(readOnly = true)
    public List<MyGroupResponse> findMyGroups(String username) {
        AppUser user = appUserRepository.findByUsername(username)
            .orElseThrow(() -> new AccessDeniedException("Unknown user"));

        // conta de estudante ainda sem estudante associado
        if (user.getStudent() == null) {
            return List.of();
        }

        return memberRepository.findInLatestGenerations(user.getStudent().getId()).stream()
            .map(this::toMyGroup)
            .toList();
    }

    private MatchingStudent toMatchingStudent(Student student) {
        StudentProfile profile = profileService.getProfileForStudent(student.getId());

        Map<Competency, CompetencyLevel> levels = profile.getProfiles().entrySet().stream()
            .filter(entry -> entry.getValue().score() != null)
            .collect(Collectors.toMap(
                Map.Entry::getKey,
                entry -> new CompetencyLevel(
                    entry.getValue().score(),
                    entry.getValue().source(),
                    entry.getValue().confidence())));

        return new MatchingStudent(student.getId(), student.getName(), levels);
    }

    private GroupMemberResponse toMemberResponse(MatchingStudent student) {
        List<CompetencySummary> summary = student.levels().entrySet().stream()
            .sorted(Map.Entry.comparingByKey())
            .map(entry -> new CompetencySummary(
                entry.getKey(),
                entry.getValue().level(),
                entry.getValue().source(),
                entry.getValue().confidence()))
            .toList();

        return new GroupMemberResponse(student.id(), student.name(), summary);
    }

    private List<Set<Long>> studentIdsByGroup(GroupGeneration generation) {
        return generation.getGroups().stream()
            .map(group -> group.getMembers().stream()
                .map(member -> member.getStudent().getId())
                .collect(Collectors.toSet()))
            .toList();
    }

    private GenerationResponse toResponse(GroupGeneration generation) {
        List<GroupResponse> groups = generation.getGroups().stream()
            .map(group -> {
                GroupSnapshot snapshot = readSnapshot(group);
                return new GroupResponse(
                    group.getNumber(),
                    group.getScore(),
                    snapshot.scoreTerms(),
                    snapshot.members(),
                    snapshot.explanation());
            })
            .toList();

        return new GenerationResponse(
            generation.getId(),
            generation.getContext().getId(),
            generation.getGeneratedAt(),
            generation.getStrategy(),
            groups);
    }

    private MyGroupResponse toMyGroup(StudentGroupMember membership) {
        GroupGeneration generation = membership.getGeneration();
        StudentGroup group = membership.getGroup();
        List<GroupMemberResponse> members = readSnapshot(group).members();

        List<Competency> covered = members.stream()
            .flatMap(member -> member.profileSummary().stream())
            .filter(summary -> summary.level() >= MatchingRules.STRONG_LEVEL
                && summary.confidence() >= MatchingRules.STRONG_CONFIDENCE)
            .map(CompetencySummary::competency)
            .distinct()
            .sorted()
            .toList();

        return new MyGroupResponse(
            generation.getContext().getId(),
            generation.getContext().getName(),
            generation.getId(),
            generation.getGeneratedAt(),
            group.getNumber(),
            members.stream().map(GroupMemberResponse::name).toList(),
            covered);
    }

    private GroupSnapshot readSnapshot(StudentGroup group) {
        return jsonMapper.readValue(group.getExplanation(), GroupSnapshot.class);
    }
}

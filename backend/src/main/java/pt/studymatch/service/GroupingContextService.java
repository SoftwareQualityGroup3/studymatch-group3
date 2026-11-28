package pt.studymatch.service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pt.studymatch.domain.AppUser;
import pt.studymatch.domain.CourseUnit;
import pt.studymatch.domain.GroupingContext;
import pt.studymatch.domain.Student;
import pt.studymatch.dto.GroupingContextCreateRequest;
import pt.studymatch.dto.GroupingContextResponse;
import pt.studymatch.dto.GroupingContextStudentsRequest;
import pt.studymatch.exception.CourseUnitNotFoundException;
import pt.studymatch.exception.DuplicateGroupingContextNameException;
import pt.studymatch.exception.GroupingContextNotFoundException;
import pt.studymatch.exception.StudentNotFoundException;
import pt.studymatch.repository.AppUserRepository;
import pt.studymatch.repository.CourseUnitRepository;
import pt.studymatch.repository.GroupingContextRepository;
import pt.studymatch.repository.StudentRepository;

/**
 * Regras dos contextos de agrupamento: criar, listar, consultar
 * e trocar os estudantes elegíveis.
 */
@Service
public class GroupingContextService {

    private final GroupingContextRepository groupingContextRepository;
    private final StudentRepository studentRepository;
    private final CourseUnitRepository courseUnitRepository;
    private final AppUserRepository appUserRepository;

    // O Spring entrega os repositórios (injeção de dependências).
    public GroupingContextService(
        GroupingContextRepository groupingContextRepository,
        StudentRepository studentRepository,
        CourseUnitRepository courseUnitRepository,
        AppUserRepository appUserRepository
    ) {
        this.groupingContextRepository = groupingContextRepository;
        this.studentRepository = studentRepository;
        this.courseUnitRepository = courseUnitRepository;
        this.appUserRepository = appUserRepository;
    }

    // Cria o contexto e regista quem o criou como dono.
    @Transactional
    public GroupingContextResponse create(GroupingContextCreateRequest request,
                                          String ownerUsername) {
        AppUser owner = findUser(ownerUsername);
        String name = request.name().trim();

        // Não pode haver dois contextos com o mesmo nome (409).
        if (groupingContextRepository.existsByName(name)) {
            throw new DuplicateGroupingContextNameException(name);
        }

        CourseUnit courseUnit = findCourseUnit(request.courseUnitCode());

        Set<Student> students = findEligibleStudents(request.studentIds());

        GroupingContext context = new GroupingContext(name, courseUnit);
        context.assignOwner(owner.getId());
        context.replaceEligibleStudents(students);

        return GroupingContextResponse.from(
            groupingContextRepository.save(context)
        );
    }

    // Todos os contextos (usado pelos Serviços Académicos).
    @Transactional(readOnly = true)
    public List<GroupingContextResponse> findAll() {
        return groupingContextRepository.findAll().stream()
            .map(GroupingContextResponse::from)
            .toList();
    }

    // Só os contextos do docente que está a pedir.
    @Transactional(readOnly = true)
    public List<GroupingContextResponse> findAllOwnedBy(String username) {
        AppUser owner = findUser(username);

        return groupingContextRepository.findByOwnerUserId(owner.getId()).stream()
            .map(GroupingContextResponse::from)
            .toList();
    }

    // Um contexto pelo id; se não existir, 404.
    @Transactional(readOnly = true)
    public GroupingContextResponse findById(Long id) {
        GroupingContext context = groupingContextRepository.findById(id)
            .orElseThrow(() -> new GroupingContextNotFoundException(id));

        return GroupingContextResponse.from(context);
    }

    // Substitui a lista de estudantes elegíveis.
    @Transactional
    public GroupingContextResponse replaceStudents(
        Long id,
        GroupingContextStudentsRequest request
    ) {
        GroupingContext context = groupingContextRepository.findById(id)
            .orElseThrow(() -> new GroupingContextNotFoundException(id));

        Set<Student> students = findEligibleStudents(request.studentIds());
        context.replaceEligibleStudents(students);

        // Não é preciso save: as alterações são gravadas no fim da transação.
        return GroupingContextResponse.from(context);
    }

    // O utilizador autenticado tem de existir na base de dados.
    private AppUser findUser(String username) {
        return appUserRepository.findByUsername(username)
            .orElseThrow(() -> new AccessDeniedException("Unknown user"));
    }

    // A unidade curricular é opcional; se vier, tem de existir.
    private CourseUnit findCourseUnit(String courseUnitCode) {
        if (courseUnitCode == null || courseUnitCode.isBlank()) {
            return null;
        }

        return courseUnitRepository.findById(courseUnitCode.trim())
            .orElseThrow(() ->
                new CourseUnitNotFoundException(courseUnitCode.trim())
            );
    }

    // Valida a lista de ids e carrega os estudantes.
    private Set<Student> findEligibleStudents(List<Long> studentIds) {
        if (studentIds == null || studentIds.isEmpty()) {
            throw new IllegalArgumentException("Student list must not be empty");
        }

        // Um Set não aceita repetidos: se ficar mais pequeno, havia ids repetidos.
        Set<Long> uniqueIds = new LinkedHashSet<>(studentIds);

        if (uniqueIds.size() != studentIds.size()) {
            throw new IllegalArgumentException(
                "Student ids must not contain repeated ids"
            );
        }

        Set<Student> students = new LinkedHashSet<>();

        for (Long studentId : studentIds) {
            Student student = studentRepository.findById(studentId)
                .orElseThrow(() ->
                    new StudentNotFoundException(studentId)
                );

            students.add(student);
        }

        return students;
    }
}

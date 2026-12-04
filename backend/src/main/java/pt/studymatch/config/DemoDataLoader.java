package pt.studymatch.config;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import pt.studymatch.domain.AcademicRecord;
import pt.studymatch.domain.AcademicYear;
import pt.studymatch.domain.AppUser;
import pt.studymatch.domain.Competency;
import pt.studymatch.domain.CourseUnit;
import pt.studymatch.domain.GroupingContext;
import pt.studymatch.domain.Role;
import pt.studymatch.domain.Student;
import pt.studymatch.domain.TestSession;
import pt.studymatch.repository.AcademicRecordRepository;
import pt.studymatch.repository.AppUserRepository;
import pt.studymatch.repository.CourseUnitRepository;
import pt.studymatch.repository.GroupingContextRepository;
import pt.studymatch.repository.StudentRepository;
import pt.studymatch.repository.TestSessionRepository;

/**
 * Carrega dados de demonstração (S3-20) quando o perfil "demo" está ativo.
 *
 * Os dados são fictícios e servem para a demonstração, o Postman, o JMeter e o ZAP.
 * Pode correr várias vezes: o que já existe não é repetido nem alterado.
 */
@Component
@Profile("demo")
public class DemoDataLoader implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataLoader.class);

    /** Palavra-passe de todas as contas de demonstração (documentada no README). */
    static final String DEMO_PASSWORD = "StudyMatchDemo1";

    static final String ACADEMIC_SERVICES_USERNAME = "demo.sa";
    static final String TEACHER_1_USERNAME = "demo.docente1";
    static final String TEACHER_2_USERNAME = "demo.docente2";

    static final String CONTEXT_1_NAME = "Demo - turma completa (Docente 1)";
    static final String CONTEXT_2_NAME = "Demo - turma reduzida (Docente 2)";

    private static final String NUMBER_PREFIX = "DEMO";

    // quando cada unidade curricular foi feita: ano letivo e semestre
    private static final Map<String, Period> PERIODS = Map.of(
        "PROG1", new Period("2024/25", 1),
        "ALGA", new Period("2024/25", 1),
        "CALC", new Period("2024/25", 2),
        "BD", new Period("2025/26", 1),
        "WEB", new Period("2025/26", 1),
        "ES", new Period("2025/26", 2));

    private static final String EI = "Engenharia Informática";
    private static final String CD = "Ciência de Dados";
    private static final String SI = "Sistemas de Informação";

    private static final Competency PROG = Competency.PROGRAMMING;
    private static final Competency MATH = Competency.MATHEMATICS;
    private static final Competency DB = Competency.DATABASES;
    private static final Competency SE = Competency.SOFTWARE_ENGINEERING;

    /**
     * Os 23 estudantes (permite o exemplo 5+5+5+4+4).
     * Percursos: 8 com notas e testes, 5 só com teste, 6 só com notas e 4 sem nada.
     * Complementares: 001, 007 e 016 são fortes em Bases de Dados e fracos em Matemática;
     * 002, 014 e 019 são o contrário (Matemática forte e Bases de Dados fraca).
     */
    private static final List<DemoStudent> STUDENTS = List.of(
        // notas e testes
        new DemoStudent(1, "Ana Ferreira", EI, 3,
            Map.of("PROG1", 15.0, "ALGA", 8.0, "CALC", 7.5, "BD", 18.5, "WEB", 14.0, "ES", 16.0),
            Map.of(DB, 17.5, MATH, 9.0)),
        new DemoStudent(2, "Bruno Matos", EI, 3,
            Map.of("PROG1", 13.0, "ALGA", 18.0, "CALC", 17.5, "BD", 8.0, "WEB", 12.0, "ES", 11.0),
            Map.of(MATH, 18.0, DB, 7.0)),
        new DemoStudent(3, "Carla Nogueira", CD, 2,
            Map.of("PROG1", 17.0, "ALGA", 14.0, "CALC", 13.0, "BD", 12.0),
            Map.of(PROG, 18.0, SE, 11.0)),
        new DemoStudent(4, "Diogo Pereira", SI, 2,
            Map.of("PROG1", 9.0, "ALGA", 11.0, "CALC", 10.0, "BD", 15.0, "ES", 17.0),
            Map.of(SE, 16.5, PROG, 8.0)),
        new DemoStudent(5, "Eva Lopes", EI, 2,
            Map.of("PROG1", 12.0, "ALGA", 15.0, "BD", 13.0),
            Map.of(PROG, 12.5, MATH, 14.0)),
        new DemoStudent(6, "Fábio Santos", CD, 3,
            Map.of("PROG1", 16.0, "WEB", 15.0, "BD", 10.0, "ALGA", 6.0, "CALC", 9.0),
            Map.of(DB, 11.0, MATH, 7.5, PROG, 17.0)),
        new DemoStudent(7, "Gabriela Rocha", SI, 3,
            Map.of("BD", 17.0, "ES", 18.0, "WEB", 16.0, "PROG1", 11.0, "ALGA", 7.0),
            Map.of(DB, 16.0, SE, 17.0, MATH, 8.0)),
        new DemoStudent(8, "Hugo Almeida", EI, 4,
            Map.of("PROG1", 14.0, "ALGA", 12.0, "CALC", 12.0, "BD", 13.0, "WEB", 14.0, "ES", 13.0),
            Map.of(PROG, 15.0, MATH, 12.0, DB, 13.0, SE, 12.0)),
        // só teste
        new DemoStudent(9, "Inês Carvalho", EI, 1, Map.of(),
            Map.of(MATH, 16.5, PROG, 9.5)),
        new DemoStudent(10, "João Correia", CD, 1, Map.of(),
            Map.of(DB, 14.0, MATH, 6.0)),
        new DemoStudent(11, "Karina Dias", SI, 1, Map.of(),
            Map.of(SE, 13.0, PROG, 15.5)),
        new DemoStudent(12, "Luís Martins", EI, 2, Map.of(),
            Map.of(PROG, 17.0, DB, 5.5, MATH, 12.0)),
        new DemoStudent(13, "Marta Sousa", CD, 1, Map.of(),
            Map.of(MATH, 19.0, PROG, 14.0, DB, 10.0, SE, 8.0)),
        // só notas
        new DemoStudent(14, "Nuno Teixeira", EI, 2,
            Map.of("PROG1", 18.0, "ALGA", 16.0, "CALC", 15.0, "BD", 7.0), Map.of()),
        new DemoStudent(15, "Olívia Gomes", SI, 3,
            Map.of("BD", 9.0, "ES", 12.0, "WEB", 11.0), Map.of()),
        new DemoStudent(16, "Pedro Ribeiro", CD, 2,
            Map.of("PROG1", 7.0, "ALGA", 6.5, "CALC", 8.0, "BD", 16.0), Map.of()),
        new DemoStudent(17, "Quitéria Pinto", EI, 3,
            Map.of("PROG1", 10.0, "ALGA", 9.0, "CALC", 8.0, "BD", 11.0, "WEB", 10.0, "ES", 12.0),
            Map.of()),
        new DemoStudent(18, "Rui Fonseca", SI, 4,
            Map.of("PROG1", 15.0, "BD", 17.0, "WEB", 16.0, "ES", 14.0), Map.of()),
        new DemoStudent(19, "Sara Mendes", CD, 2,
            Map.of("ALGA", 17.0, "CALC", 18.0, "PROG1", 12.0, "BD", 6.0), Map.of()),
        // sem nada (perfil null): estudantes novos
        new DemoStudent(20, "Tiago Barbosa", EI, 1, Map.of(), Map.of()),
        new DemoStudent(21, "Úrsula Cunha", CD, 1, Map.of(), Map.of()),
        new DemoStudent(22, "Vasco Moreira", SI, 1, Map.of(), Map.of()),
        new DemoStudent(23, "Xavier Antunes", EI, 1, Map.of(), Map.of()));

    // os 8 estudantes do contexto do segundo docente
    private static final Set<Integer> CONTEXT_2_NUMBERS = Set.of(1, 2, 3, 6, 9, 14, 16, 20);

    private record Period(String academicYear, int semester) {
    }

    private record DemoStudent(int index, String name, String course, int curricularYear,
                               Map<String, Double> grades, Map<Competency, Double> tests) {

        String number() {
            return NUMBER_PREFIX + String.format("%03d", index);
        }

        String username() {
            return number().toLowerCase();
        }

        String email() {
            return username() + "@example.com";
        }
    }

    private final StudentRepository studentRepository;
    private final CourseUnitRepository courseUnitRepository;
    private final AcademicRecordRepository academicRecordRepository;
    private final TestSessionRepository testSessionRepository;
    private final AppUserRepository appUserRepository;
    private final GroupingContextRepository groupingContextRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public DemoDataLoader(StudentRepository studentRepository,
                          CourseUnitRepository courseUnitRepository,
                          AcademicRecordRepository academicRecordRepository,
                          TestSessionRepository testSessionRepository,
                          AppUserRepository appUserRepository,
                          GroupingContextRepository groupingContextRepository,
                          PasswordEncoder passwordEncoder,
                          Clock clock) {
        this.studentRepository = studentRepository;
        this.courseUnitRepository = courseUnitRepository;
        this.academicRecordRepository = academicRecordRepository;
        this.testSessionRepository = testSessionRepository;
        this.appUserRepository = appUserRepository;
        this.groupingContextRepository = groupingContextRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Map<Integer, Student> students = createStudents();

        ensureUser(ACADEMIC_SERVICES_USERNAME, Role.SERVICOS_ACADEMICOS, null);
        AppUser teacher1 = ensureUser(TEACHER_1_USERNAME, Role.DOCENTE, null);
        AppUser teacher2 = ensureUser(TEACHER_2_USERNAME, Role.DOCENTE, null);
        for (DemoStudent demo : STUDENTS) {
            ensureUser(demo.username(), Role.ESTUDANTE, students.get(demo.index()));
        }

        // o primeiro docente tem todos os estudantes; o segundo só 8
        Set<Student> all = new LinkedHashSet<>(students.values());
        Set<Student> some = new LinkedHashSet<>();
        for (DemoStudent demo : STUDENTS) {
            if (CONTEXT_2_NUMBERS.contains(demo.index())) {
                some.add(students.get(demo.index()));
            }
        }
        ensureContext(CONTEXT_1_NAME, teacher1, all);
        ensureContext(CONTEXT_2_NAME, teacher2, some);

        log.info("Dados de demonstração prontos: {} estudantes, 2 contextos.", STUDENTS.size());
    }

    // cria os estudantes que faltam, com as notas e os testes; os que já existem ficam como estão
    private Map<Integer, Student> createStudents() {
        Map<String, Student> existing = new HashMap<>();
        for (Student student : studentRepository.findAll()) {
            existing.put(student.getNumber(), student);
        }

        Map<Integer, Student> result = new HashMap<>();
        for (DemoStudent demo : STUDENTS) {
            Student student = existing.get(demo.number());
            if (student == null) {
                student = studentRepository.save(new Student(
                    demo.number(), demo.name(), demo.email(), demo.course(), demo.curricularYear()));
                saveRecords(student, demo);
                saveTests(student, demo);
            }
            result.put(demo.index(), student);
        }
        return result;
    }

    private void saveRecords(Student student, DemoStudent demo) {
        for (Map.Entry<String, Double> grade : demo.grades().entrySet()) {
            CourseUnit courseUnit = courseUnitRepository.findById(grade.getKey())
                .orElseThrow(() -> new IllegalStateException(
                    "Unidade curricular em falta: " + grade.getKey()));
            Period period = PERIODS.get(grade.getKey());
            academicRecordRepository.save(new AcademicRecord(
                student, courseUnit, new AcademicYear(period.academicYear()), period.semester(),
                BigDecimal.valueOf(grade.getValue())));
        }
    }

    // testes já terminados, com o resultado de 0 a 20
    private void saveTests(Student student, DemoStudent demo) {
        Instant finished = clock.instant();
        Instant started = finished.minus(Duration.ofMinutes(20));
        for (Map.Entry<Competency, Double> test : demo.tests().entrySet()) {
            TestSession session = new TestSession(student, test.getKey(), started);
            session.finish(BigDecimal.valueOf(test.getValue()).setScale(2, RoundingMode.HALF_UP), finished);
            testSessionRepository.save(session);
        }
    }

    // devolve o utilizador, criando-o se ainda não existir
    private AppUser ensureUser(String username, Role role, Student student) {
        return appUserRepository.findByUsername(username)
            .orElseGet(() -> appUserRepository.save(
                new AppUser(username, passwordEncoder.encode(DEMO_PASSWORD), role, student)));
    }

    private void ensureContext(String name, AppUser owner, Set<Student> students) {
        if (groupingContextRepository.existsByName(name)) {
            return;
        }
        GroupingContext context = new GroupingContext(name, null);
        context.assignOwner(owner.getId());
        context.replaceEligibleStudents(students);
        groupingContextRepository.save(context);
    }
}

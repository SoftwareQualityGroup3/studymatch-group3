package pt.studymatch.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DataIntegrityViolationException;

import pt.studymatch.domain.Student;

// testes do repository dos estudantes contra a base de testes
// cada teste é revertido no fim e os valores usam um prefixo próprio (zq129)
// para não se misturarem com outros dados da base
@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=validate")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class StudentRepositoryTest {

    @Autowired
    private StudentRepository studentRepository;

    private Student save(String number, String name, String email, String course) {
        return studentRepository.saveAndFlush(new Student(number, name, email, course, 2));
    }

    private static List<String> numbers(List<Student> students) {
        return students.stream().map(Student::getNumber).sorted().toList();
    }

    @Test
    void savesAndFindsAStudentById() {
        Student saved = save("zq129-1", "Ana zq129", "ana.zq129@upt.pt", "EI");

        Student loaded = studentRepository.findById(saved.getId()).orElseThrow();

        assertEquals("zq129-1", loaded.getNumber());
        assertEquals("Ana zq129", loaded.getName());
        assertEquals("ana.zq129@upt.pt", loaded.getEmail());
        assertEquals(2, loaded.getCurricularYear());
    }

    @Test
    void existsByNumberDetectsExistingAndMissingNumbers() {
        save("zq129-2", "Bruno zq129", null, null);

        assertTrue(studentRepository.existsByNumber("zq129-2"));
        assertFalse(studentRepository.existsByNumber("zq129-nao-existe"));
    }

    @Test
    void existsByNumberAndIdNotIgnoresTheStudentItself() {
        Student first = save("zq129-3", "Carla zq129", null, null);
        Student second = save("zq129-4", "Diogo zq129", null, null);

        // o próprio estudante não conta como duplicado
        assertFalse(studentRepository.existsByNumberAndIdNot("zq129-3", first.getId()));
        // outro estudante com o mesmo número conta
        assertTrue(studentRepository.existsByNumberAndIdNot("zq129-3", second.getId()));
    }

    @Test
    void rejectsTwoStudentsWithTheSameNumber() {
        save("zq129-5", "Eva zq129", null, null);

        assertThrows(DataIntegrityViolationException.class,
            () -> save("zq129-5", "Eva Outra zq129", null, null));
    }

    @Test
    void searchMatchesNameIgnoringCase() {
        save("zq129-6", "Filipa Zq129", null, "EI");

        assertEquals(List.of("zq129-6"),
            numbers(studentRepository.searchStudents("filipa zq129", null)));
    }

    @Test
    void searchMatchesEmailAndNumber() {
        save("zq129-7", "Gonçalo", "goncalo.zq129mail@upt.pt", null);

        assertEquals(List.of("zq129-7"),
            numbers(studentRepository.searchStudents("zq129mail", null)));
        assertEquals(List.of("zq129-7"),
            numbers(studentRepository.searchStudents("ZQ129-7", null)));
    }

    @Test
    void searchFiltersByCourse() {
        save("zq129-8", "Helena zq129x", null, "Engenharia Informática");
        save("zq129-9", "Hugo zq129x", null, "Ciência de Dados");

        assertEquals(List.of("zq129-8"),
            numbers(studentRepository.searchStudents("zq129x", "Engenharia Informática")));
        assertEquals(List.of("zq129-8", "zq129-9"),
            numbers(studentRepository.searchStudents("zq129x", null)));
    }

    @Test
    void searchWithoutFiltersReturnsAllStudents() {
        save("zq129-10", "Inês zq129", null, null);

        assertTrue(numbers(studentRepository.searchStudents(null, null)).contains("zq129-10"));
    }

    @Test
    void searchReturnsEmptyWhenNothingMatches() {
        save("zq129-11", "João zq129", null, null);

        assertTrue(studentRepository.searchStudents("nenhum-zq129-assim", null).isEmpty());
    }

    @Test
    void searchWithoutEmailMatchesNameAndNumber() {
        save("zq129-12", "Laura zq129y", "laura@upt.pt", null);

        assertEquals(List.of("zq129-12"),
            numbers(studentRepository.searchStudentsWithoutEmail("laura zq129y", null)));
        assertEquals(List.of("zq129-12"),
            numbers(studentRepository.searchStudentsWithoutEmail("zq129-12", null)));
    }

    @Test
    void searchWithoutEmailDoesNotMatchTheEmail() {
        save("zq129-13", "Miguel", "segredo.zq129email@upt.pt", null);

        // a pesquisa normal encontra pelo email, a do docente não
        assertEquals(List.of("zq129-13"),
            numbers(studentRepository.searchStudents("segredo.zq129email", null)));
        assertTrue(studentRepository
            .searchStudentsWithoutEmail("segredo.zq129email", null).isEmpty());
    }

    @Test
    void searchWithoutEmailFiltersByCourse() {
        save("zq129-14", "Nuno zq129z", null, "EI");
        save("zq129-15", "Nuno Dois zq129z", null, "CD");

        assertEquals(List.of("zq129-15"),
            numbers(studentRepository.searchStudentsWithoutEmail("zq129z", "CD")));
    }
}

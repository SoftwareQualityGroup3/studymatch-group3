package pt.studymatch.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import pt.studymatch.domain.Student;

// testa as duas pesquisas contra a base de testes
// @Transactional: tudo o que o teste grava é desfeito no fim
@SpringBootTest
@Transactional
class StudentSearchTest {

    @Autowired
    private StudentRepository repository;

    // estudante cujo email tem um texto que não aparece no nome nem no número
    private void saveStudent() {
        repository.save(new Student("T-9001", "Teste Pesquisa", "xyzsegredo@example.com", "LEI", 1));
    }

    @Test
    void normalSearchFindsByEmail() {
        saveStudent();

        assertEquals(1, repository.searchStudents("xyzsegredo", null).size());
    }

    @Test
    void teacherSearchIgnoresTheEmailButFindsByName() {
        saveStudent();

        assertTrue(repository.searchStudentsWithoutEmail("xyzsegredo", null).isEmpty());
        assertEquals(1, repository.searchStudentsWithoutEmail("Teste Pesquisa", null).size());
    }
}

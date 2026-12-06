package pt.studymatch.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import pt.studymatch.domain.Student;
import pt.studymatch.dto.StudentRequest;
import pt.studymatch.dto.StudentResponse;
import pt.studymatch.exception.DuplicateStudentNumberException;
import pt.studymatch.exception.StudentNotFoundException;
import pt.studymatch.repository.StudentRepository;

// testes unitários das regras do service dos estudantes
// o repository é um mock e assim testamos só a lógica do service
@ExtendWith(MockitoExtension.class)
class StudentServiceTest {

    private static final Long STUDENT_ID = 1L;

    @Mock
    private StudentRepository studentRepository;

    @InjectMocks
    private StudentService studentService;

    private Student student;

    @BeforeEach
    void setUp() {
        student = new Student("51732", "João Xavier", "joao@upt.pt", "Engenharia Informática", 3);
    }

    private static StudentRequest request(String number, String name, String email,
                                          String course, int year) {
        return new StudentRequest(number, name, email, course, year);
    }

    // criar

    @Test
    void createSavesStudentAndReturnsResponse() {
        when(studentRepository.existsByNumber("51732")).thenReturn(false);
        when(studentRepository.save(any(Student.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        StudentResponse response = studentService.create(
            request("51732", "João Xavier", "joao@upt.pt", "Engenharia Informática", 3));

        assertEquals("51732", response.number());
        assertEquals("João Xavier", response.name());
        assertEquals("joao@upt.pt", response.email());
        assertEquals("Engenharia Informática", response.course());
        assertEquals(3, response.curricularYear());
    }

    @Test
    void createSendsTheRequestDataToTheRepository() {
        when(studentRepository.existsByNumber("51732")).thenReturn(false);
        when(studentRepository.save(any(Student.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        studentService.create(request("51732", "João Xavier", "joao@upt.pt", "EI", 2));

        ArgumentCaptor<Student> captor = ArgumentCaptor.forClass(Student.class);
        verify(studentRepository).save(captor.capture());
        assertEquals("51732", captor.getValue().getNumber());
        assertEquals("João Xavier", captor.getValue().getName());
        assertEquals(2, captor.getValue().getCurricularYear());
    }

    @Test
    void createRejectsDuplicateNumberWithoutSaving() {
        when(studentRepository.existsByNumber("51732")).thenReturn(true);

        assertThrows(DuplicateStudentNumberException.class,
            () -> studentService.create(request("51732", "Outro", null, null, 1)));

        verify(studentRepository, never()).save(any());
    }

    @Test
    void createAcceptsMissingEmailAndCourse() {
        when(studentRepository.existsByNumber("51733")).thenReturn(false);
        when(studentRepository.save(any(Student.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        StudentResponse response = studentService.create(
            request("51733", "Sem Email", null, null, 1));

        assertNull(response.email());
        assertNull(response.course());
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 6, 7})
    void createRejectsCurricularYearOutsideTheRangeWithoutSaving(int year) {
        when(studentRepository.existsByNumber("51734")).thenReturn(false);

        assertThrows(IllegalArgumentException.class,
            () -> studentService.create(request("51734", "Ano Inválido", null, null, year)));

        verify(studentRepository, never()).save(any());
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 5})
    void createAcceptsTheLimitsOfTheCurricularYear(int year) {
        when(studentRepository.existsByNumber("51735")).thenReturn(false);
        when(studentRepository.save(any(Student.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        StudentResponse response = studentService.create(
            request("51735", "Limite", null, null, year));

        assertEquals(year, response.curricularYear());
    }

    @ParameterizedTest
    @ValueSource(ints = {151, 200})
    void createRejectsANameLongerThanTheMaximumWithoutSaving(int length) {
        when(studentRepository.existsByNumber("51736")).thenReturn(false);

        assertThrows(IllegalArgumentException.class,
            () -> studentService.create(request("51736", "a".repeat(length), null, null, 3)));

        verify(studentRepository, never()).save(any());
    }

    @Test
    void createAcceptsANameAndAnEmailWithTheMaximumLength() {
        when(studentRepository.existsByNumber("51737")).thenReturn(false);
        when(studentRepository.save(any(Student.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));
        String email = "a".repeat(255);

        StudentResponse response = studentService.create(
            request("51737", "a".repeat(150), email, null, 3));

        assertEquals(150, response.name().length());
        assertEquals(255, response.email().length());
    }

    @Test
    void createRejectsAnEmailLongerThanTheMaximumWithoutSaving() {
        when(studentRepository.existsByNumber("51738")).thenReturn(false);

        assertThrows(IllegalArgumentException.class,
            () -> studentService.create(request("51738", "Email Longo", "a".repeat(256), null, 3)));

        verify(studentRepository, never()).save(any());
    }

    // pesquisa

    @Test
    void searchDelegatesQueryAndCourseToTheRepository() {
        when(studentRepository.searchStudents("joao", "EI")).thenReturn(List.of(student));

        List<StudentResponse> result = studentService.search("joao", "EI");

        assertEquals(1, result.size());
        assertEquals("joao@upt.pt", result.get(0).email());
    }

    @Test
    void searchWithoutEmailUsesTheQueryThatIgnoresEmail() {
        when(studentRepository.searchStudentsWithoutEmail("joao", null))
            .thenReturn(List.of(student));

        List<StudentResponse> result = studentService.searchWithoutEmail("joao", null);

        assertEquals(1, result.size());
        verify(studentRepository, never()).searchStudents(any(), any());
    }

    @Test
    void searchReturnsEmptyListWhenNothingMatches() {
        when(studentRepository.searchStudents("zzz", null)).thenReturn(List.of());

        assertTrue(studentService.search("zzz", null).isEmpty());
    }

    @Test
    void findAllSearchesWithoutFilters() {
        when(studentRepository.searchStudents(null, null)).thenReturn(List.of(student));

        assertEquals(1, studentService.findAll().size());
    }

    // procurar por id

    @Test
    void findByIdReturnsTheStudent() {
        when(studentRepository.findById(STUDENT_ID)).thenReturn(Optional.of(student));

        StudentResponse response = studentService.findById(STUDENT_ID);

        assertEquals("51732", response.number());
        assertEquals("João Xavier", response.name());
    }

    @Test
    void findByIdThrowsWhenStudentDoesNotExist() {
        when(studentRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(StudentNotFoundException.class, () -> studentService.findById(99L));
    }

    // atualizar

    @Test
    void updateChangesTheStudentAndSavesIt() {
        when(studentRepository.findById(STUDENT_ID)).thenReturn(Optional.of(student));
        when(studentRepository.existsByNumberAndIdNot("51732", STUDENT_ID)).thenReturn(false);
        when(studentRepository.save(any(Student.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        StudentResponse response = studentService.update(STUDENT_ID,
            request("51732", "João Silva", "js@upt.pt", "Ciência de Dados", 4));

        assertEquals("João Silva", response.name());
        assertEquals("js@upt.pt", response.email());
        assertEquals("Ciência de Dados", response.course());
        assertEquals(4, response.curricularYear());
        verify(studentRepository).save(student);
    }

    @Test
    void updateThrowsWhenStudentDoesNotExist() {
        when(studentRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(StudentNotFoundException.class,
            () -> studentService.update(99L, request("1", "X", null, null, 1)));

        verify(studentRepository, never()).save(any());
    }

    @Test
    void updateRejectsNumberUsedByAnotherStudent() {
        when(studentRepository.findById(STUDENT_ID)).thenReturn(Optional.of(student));
        when(studentRepository.existsByNumberAndIdNot("99999", STUDENT_ID)).thenReturn(true);

        assertThrows(DuplicateStudentNumberException.class,
            () -> studentService.update(STUDENT_ID, request("99999", "João", null, null, 3)));

        verify(studentRepository, never()).save(any());
        // o estudante não foi alterado
        assertEquals("51732", student.getNumber());
    }

    @Test
    void updateAllowsKeepingTheSameNumber() {
        when(studentRepository.findById(STUDENT_ID)).thenReturn(Optional.of(student));
        when(studentRepository.existsByNumberAndIdNot("51732", STUDENT_ID)).thenReturn(false);
        when(studentRepository.save(any(Student.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        StudentResponse response = studentService.update(STUDENT_ID,
            request("51732", "João Xavier", "joao@upt.pt", "Engenharia Informática", 3));

        assertEquals("51732", response.number());
    }
}

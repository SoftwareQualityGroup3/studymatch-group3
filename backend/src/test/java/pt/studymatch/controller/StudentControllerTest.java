package pt.studymatch.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import pt.studymatch.config.SecurityConfig;
import pt.studymatch.dto.StudentRequest;
import pt.studymatch.dto.StudentResponse;
import pt.studymatch.exception.DuplicateStudentNumberException;
import pt.studymatch.exception.StudentNotFoundException;
import pt.studymatch.repository.AppUserRepository;
import pt.studymatch.repository.GroupingContextRepository;
import pt.studymatch.security.AccessPolicy;
import pt.studymatch.service.ProfileService;
import pt.studymatch.service.StudentService;

// testes da camada web do controller dos estudantes
// os services são simulados e vemos só os códigos http, o json e as permissões
@WebMvcTest(StudentController.class)
@Import({SecurityConfig.class, AccessPolicy.class})
@WithMockUser(roles = "SERVICOS_ACADEMICOS")
class StudentControllerTest {

    private static final String URL = "/api/students";

    private static final String VALID_BODY = """
            {
                "number": "51732",
                "name": "João Xavier",
                "email": "joao@upt.pt",
                "course": "Engenharia Informática",
                "curricularYear": 3
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private StudentService studentService;

    @MockitoBean
    private ProfileService profileService;

    // a AccessPolicy precisa destes repositórios
    @MockitoBean
    private AppUserRepository appUserRepository;

    @MockitoBean
    private GroupingContextRepository groupingContextRepository;

    private static StudentResponse response() {
        return new StudentResponse(1L, "51732", "João Xavier", "joao@upt.pt",
            "Engenharia Informática", 3);
    }

    private static String body(String number, String name, String curricularYear) {
        return """
                {
                    "number": %s,
                    "name": %s,
                    "curricularYear": %s
                }
                """.formatted(number, name, curricularYear);
    }

    // criar

    @Test
    void createReturns201AndTheCreatedStudent() throws Exception {
        when(studentService.create(any(StudentRequest.class))).thenReturn(response());

        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(1))
            .andExpect(jsonPath("$.number").value("51732"))
            .andExpect(jsonPath("$.name").value("João Xavier"))
            .andExpect(jsonPath("$.email").value("joao@upt.pt"))
            .andExpect(jsonPath("$.curricularYear").value(3));
    }

    @Test
    void createReturns400WhenRequiredFieldsAreMissing() throws Exception {
        // curricularYear é um int: sem ele o JSON nem chega à validação, por isso vai preenchido
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                .content("{\"curricularYear\": 3}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors.number").value("number is required"))
            .andExpect(jsonPath("$.fieldErrors.name").value("name is required"));

        verifyNoInteractions(studentService);
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 6, 7})
    void createReturns400WhenCurricularYearIsOutOfRange(int year) throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                .content(body("\"51732\"", "\"João\"", String.valueOf(year))))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors.curricularYear")
                .value("curricularYear must be between 1 and 5"));

        verifyNoInteractions(studentService);
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 5})
    void createAcceptsTheLimitsOfTheCurricularYear(int year) throws Exception {
        when(studentService.create(any(StudentRequest.class))).thenReturn(response());

        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                .content(body("\"51732\"", "\"João\"", String.valueOf(year))))
            .andExpect(status().isCreated());
    }

    @Test
    void createReturns400WhenCurricularYearIsMissing() throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                .content("{\"number\": \"51732\", \"name\": \"João\"}"))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(studentService);
    }

    @ParameterizedTest
    @ValueSource(ints = {151, 300})
    void createReturns400WhenNameIsTooLong(int length) throws Exception {
        String longName = "\"" + "a".repeat(length) + "\"";

        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                .content(body("\"51732\"", longName, "3")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors.name")
                .value("name must have at most 150 characters"));
    }

    @Test
    void createAcceptsANameWithTheMaximumLength() throws Exception {
        when(studentService.create(any(StudentRequest.class))).thenReturn(response());
        String maxName = "\"" + "a".repeat(150) + "\"";

        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                .content(body("\"51732\"", maxName, "3")))
            .andExpect(status().isCreated());
    }

    @Test
    void createReturns400WhenEmailIsTooLong() throws Exception {
        String longEmail = "a".repeat(250) + "@upt.pt";
        String json = """
                {
                    "number": "51732",
                    "name": "João",
                    "email": "%s",
                    "curricularYear": 3
                }
                """.formatted(longEmail);

        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(json))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors.email")
                .value("email must have at most 255 characters"));
    }

    @Test
    void createReturns400WhenNumberIsBlankOrTooLong() throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                .content(body("\"  \"", "\"João\"", "3")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors.number").exists());

        String longNumber = "\"" + "1".repeat(21) + "\"";
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                .content(body(longNumber, "\"João\"", "3")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors.number")
                .value("number must have at most 20 characters"));
    }

    @Test
    void createReturns400WhenJsonIsMalformed() throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("{ number"))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(studentService);
    }

    @Test
    void createReturns409WhenNumberAlreadyExists() throws Exception {
        when(studentService.create(any(StudentRequest.class)))
            .thenThrow(new DuplicateStudentNumberException("51732"));

        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.fieldErrors.number").value("Student number 51732 already exists"));
    }

    // listar e pesquisar

    @Test
    void findAllReturnsTheListWithEmailForAcademicServices() throws Exception {
        when(studentService.search("joao", "EI")).thenReturn(List.of(response()));

        mockMvc.perform(get(URL).param("q", "joao").param("course", "EI"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].email").value("joao@upt.pt"));
    }

    @Test
    void findAllReturnsEmptyListWhenNothingMatches() throws Exception {
        when(studentService.search(null, null)).thenReturn(List.of());

        mockMvc.perform(get(URL))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    @WithMockUser(roles = "DOCENTE")
    void findAllForTeacherSearchesWithoutEmailAndHidesIt() throws Exception {
        when(studentService.searchWithoutEmail("joao", null)).thenReturn(List.of(response()));

        mockMvc.perform(get(URL).param("q", "joao"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].number").value("51732"))
            .andExpect(jsonPath("$[0].email").doesNotExist());

        verify(studentService).searchWithoutEmail("joao", null);
    }

    @Test
    @WithMockUser(roles = "ESTUDANTE")
    void findAllIsForbiddenForStudents() throws Exception {
        mockMvc.perform(get(URL)).andExpect(status().isForbidden());

        verifyNoInteractions(studentService);
    }

    // procurar por id

    @Test
    void findByIdReturnsTheStudent() throws Exception {
        when(studentService.findById(1L)).thenReturn(response());

        mockMvc.perform(get(URL + "/1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(1))
            .andExpect(jsonPath("$.name").value("João Xavier"));
    }

    @Test
    void findByIdReturns404WhenStudentDoesNotExist() throws Exception {
        when(studentService.findById(99L)).thenThrow(new StudentNotFoundException(99L));

        mockMvc.perform(get(URL + "/99"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.fieldErrors.id").value("Student with id 99 was not found"));
    }

    @Test
    void findByIdReturns400WhenIdIsNotANumber() throws Exception {
        mockMvc.perform(get(URL + "/abc")).andExpect(status().isBadRequest());

        verifyNoInteractions(studentService);
    }

    @Test
    @WithMockUser(roles = "ESTUDANTE")
    void findByIdIsForbiddenForAnotherStudent() throws Exception {
        // sem utilizador na base, o estudante não é dono deste registo
        mockMvc.perform(get(URL + "/1")).andExpect(status().isForbidden());

        verifyNoInteractions(studentService);
    }

    // atualizar

    @Test
    void updateReturns200AndTheUpdatedStudent() throws Exception {
        when(studentService.update(org.mockito.ArgumentMatchers.eq(1L), any(StudentRequest.class)))
            .thenReturn(response());

        mockMvc.perform(put(URL + "/1").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.number").value("51732"));
    }

    @Test
    void updateReturns404WhenStudentDoesNotExist() throws Exception {
        when(studentService.update(org.mockito.ArgumentMatchers.eq(99L), any(StudentRequest.class)))
            .thenThrow(new StudentNotFoundException(99L));

        mockMvc.perform(put(URL + "/99").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
            .andExpect(status().isNotFound());
    }

    @Test
    void updateReturns409WhenNumberBelongsToAnotherStudent() throws Exception {
        when(studentService.update(org.mockito.ArgumentMatchers.eq(1L), any(StudentRequest.class)))
            .thenThrow(new DuplicateStudentNumberException("51732"));

        mockMvc.perform(put(URL + "/1").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
            .andExpect(status().isConflict());
    }

    @Test
    void updateReturns400WhenBodyIsInvalid() throws Exception {
        mockMvc.perform(put(URL + "/1").contentType(MediaType.APPLICATION_JSON)
                .content("{\"curricularYear\": 3}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors.number").exists());

        verifyNoInteractions(studentService);
    }

    @Test
    @WithMockUser(roles = "DOCENTE")
    void createAndUpdateAreForbiddenForTeachers() throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
            .andExpect(status().isForbidden());
        mockMvc.perform(put(URL + "/1").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
            .andExpect(status().isForbidden());

        verifyNoInteractions(studentService);
    }
}

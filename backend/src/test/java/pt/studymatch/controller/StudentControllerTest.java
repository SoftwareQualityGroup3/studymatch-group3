package pt.studymatch.controller;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import pt.studymatch.config.SecurityConfig;
import pt.studymatch.domain.AppUser;
import pt.studymatch.domain.Student;
import pt.studymatch.dto.StudentResponse;
import pt.studymatch.repository.AppUserRepository;
import pt.studymatch.repository.GroupingContextRepository;
import pt.studymatch.security.AccessPolicy;
import pt.studymatch.service.ProfileService;
import pt.studymatch.service.StudentService;

// testa quem pode aceder aos endpoints dos estudantes
@WebMvcTest(StudentController.class)
@Import({SecurityConfig.class, AccessPolicy.class})
class StudentControllerTest {

    private static final String URL = "/api/students";
    private static final String BODY = """
            {"number": "1001", "name": "Ana", "email": "ana@example.com",
             "course": "LEI", "curricularYear": 1}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private StudentService studentService;

    @MockitoBean
    private ProfileService profileService;

    @MockitoBean
    private AppUserRepository users;

    @MockitoBean
    private GroupingContextRepository contexts;

    // "ana" é a estudante 1; "prof" tem o estudante 1 num contexto seu
    @BeforeEach
    void setUp() {
        Student student = mock(Student.class);
        when(student.getId()).thenReturn(1L);
        AppUser ana = mock(AppUser.class);
        when(ana.getId()).thenReturn(7L);
        when(ana.getStudent()).thenReturn(student);
        when(users.findByUsername("ana")).thenReturn(Optional.of(ana));

        AppUser prof = mock(AppUser.class);
        when(prof.getId()).thenReturn(8L);
        when(users.findByUsername("prof")).thenReturn(Optional.of(prof));
        when(contexts.existsByOwnerUserIdAndEligibleStudentsId(8L, 1L)).thenReturn(true);

        // pesquisa dos Serviços Académicos
        when(studentService.search(null, null)).thenReturn(List.of(
            new StudentResponse(1L, "1001", "Ana", "ana@example.com", "LEI", 1)));
        // pesquisa do Docente (não usa o email)
        when(studentService.searchWithoutEmail(null, null)).thenReturn(List.of(
            new StudentResponse(1L, "1001", "Ana", "ana@example.com", "LEI", 1)));
    }

    @Test
    @WithMockUser(username = "ana", roles = "ESTUDANTE")
    void studentCannotList() throws Exception {
        mockMvc.perform(get(URL)).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "prof", roles = "DOCENTE")
    void teacherListsWithoutEmail() throws Exception {
        mockMvc.perform(get(URL))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].name").value("Ana"))
            .andExpect(jsonPath("$[0].email").doesNotExist());
    }

    @Test
    @WithMockUser(username = "prof", roles = "DOCENTE")
    void teacherSearchDoesNotUseTheEmail() throws Exception {
        mockMvc.perform(get(URL).param("q", "ana@example.com"))
            .andExpect(status().isOk());

        verify(studentService).searchWithoutEmail("ana@example.com", null);
        verify(studentService, never()).search("ana@example.com", null);
    }

    @Test
    @WithMockUser(roles = "SERVICOS_ACADEMICOS")
    void academicServicesListWithEmail() throws Exception {
        mockMvc.perform(get(URL))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].email").value("ana@example.com"));
    }

    @Test
    @WithMockUser(username = "ana", roles = "ESTUDANTE")
    void studentReadsOwnData() throws Exception {
        mockMvc.perform(get(URL + "/1")).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "ana", roles = "ESTUDANTE")
    void studentCannotReadAnotherStudent() throws Exception {
        mockMvc.perform(get(URL + "/2")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "ana", roles = "ESTUDANTE")
    void studentCannotReadAnotherProfile() throws Exception {
        mockMvc.perform(get(URL + "/2/profile")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "prof", roles = "DOCENTE")
    void teacherReadsStudentFromOwnContext() throws Exception {
        mockMvc.perform(get(URL + "/1/profile")).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "prof", roles = "DOCENTE")
    void teacherCannotReadStudentOutsideOwnContexts() throws Exception {
        mockMvc.perform(get(URL + "/2/profile")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "SERVICOS_ACADEMICOS")
    void academicServicesCreate() throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(BODY))
            .andExpect(status().isCreated());
    }

    @Test
    @WithMockUser(username = "prof", roles = "DOCENTE")
    void teacherCannotCreate() throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(BODY))
            .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "ana", roles = "ESTUDANTE")
    void studentCannotUpdate() throws Exception {
        mockMvc.perform(put(URL + "/1").contentType(MediaType.APPLICATION_JSON).content(BODY))
            .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "SERVICOS_ACADEMICOS")
    void academicServicesUpdate() throws Exception {
        mockMvc.perform(put(URL + "/1").contentType(MediaType.APPLICATION_JSON).content(BODY))
            .andExpect(status().isOk());
    }
}

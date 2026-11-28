package pt.studymatch.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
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
import pt.studymatch.domain.GroupingContext;
import pt.studymatch.dto.GroupingContextCreateRequest;
import pt.studymatch.dto.GroupingContextResponse;
import pt.studymatch.repository.AppUserRepository;
import pt.studymatch.repository.GroupingContextRepository;
import pt.studymatch.security.AccessPolicy;
import pt.studymatch.service.GroupingContextService;

// testa quem pode aceder a cada endpoint dos contextos
// a AccessPolicy é a verdadeira; os repositórios e o serviço são simulados
@WebMvcTest(GroupingContextController.class)
@Import({SecurityConfig.class, AccessPolicy.class})
class GroupingContextControllerTest {

    private static final String URL = "/api/grouping-contexts";
    private static final String BODY = "{\"name\": \"Trabalho 1\", \"studentIds\": [1, 2]}";
    private static final String STUDENTS = "{\"studentIds\": [1]}";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GroupingContextService service;

    @MockitoBean
    private AppUserRepository users;

    @MockitoBean
    private GroupingContextRepository contexts;

    // o docente "prof" tem id 7; o contexto 3 é dele, o 4 é de outro
    @BeforeEach
    void setUp() {
        AppUser prof = mock(AppUser.class);
        when(prof.getId()).thenReturn(7L);
        when(users.findByUsername("prof")).thenReturn(Optional.of(prof));
        givenContext(3L, 7L);
        givenContext(4L, 8L);
        when(service.findById(3L)).thenReturn(
            new GroupingContextResponse(3L, "Trabalho 1", null, Instant.EPOCH, List.of(1L)));
    }

    private void givenContext(Long contextId, Long ownerId) {
        GroupingContext context = new GroupingContext("Contexto " + contextId, null);
        context.assignOwner(ownerId);
        when(contexts.findById(contextId)).thenReturn(Optional.of(context));
    }

    @Test
    void withoutCredentialsReturns401() throws Exception {
        mockMvc.perform(get(URL))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "prof", roles = "DOCENTE")
    void teacherCreatesAndBecomesOwner() throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(BODY))
            .andExpect(status().isCreated());

        verify(service).create(any(GroupingContextCreateRequest.class), eq("prof"));
    }

    @Test
    @WithMockUser(roles = "ESTUDANTE")
    void studentCannotCreate() throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(BODY))
            .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "SERVICOS_ACADEMICOS")
    void academicServicesCannotCreate() throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(BODY))
            .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "prof", roles = "DOCENTE")
    void teacherListsOnlyOwnContexts() throws Exception {
        mockMvc.perform(get(URL))
            .andExpect(status().isOk());

        verify(service).findAllOwnedBy("prof");
    }

    @Test
    @WithMockUser(roles = "SERVICOS_ACADEMICOS")
    void academicServicesListAllContexts() throws Exception {
        mockMvc.perform(get(URL))
            .andExpect(status().isOk());

        verify(service).findAll();
    }

    @Test
    @WithMockUser(roles = "ESTUDANTE")
    void studentCannotList() throws Exception {
        mockMvc.perform(get(URL))
            .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "prof", roles = "DOCENTE")
    void ownerReadsTheContext() throws Exception {
        mockMvc.perform(get(URL + "/3"))
            .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "prof", roles = "DOCENTE")
    void anotherTeachersContextReturns403() throws Exception {
        mockMvc.perform(get(URL + "/4"))
            .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "SERVICOS_ACADEMICOS")
    void academicServicesReadAnyContext() throws Exception {
        mockMvc.perform(get(URL + "/3"))
            .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "prof", roles = "DOCENTE")
    void teacherCannotChangeAnotherTeachersStudents() throws Exception {
        mockMvc.perform(put(URL + "/4/students")
                .contentType(MediaType.APPLICATION_JSON).content(STUDENTS))
            .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "SERVICOS_ACADEMICOS")
    void academicServicesCannotChangeStudents() throws Exception {
        mockMvc.perform(put(URL + "/3/students")
                .contentType(MediaType.APPLICATION_JSON).content(STUDENTS))
            .andExpect(status().isForbidden());
    }
}

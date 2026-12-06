package pt.studymatch.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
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
import pt.studymatch.dto.GroupingContextStudentsRequest;
import pt.studymatch.exception.CourseUnitNotFoundException;
import pt.studymatch.exception.DuplicateGroupingContextNameException;
import pt.studymatch.exception.GroupingContextNotFoundException;
import pt.studymatch.exception.StudentNotFoundException;
import pt.studymatch.repository.AppUserRepository;
import pt.studymatch.repository.GroupingContextRepository;
import pt.studymatch.security.AccessPolicy;
import pt.studymatch.service.GroupingContextService;

/**
 * Códigos HTTP e corpos de erro do GroupingContextController (S3-12), com o serviço simulado.
 * O docente "prof" tem o id 7; o contexto 3 é dele, o 4 é de outro docente e o 99 não existe.
 * (O 422 de uma configuração impossível é da geração: está no GroupGenerationControllerTest.)
 */
@WebMvcTest(GroupingContextController.class)
@Import({SecurityConfig.class, AccessPolicy.class})
class GroupingContextControllerTest {

    private static final String VALID_CREATE = "{\"name\":\"Turma A\",\"courseUnitCode\":\"PROG\",\"studentIds\":[1,2,3,4]}";
    private static final String VALID_STUDENTS = "{\"studentIds\":[1,2,3,4]}";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GroupingContextService service;

    @MockitoBean
    private AppUserRepository users;

    @MockitoBean
    private GroupingContextRepository contexts;

    @BeforeEach
    void setUp() {
        AppUser prof = mock(AppUser.class);
        when(prof.getId()).thenReturn(7L);
        when(users.findByUsername("prof")).thenReturn(Optional.of(prof));
        givenContext(3L, 7L);
        givenContext(4L, 8L);
    }

    // --- criar ---

    @Test
    void withoutCredentialsReturns401() throws Exception {
        mockMvc.perform(post("/api/grouping-contexts").contentType(MediaType.APPLICATION_JSON).content(VALID_CREATE))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "prof", roles = "DOCENTE")
    void teacherCreatesAContextAndGets201() throws Exception {
        when(service.create(any(GroupingContextCreateRequest.class), eq("prof")))
            .thenReturn(new GroupingContextResponse(
                5L, "Turma A", "PROG", Instant.parse("2026-12-01T10:00:00Z"), List.of(1L, 2L, 3L, 4L)));

        mockMvc.perform(post("/api/grouping-contexts").contentType(MediaType.APPLICATION_JSON).content(VALID_CREATE))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(5))
            .andExpect(jsonPath("$.name").value("Turma A"))
            .andExpect(jsonPath("$.courseUnitCode").value("PROG"))
            .andExpect(jsonPath("$.studentIds[0]").value(1))
            .andExpect(jsonPath("$.studentIds[3]").value(4));

        ArgumentCaptor<GroupingContextCreateRequest> sent = ArgumentCaptor.forClass(GroupingContextCreateRequest.class);
        verify(service).create(sent.capture(), eq("prof"));
        assertEquals("Turma A", sent.getValue().name());
        assertEquals("PROG", sent.getValue().courseUnitCode());
        assertEquals(List.of(1L, 2L, 3L, 4L), sent.getValue().studentIds());
    }

    @Test
    @WithMockUser(roles = "ESTUDANTE")
    void studentCannotCreateAContext() throws Exception {
        mockMvc.perform(post("/api/grouping-contexts").contentType(MediaType.APPLICATION_JSON).content(VALID_CREATE))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.fieldErrors.general").value("Access denied"));

        verify(service, never()).create(any(), any());
    }

    @Test
    @WithMockUser(roles = "SERVICOS_ACADEMICOS")
    void academicServicesCannotCreateAContext() throws Exception {
        mockMvc.perform(post("/api/grouping-contexts").contentType(MediaType.APPLICATION_JSON).content(VALID_CREATE))
            .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "prof", roles = "DOCENTE")
    void blankOrMissingNameReturns400() throws Exception {
        mockMvc.perform(post("/api/grouping-contexts").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"   \",\"studentIds\":[1,2,3,4]}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors.name").value("Name is required"));

        mockMvc.perform(post("/api/grouping-contexts").contentType(MediaType.APPLICATION_JSON)
                .content("{\"studentIds\":[1,2,3,4]}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors.name").value("Name is required"));

        verify(service, never()).create(any(), any());
    }

    @Test
    @WithMockUser(username = "prof", roles = "DOCENTE")
    void nameLongerThan150CharactersReturns400() throws Exception {
        mockMvc.perform(post("/api/grouping-contexts").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"" + "x".repeat(151) + "\",\"studentIds\":[1,2,3,4]}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors.name").value("Name must have at most 150 characters"));
    }

    @Test
    @WithMockUser(username = "prof", roles = "DOCENTE")
    void courseUnitCodeLongerThan50CharactersReturns400() throws Exception {
        mockMvc.perform(post("/api/grouping-contexts").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Turma A\",\"courseUnitCode\":\"" + "x".repeat(51) + "\",\"studentIds\":[1,2,3,4]}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors.courseUnitCode").value("Course unit code must have at most 50 characters"));
    }

    @Test
    @WithMockUser(username = "prof", roles = "DOCENTE")
    void emptyOrMissingStudentListReturns400() throws Exception {
        mockMvc.perform(post("/api/grouping-contexts").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Turma A\",\"studentIds\":[]}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors.studentIds").value("Student list must not be empty"));

        mockMvc.perform(post("/api/grouping-contexts").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Turma A\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors.studentIds").value("Student list must not be empty"));
    }

    @Test
    @WithMockUser(username = "prof", roles = "DOCENTE")
    void nullStudentIdReturns400() throws Exception {
        String body = mockMvc.perform(post("/api/grouping-contexts").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Turma A\",\"studentIds\":[1,null]}"))
            .andExpect(status().isBadRequest())
            .andReturn().getResponse().getContentAsString();

        assertTrue(body.contains("Student ids must not contain null"), body);

        verify(service, never()).create(any(), any());
    }

    @Test
    @WithMockUser(username = "prof", roles = "DOCENTE")
    void malformedJsonReturns400() throws Exception {
        mockMvc.perform(post("/api/grouping-contexts").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Turma A\","))
            .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(username = "prof", roles = "DOCENTE")
    void repeatedStudentIdsReturn400WithTheGeneralMessage() throws Exception {
        when(service.create(any(), eq("prof")))
            .thenThrow(new IllegalArgumentException("Student ids must not contain repeated ids"));

        mockMvc.perform(post("/api/grouping-contexts").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Turma A\",\"studentIds\":[1,2,2]}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors.general").value("Student ids must not contain repeated ids"));
    }

    @Test
    @WithMockUser(username = "prof", roles = "DOCENTE")
    void repeatedNameReturns409() throws Exception {
        when(service.create(any(), eq("prof"))).thenThrow(new DuplicateGroupingContextNameException("Turma A"));

        mockMvc.perform(post("/api/grouping-contexts").contentType(MediaType.APPLICATION_JSON).content(VALID_CREATE))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.fieldErrors.name").value("Grouping context name 'Turma A' already exists"));
    }

    @Test
    @WithMockUser(username = "prof", roles = "DOCENTE")
    void unknownStudentReturns404() throws Exception {
        when(service.create(any(), eq("prof"))).thenThrow(new StudentNotFoundException(99L));

        mockMvc.perform(post("/api/grouping-contexts").contentType(MediaType.APPLICATION_JSON).content(VALID_CREATE))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.fieldErrors.id").value("Student with id 99 was not found"));
    }

    @Test
    @WithMockUser(username = "prof", roles = "DOCENTE")
    void unknownCourseUnitReturns404() throws Exception {
        when(service.create(any(), eq("prof"))).thenThrow(new CourseUnitNotFoundException("PROG"));

        mockMvc.perform(post("/api/grouping-contexts").contentType(MediaType.APPLICATION_JSON).content(VALID_CREATE))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.fieldErrors.courseUnitCode").value("Course unit with code PROG was not found"));
    }

    // --- listar e consultar ---

    @Test
    @WithMockUser(username = "prof", roles = "DOCENTE")
    void teacherListsOnlyHisOwnContexts() throws Exception {
        when(service.findAllOwnedBy("prof")).thenReturn(List.of());

        mockMvc.perform(get("/api/grouping-contexts")).andExpect(status().isOk());

        verify(service).findAllOwnedBy("prof");
        verify(service, never()).findAll();
    }

    @Test
    @WithMockUser(roles = "SERVICOS_ACADEMICOS")
    void academicServicesListEveryContext() throws Exception {
        when(service.findAll()).thenReturn(List.of());

        mockMvc.perform(get("/api/grouping-contexts")).andExpect(status().isOk());

        verify(service).findAll();
        verify(service, never()).findAllOwnedBy(any());
    }

    @Test
    @WithMockUser(roles = "ESTUDANTE")
    void studentCannotListContexts() throws Exception {
        mockMvc.perform(get("/api/grouping-contexts")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "prof", roles = "DOCENTE")
    void ownerReadsHisContext() throws Exception {
        when(service.findById(3L)).thenReturn(
            new GroupingContextResponse(3L, "Contexto 3", null, Instant.parse("2026-12-01T10:00:00Z"), List.of(1L)));

        mockMvc.perform(get("/api/grouping-contexts/3"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value("Contexto 3"));
    }

    @Test
    @WithMockUser(username = "prof", roles = "DOCENTE")
    void otherTeachersContextReturns403() throws Exception {
        mockMvc.perform(get("/api/grouping-contexts/4")).andExpect(status().isForbidden());

        verify(service, never()).findById(any());
    }

    @Test
    @WithMockUser(username = "prof", roles = "DOCENTE")
    void teacherAskingForAnUnknownContextGets403BecauseNobodyOwnsIt() throws Exception {
        mockMvc.perform(get("/api/grouping-contexts/99")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "SERVICOS_ACADEMICOS")
    void academicServicesAskingForAnUnknownContextGet404() throws Exception {
        when(service.findById(99L)).thenThrow(new GroupingContextNotFoundException(99L));

        mockMvc.perform(get("/api/grouping-contexts/99"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.fieldErrors.id").value("Grouping context with id 99 was not found"));
    }

    // --- substituir estudantes ---

    @Test
    @WithMockUser(username = "prof", roles = "DOCENTE")
    void ownerReplacesTheStudents() throws Exception {
        when(service.replaceStudents(eq(3L), any(GroupingContextStudentsRequest.class))).thenReturn(
            new GroupingContextResponse(3L, "Contexto 3", null, Instant.parse("2026-12-01T10:00:00Z"), List.of(1L, 2L, 3L, 4L)));

        mockMvc.perform(put("/api/grouping-contexts/3/students")
                .contentType(MediaType.APPLICATION_JSON).content(VALID_STUDENTS))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.studentIds[3]").value(4));

        ArgumentCaptor<GroupingContextStudentsRequest> sent = ArgumentCaptor.forClass(GroupingContextStudentsRequest.class);
        verify(service).replaceStudents(eq(3L), sent.capture());
        assertEquals(List.of(1L, 2L, 3L, 4L), sent.getValue().studentIds());
    }

    @Test
    @WithMockUser(username = "prof", roles = "DOCENTE")
    void emptyStudentListOnReplaceReturns400() throws Exception {
        mockMvc.perform(put("/api/grouping-contexts/3/students")
                .contentType(MediaType.APPLICATION_JSON).content("{\"studentIds\":[]}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors.studentIds").value("Student list must not be empty"));

        verify(service, never()).replaceStudents(any(), any());
    }

    @Test
    @WithMockUser(username = "prof", roles = "DOCENTE")
    void unknownStudentOnReplaceReturns404() throws Exception {
        when(service.replaceStudents(eq(3L), any())).thenThrow(new StudentNotFoundException(99L));

        mockMvc.perform(put("/api/grouping-contexts/3/students")
                .contentType(MediaType.APPLICATION_JSON).content(VALID_STUDENTS))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.fieldErrors.id").value("Student with id 99 was not found"));
    }

    @Test
    @WithMockUser(username = "prof", roles = "DOCENTE")
    void otherTeachersContextCannotHaveItsStudentsReplaced() throws Exception {
        mockMvc.perform(put("/api/grouping-contexts/4/students")
                .contentType(MediaType.APPLICATION_JSON).content(VALID_STUDENTS))
            .andExpect(status().isForbidden());

        verify(service, never()).replaceStudents(any(), any());
    }

    @Test
    @WithMockUser(roles = "SERVICOS_ACADEMICOS")
    void academicServicesCannotReplaceStudents() throws Exception {
        mockMvc.perform(put("/api/grouping-contexts/3/students")
                .contentType(MediaType.APPLICATION_JSON).content(VALID_STUDENTS))
            .andExpect(status().isForbidden());
    }

    private void givenContext(Long contextId, Long ownerId) {
        GroupingContext context = new GroupingContext("Contexto " + contextId, null);
        context.assignOwner(ownerId);
        when(contexts.findById(contextId)).thenReturn(Optional.of(context));
    }
}

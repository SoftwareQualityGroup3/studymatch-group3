package pt.studymatch.controller;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import pt.studymatch.config.SecurityConfig;
import pt.studymatch.domain.AppUser;
import pt.studymatch.domain.GroupingContext;
import pt.studymatch.exception.GroupingContextNotFoundException;
import pt.studymatch.exception.InvalidGroupConfigurationException;
import pt.studymatch.repository.AppUserRepository;
import pt.studymatch.repository.GroupGenerationRepository;
import pt.studymatch.repository.GroupingContextRepository;
import pt.studymatch.security.GenerationAccessPolicy;
import pt.studymatch.service.GroupGenerationService;

// o docente "prof" tem id 7; o contexto 3 é dele, o 4 é de outro, o 99 não existe
@WebMvcTest(GroupGenerationController.class)
@Import({SecurityConfig.class, GenerationAccessPolicy.class})
class GroupGenerationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GroupGenerationService service;

    @MockitoBean
    private AppUserRepository users;

    @MockitoBean
    private GroupingContextRepository contexts;

    @MockitoBean
    private GroupGenerationRepository generations;

    @BeforeEach
    void setUp() {
        AppUser prof = mock(AppUser.class);
        when(prof.getId()).thenReturn(7L);
        when(users.findByUsername("prof")).thenReturn(Optional.of(prof));
        givenContext(3L, 7L);
        givenContext(4L, 8L);
    }

    @Test
    void withoutCredentialsReturns401() throws Exception {
        mockMvc.perform(post("/api/grouping-contexts/3/generate"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "prof", roles = "DOCENTE")
    void ownerGenerates() throws Exception {
        mockMvc.perform(post("/api/grouping-contexts/3/generate"))
            .andExpect(status().isCreated());

        verify(service).generate(3L);
    }

    @Test
    @WithMockUser(username = "prof", roles = "DOCENTE")
    void otherTeachersContextReturns403() throws Exception {
        mockMvc.perform(post("/api/grouping-contexts/4/generate"))
            .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "SERVICOS_ACADEMICOS")
    void academicServicesCanReadButNotGenerate() throws Exception {
        mockMvc.perform(post("/api/grouping-contexts/3/generate"))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/grouping-contexts/3/generations"))
            .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "prof", roles = "DOCENTE")
    void unknownContextReturns404() throws Exception {
        when(service.generate(99L)).thenThrow(new GroupingContextNotFoundException(99L));

        mockMvc.perform(post("/api/grouping-contexts/99/generate"))
            .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "prof", roles = "DOCENTE")
    void impossibleConfigurationReturns422() throws Exception {
        when(service.generate(3L)).thenThrow(new InvalidGroupConfigurationException(7));

        mockMvc.perform(post("/api/grouping-contexts/3/generate"))
            .andExpect(status().is(422))
            .andExpect(jsonPath("$.fieldErrors.general").exists());
    }

    @Test
    @WithMockUser(username = "ana", roles = "ESTUDANTE")
    void studentSeesOnlyOwnGroups() throws Exception {
        mockMvc.perform(get("/api/me/groups"))
            .andExpect(status().isOk());

        verify(service).findMyGroups("ana");
    }

    @Test
    @WithMockUser(roles = "ESTUDANTE")
    void studentCannotReadAGeneration() throws Exception {
        mockMvc.perform(get("/api/generations/1"))
            .andExpect(status().isForbidden());
    }

    private void givenContext(Long contextId, Long ownerId) {
        GroupingContext context = new GroupingContext("Contexto " + contextId, null);
        context.assignOwner(ownerId);
        when(contexts.findById(contextId)).thenReturn(Optional.of(context));
    }
}

package pt.studymatch.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import pt.studymatch.config.SecurityConfig;
import pt.studymatch.domain.AppUser;
import pt.studymatch.domain.Competency;
import pt.studymatch.domain.SessionStatus;
import pt.studymatch.domain.Student;
import pt.studymatch.dto.AnswerRequest;
import pt.studymatch.dto.QuestionResponse;
import pt.studymatch.dto.TestSessionResponse;
import pt.studymatch.exception.StudentNotFoundException;
import pt.studymatch.exception.TestConflictException;
import pt.studymatch.exception.TestSessionNotFoundException;
import pt.studymatch.exception.TestUnavailableException;
import pt.studymatch.repository.AppUserRepository;
import pt.studymatch.repository.GroupingContextRepository;
import pt.studymatch.security.AccessPolicy;
import pt.studymatch.service.LevelTestService;

// testa só a camada web: códigos HTTP e JSON; o serviço é simulado
@WebMvcTest(LevelTestController.class)
// carrega as regras de segurança verdadeiras e as regras de propriedade
@Import({SecurityConfig.class, AccessPolicy.class})
// por omissão, os testes correm como a própria estudante
@WithMockUser(username = "ana", roles = "ESTUDANTE")
class LevelTestControllerTest {

    private static final String URL = "/api/students/1/tests";

    // simula pedidos HTTP sem arrancar um servidor
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private LevelTestService levelTestService;

    // o SecurityConfig precisa deste repositório
    @MockitoBean
    private AppUserRepository appUserRepository;

    // a AccessPolicy precisa deste repositório
    @MockitoBean
    private GroupingContextRepository groupingContextRepository;

    // liga a utilizadora "ana" ao estudante 1, antes de cada teste
    @BeforeEach
    void linkAnaToStudentOne() {
        Student student = mock(Student.class);
        when(student.getId()).thenReturn(1L);
        AppUser ana = mock(AppUser.class);
        when(ana.getStudent()).thenReturn(student);
        when(appUserRepository.findByUsername("ana")).thenReturn(Optional.of(ana));
    }

    // resposta de exemplo com o primeiro item
    private static TestSessionResponse firstItem() {
        QuestionResponse item = new QuestionResponse(1, 20, "Pergunta",
            List.of(new QuestionResponse.Option("A", "a")), 60,
            Instant.parse("2026-01-01T10:01:00Z"));
        return new TestSessionResponse(1L, Competency.DATABASES,
            SessionStatus.IN_PROGRESS, item, null);
    }

    @Test
    @WithAnonymousUser
    void withoutCredentialsReturns401() throws Exception {
        mockMvc.perform(get(URL))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void startReturnsTheItemWithoutTheCorrectAnswer() throws Exception {
        when(levelTestService.start(1L, Competency.DATABASES)).thenReturn(firstItem());

        mockMvc.perform(post(URL + "/DATABASES"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.currentItem.position").value(1))
            .andExpect(jsonPath("$.currentItem.correctOption").doesNotExist());
    }

    @Test
    void listReturns200() throws Exception {
        when(levelTestService.results(1L)).thenReturn(List.of());

        mockMvc.perform(get(URL))
            .andExpect(status().isOk());
    }

    @Test
    void unknownStudentReturns404() throws Exception {
        when(levelTestService.results(1L)).thenThrow(new StudentNotFoundException(1L));

        mockMvc.perform(get(URL))
            .andExpect(status().isNotFound());
    }

    @Test
    void missingSessionReturns404() throws Exception {
        when(levelTestService.get(1L, Competency.DATABASES))
            .thenThrow(new TestSessionNotFoundException());

        mockMvc.perform(get(URL + "/DATABASES"))
            .andExpect(status().isNotFound());
    }

    @Test
    void unknownCompetencyReturns400() throws Exception {
        mockMvc.perform(post(URL + "/COOKING"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void emptyAnswerReturns400() throws Exception {
        mockMvc.perform(put(URL + "/DATABASES/answer")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void invalidOptionReturns400() throws Exception {
        when(levelTestService.answer(any(), any(), any(AnswerRequest.class)))
            .thenThrow(new IllegalArgumentException("Invalid option"));

        mockMvc.perform(put(URL + "/DATABASES/answer")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"position\": 1, \"answer\": \"Z\"}"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void conflictReturns409() throws Exception {
        when(levelTestService.start(1L, Competency.DATABASES))
            .thenThrow(new TestConflictException("This test is already finished"));

        mockMvc.perform(post(URL + "/DATABASES"))
            .andExpect(status().isConflict());
    }

    @Test
    void unavailableTestReturns503() throws Exception {
        when(levelTestService.start(1L, Competency.PROGRAMMING))
            .thenThrow(new TestUnavailableException("Not available"));

        mockMvc.perform(post(URL + "/PROGRAMMING"))
            .andExpect(status().isServiceUnavailable());
    }
}

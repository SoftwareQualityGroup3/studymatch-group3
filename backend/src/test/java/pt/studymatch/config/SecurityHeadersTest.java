package pt.studymatch.config;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import pt.studymatch.controller.CourseUnitController;
import pt.studymatch.repository.AppUserRepository;
import pt.studymatch.service.CourseUnitService;

/**
 * Cabeçalhos de segurança que a API devolve (S3-37, alertas do ZAP).
 */
@WebMvcTest(CourseUnitController.class)
@Import(SecurityConfig.class)
class SecurityHeadersTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CourseUnitService courseUnitService;

    @MockitoBean
    private AppUserRepository appUserRepository;

    @Test
    @WithMockUser
    void apiResponsesAreOnlyForTheSameOrigin() throws Exception {
        mockMvc.perform(get("/api/course-units"))
            .andExpect(status().isOk())
            .andExpect(header().string("Cross-Origin-Resource-Policy", "same-origin"));
    }

    @Test
    @WithMockUser
    void theDefaultSecurityHeadersAreStillThere() throws Exception {
        mockMvc.perform(get("/api/course-units"))
            .andExpect(header().string("X-Content-Type-Options", "nosniff"))
            .andExpect(header().string("X-Frame-Options", "DENY"))
            .andExpect(header().string("Cache-Control", "no-cache, no-store, max-age=0, must-revalidate"));
    }
}

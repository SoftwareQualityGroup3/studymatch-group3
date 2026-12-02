package pt.studymatch.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pt.studymatch.domain.Competency;
import pt.studymatch.domain.CourseUnit;
import pt.studymatch.dto.CourseUnitResponse;
import pt.studymatch.repository.CourseUnitRepository;

@ExtendWith(MockitoExtension.class)
class CourseUnitServiceTest {
    @Mock
    private CourseUnitRepository courseUnitRepository;

    @InjectMocks
    private CourseUnitService courseUnitService;

    @Test
    void returnsCourseUnitsOrderedByCodeWithWeightsSummingToOne() {
        CourseUnit web = new CourseUnit("WEB", "Tecnologias Web", 6,
            Map.of(
                Competency.PROGRAMMING, 0.8,
                Competency.SOFTWARE_ENGINEERING, 0.2
            ));
        CourseUnit databases = new CourseUnit("BD", "Bases de Dados", 6,
            Map.of(Competency.DATABASES, 1.0));

        when(courseUnitRepository.findAll()).thenReturn(List.of(web, databases));

        List<CourseUnitResponse> responses = courseUnitService.findAll();

        assertEquals(2, responses.size());
        assertEquals("BD", responses.getFirst().code());
        assertEquals("WEB", responses.getLast().code());
        assertEquals(
            1.0,
            responses.getLast().competencyWeights().values().stream()
                .mapToDouble(Double::doubleValue)
                .sum(),
            1e-9
        );
        assertEquals(0.8,
            responses.getLast().competencyWeights().get(Competency.PROGRAMMING));
        assertEquals(0.2,
            responses.getLast().competencyWeights().get(Competency.SOFTWARE_ENGINEERING));

        verify(courseUnitRepository).findAll();
    }

    @Test
    void returnsCourseUnitWithoutCompetencies() {
        CourseUnit courseUnit = new CourseUnit("GEN", "UC sem competências", 6, Map.of());
        when(courseUnitRepository.findAll()).thenReturn(List.of(courseUnit));

        List<CourseUnitResponse> responses = courseUnitService.findAll();

        assertEquals(1, responses.size());
        assertEquals("GEN", responses.getFirst().code());
        assertEquals(Map.of(), responses.getFirst().competencyWeights());

        verify(courseUnitRepository).findAll();
    }

    @Test
    void returnsEmptyListWhenThereAreNoCourseUnits() {
        when(courseUnitRepository.findAll()).thenReturn(List.of());

        assertEquals(List.of(), courseUnitService.findAll());

        verify(courseUnitRepository).findAll();
    }
}

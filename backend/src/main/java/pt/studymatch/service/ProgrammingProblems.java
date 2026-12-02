package pt.studymatch.service;

import java.util.List;
import org.springframework.stereotype.Component;
import pt.studymatch.domain.ProgrammingDetails;
import pt.studymatch.dto.ProgrammingInfo;
import pt.studymatch.repository.ProgrammingDetailsRepository;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

/**
 * Lê os problemas de Programação guardados e separa o que é visível
 * (assinatura e exemplos) do que fica no servidor (testes ocultos).
 */
@Component
public class ProgrammingProblems {

    private final ProgrammingDetailsRepository repository;
    private final ObjectMapper objectMapper;

    public ProgrammingProblems(ProgrammingDetailsRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    /** O que pode ir para o browser. */
    public ProgrammingInfo info(String questionId) {
        ProgrammingDetails details = find(questionId);
        List<ProgrammingInfo.Example> examples = objectMapper.readValue(
            details.getExamples(), new TypeReference<List<ProgrammingInfo.Example>>() {
            });
        return new ProgrammingInfo(details.getSignature(), examples);
    }

    /** O problema completo, para o executor. Nunca é devolvido pela API. */
    public ProgrammingProblem problem(String questionId) {
        ProgrammingDetails details = find(questionId);
        List<ProgrammingProblem.TestCase> tests = objectMapper.readValue(
            details.getHiddenTests(), new TypeReference<List<ProgrammingProblem.TestCase>>() {
            });
        return new ProgrammingProblem(questionId, details.getMethodName(), tests);
    }

    private ProgrammingDetails find(String questionId) {
        return repository.findById(questionId)
            .orElseThrow(() -> new IllegalStateException("Missing programming problem " + questionId));
    }
}

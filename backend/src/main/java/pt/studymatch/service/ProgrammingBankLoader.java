package pt.studymatch.service;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import pt.studymatch.domain.Competency;
import pt.studymatch.domain.ProgrammingDetails;
import pt.studymatch.domain.Question;
import pt.studymatch.repository.ProgrammingDetailsRepository;
import pt.studymatch.repository.QuestionRepository;
import tools.jackson.databind.ObjectMapper;

/**
 * Carrega question-bank/programming/*.json no arranque.
 * Problemas que já existem são ignorados.
 */
@Component
public class ProgrammingBankLoader implements ApplicationRunner {

    private static final String BANK_FILES = "classpath*:question-bank/programming/*.json";

    private final QuestionRepository questionRepository;
    private final ProgrammingDetailsRepository detailsRepository;
    private final ObjectMapper objectMapper;

    public ProgrammingBankLoader(QuestionRepository questionRepository,
                                 ProgrammingDetailsRepository detailsRepository,
                                 ObjectMapper objectMapper) {
        this.questionRepository = questionRepository;
        this.detailsRepository = detailsRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        try {
            Resource[] files = new PathMatchingResourcePatternResolver().getResources(BANK_FILES);
            for (Resource file : files) {
                loadFile(file);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read the programming bank", e);
        }
    }

    private void loadFile(Resource file) throws IOException {
        try (InputStream input = file.getInputStream()) {
            BankFile bank = objectMapper.readValue(input, BankFile.class);

            for (BankProblem problem : bank.problems()) {
                if (!questionRepository.existsById(problem.id())) {
                    save(problem);
                }
            }
        }
    }

    private void save(BankProblem problem) {
        // valida antes de gravar: o record recusa um problema sem testes
        new ProgrammingProblem(problem.id(), problem.methodName(), problem.tests());

        // nos problemas de Programação não há opções nem resposta certa
        questionRepository.save(new Question(problem.id(), Competency.PROGRAMMING,
            problem.level(), problem.variant(), problem.statement(),
            null, null, null, null, null));

        detailsRepository.save(new ProgrammingDetails(problem.id(), problem.signature(),
            problem.methodName(),
            objectMapper.writeValueAsString(problem.examples()),
            objectMapper.writeValueAsString(problem.tests())));
    }

    // formato dos ficheiros; campos extra são ignorados
    @JsonIgnoreProperties(ignoreUnknown = true)
    record BankFile(List<BankProblem> problems) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record BankProblem(String id, int level, int variant, String statement,
                       String signature, String methodName, List<Example> examples,
                       List<ProgrammingProblem.TestCase> tests) {
    }

    /** Exemplo visível, escrito para o estudante ler. */
    record Example(String input, String output) {
    }
}

package pt.studymatch.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Parte de um problema de Programação que as perguntas normais não têm.
 * O id é o mesmo da pergunta (question).
 */
@Entity
@Table(name = "programming_problem")
public class ProgrammingDetails {

    @Id
    @Column(name = "question_id", length = 60)
    private String questionId;

    @Column(name = "signature", nullable = false, length = 300)
    private String signature;

    @Column(name = "method_name", nullable = false, length = 60)
    private String methodName;

    // JSON com os exemplos que o estudante vê
    @Column(name = "examples", nullable = false, columnDefinition = "text")
    private String examples;

    // JSON com os testes ocultos; nunca pode ir para o browser
    @Column(name = "hidden_tests", nullable = false, columnDefinition = "text")
    private String hiddenTests;

    protected ProgrammingDetails() {
        // exigido pelo JPA
    }

    public ProgrammingDetails(String questionId, String signature, String methodName,
                              String examples, String hiddenTests) {
        this.questionId = questionId;
        this.signature = signature;
        this.methodName = methodName;
        this.examples = examples;
        this.hiddenTests = hiddenTests;
    }

    public String getQuestionId() {
        return questionId;
    }

    public String getSignature() {
        return signature;
    }

    public String getMethodName() {
        return methodName;
    }

    public String getExamples() {
        return examples;
    }

    public String getHiddenTests() {
        return hiddenTests;
    }
}

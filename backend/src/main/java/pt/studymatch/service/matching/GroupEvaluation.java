package pt.studymatch.service.matching;

/** Resultado da avaliação de um grupo: termos, J e score (0 a 100). */
public record GroupEvaluation(ScoreTerms terms, double j, int score) {
}

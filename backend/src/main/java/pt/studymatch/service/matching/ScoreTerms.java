package pt.studymatch.service.matching;

/** Termos de J; os nomes são os que o frontend (S3-19) espera. */
public record ScoreTerms(double troca, double resiliencia, double equilibrio, double repeticao) {
}

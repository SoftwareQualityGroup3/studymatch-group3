package pt.studymatch.service;

/**
 * Lógica de cold start: junta as notas com o teste de nível.
 * Não acede à base de dados, por isso é fácil de testar.
 */
public final class ColdStartCalculator {

    /**
     * Junta a média das notas (M) com o resultado do teste (R).
     * null significa "não há dados"; zero é uma nota válida.
     */
    public Double combine(Double academicScore, Double testScore) {
        validateScore(academicScore);
        validateScore(testScore);

        // Só teste (ou nada, e então devolve null).
        if (academicScore == null) {
            return testScore;
        }
        // Só notas.
        if (testScore == null) {
            return academicScore;
        }
        // Ambos: as notas pesam mais do que o teste.
        return ProfileRules.ACADEMIC_WEIGHT * academicScore
            + ProfileRules.TEST_WEIGHT * testScore;
    }

    /**
     * Confiança T = E / (E + 2). Mede quantas evidências há,
     * não a probabilidade de o nível estar certo.
     */
    public double confidence(int evidenceCount) {
        if (evidenceCount < 0) {
            throw new IllegalArgumentException("Evidence count cannot be negative");
        }
        // O cast evita a divisão inteira, que daria sempre 0.
        return (double) evidenceCount / (evidenceCount + ProfileRules.CONFIDENCE_CONSTANT);
    }

    // Uma pontuação, quando existe, tem de estar entre 0 e 20.
    private void validateScore(Double score) {
        if (score != null
            && (!Double.isFinite(score) || score < 0 || score > ProfileRules.MAX_SCORE)) {
            throw new IllegalArgumentException("Score must be finite and between 0 and 20");
        }
    }
}

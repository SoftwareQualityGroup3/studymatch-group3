package pt.studymatch.service.matching;

/** Constantes do matching (docs/matching-strategy.md, secção 8). */
public final class MatchingRules {

    public static final double STRONG_LEVEL = 12.0;
    public static final double STRONG_CONFIDENCE = 0.4;

    /** Diferença mínima e máxima de nível para um estudante poder ajudar outro. */
    public static final double MIN_HELP_GAP = 2.0;
    public static final double MAX_HELP_GAP = 8.0;

    /** Escala do Equilíbrio. */
    public static final double BALANCE_SCALE = 8.0;

    public static final double WEIGHT_TROCA = 0.50;
    public static final double WEIGHT_RESILIENCIA = 0.30;
    public static final double WEIGHT_EQUILIBRIO = 0.20;
    public static final double PENALTY_REPETICAO = 0.20;

    private MatchingRules() {
        // só tem constantes
    }
}

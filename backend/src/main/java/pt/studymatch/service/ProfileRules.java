package pt.studymatch.service;

/**
 * Constantes do cálculo do perfil (ADR-004, secções 7 e 8).
 * Ficam num só sítio para não haver "números mágicos" no código.
 */
public final class ProfileRules {

    /** Peso das notas quando há notas e teste. */
    public static final double ACADEMIC_WEIGHT = 0.7;

    /** Peso do teste quando há notas e teste. */
    public static final double TEST_WEIGHT = 0.3;

    /** Constante da confiança T = E / (E + 2). */
    public static final int CONFIDENCE_CONSTANT = 2;

    /** Nota máxima da escala. */
    public static final double MAX_SCORE = 20.0;

    private ProfileRules() {
        // só tem constantes, não se criam objetos
    }
}

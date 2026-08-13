package org.example.classroompb.dto;

/**
 * RF48: representa a nota (ou ausência dela) de um aluno em uma avaliação específica do diário,
 * junto com os dados da própria avaliação (descrição, etapa, peso, nota máxima). Usado para exibir
 * o lançamento de notas por avaliação no CLI (lançar, alterar e acompanhar).
 */
public record NotaAvaliacaoDTO(
        String codigoAvaliacao,
        String descricaoAvaliacao,
        int etapa,
        double peso,
        double notaMaxima,
        Double nota) {

    /** Diz se o aluno já possui nota lançada para esta avaliação. */
    public boolean lancada() {
        return nota != null;
    }

    @Override
    public String toString() {
        return "["
                + codigoAvaliacao
                + "] "
                + descricaoAvaliacao
                + " (etapa "
                + etapa
                + ", peso "
                + peso
                + ", máx "
                + notaMaxima
                + ") -> "
                + (lancada() ? nota : "sem nota lançada");
    }
}

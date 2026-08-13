package org.example.classroompb.model;

/**
 * RF37/RF50: representa o resultado final de uma turma no histórico acadêmico do aluno.
 *
 * <p>O histórico mantém somente dados consolidados da turma encerrada: período, disciplina,
 * identificação da turma, nota final, frequência final e situação. Notas por avaliação, aulas e
 * registros individuais de frequência permanecem nas entidades e repositórios do diário.
 */
public record ItemHistoricoAcademico(
        String periodoLetivo,
        String codigoDisciplina,
        String nomeDisciplina,
        String codigoTurma,
        double notaFinal,
        double frequenciaFinal,
        SituacaoFinal situacao) {

    @Override
    public String toString() {
        return periodoLetivo
                + " | "
                + codigoDisciplina
                + " - "
                + nomeDisciplina
                + " | turma="
                + codigoTurma
                + " | nota final="
                + String.format("%.2f", notaFinal)
                + " | frequência final="
                + String.format("%.1f", frequenciaFinal)
                + "%"
                + " | situação="
                + situacao;
    }
}

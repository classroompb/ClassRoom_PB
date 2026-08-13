package org.example.classroompb.dto;

import java.util.List;
import org.example.classroompb.model.Diario;

/**
 * RF51: visão consolidada de um diário para o aluno matriculado na turma correspondente. Mantém os
 * detalhes acadêmicos no diário: frequência, notas por avaliação e média parcial.
 */
public record ConsultaDiarioAlunoDTO(
        Diario diario,
        Double frequenciaPercentual,
        List<NotaAvaliacaoDTO> notasAvaliacoes,
        double mediaParcial) {

    public boolean possuiFrequenciaRegistrada() {
        return frequenciaPercentual != null;
    }
}

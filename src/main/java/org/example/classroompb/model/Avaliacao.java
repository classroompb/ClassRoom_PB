package org.example.classroompb.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Boletim de um aluno em uma turma (Release 3 / RF31+). Guarda as notas lançadas, a frequência e a
 * situação final.
 *
 * <p>RF48: a partir da migração para lançamento por avaliação, as notas não são mais uma lista
 * solta — cada nota fica associada ao código da {@link AvaliacaoDiario} (a prova/trabalho do
 * diário) que a originou, em {@link #notasPorAvaliacao}. Isso permite que o professor lance no
 * máximo uma nota por avaliação e que o serviço calcule a média ponderada pelos pesos das
 * avaliações (RF32), em vez de uma média aritmética simples.
 *
 * <p>Regras aplicáveis: RN07 (nota entre 0 e a nota máxima da avaliação), RN08 (frequência mínima
 * 75%), RN09/RN10/RN11 (faixas de média) e RN12 (falta prevalece sobre a nota). O cálculo da média
 * ponderada e da situação final é feito no serviço.
 */
public class Avaliacao implements Serializable {

    private static final long serialVersionUID = 2L;

    private String matriculaAluno;
    // TODO: Refatorar este atributo de codigoTurma para codigoDiario para apontar para a execução
    // da oferta (Diario).
    private String codigoTurma;
    private Map<String, Double> notasPorAvaliacao;
    private double frequencia; // percentual de presença, 0..100
    private SituacaoFinal situacao;
    private boolean fechada; // após fechada, não permite lançar/editar notas (task L2)

    public Avaliacao(String matriculaAluno, String codigoTurma) {
        this.matriculaAluno = matriculaAluno;
        this.codigoTurma = codigoTurma;
        this.notasPorAvaliacao = new LinkedHashMap<>();
        this.frequencia = 0.0;
        this.situacao = SituacaoFinal.EM_ANDAMENTO;
        this.fechada = false;
    }

    // Getters
    public String getMatriculaAluno() {
        return matriculaAluno;
    }

    public String getCodigoTurma() {
        return codigoTurma;
    }

    /** Notas lançadas, na ordem em que foram registradas. Não indica a qual avaliação pertencem. */
    public List<Double> getNotas() {
        return new ArrayList<>(notasPorAvaliacao.values());
    }

    /** RF48: notas lançadas, indexadas pelo código da {@link AvaliacaoDiario} de origem. */
    public Map<String, Double> getNotasPorAvaliacao() {
        return new LinkedHashMap<>(notasPorAvaliacao);
    }

    public double getFrequencia() {
        return frequencia;
    }

    public SituacaoFinal getSituacao() {
        return situacao;
    }

    public boolean isFechada() {
        return fechada;
    }

    public void setFrequencia(double frequencia) {
        if (frequencia < 0 || frequencia > 100) {
            throw new IllegalArgumentException("Frequência deve estar entre 0 e 100.");
        }
        this.frequencia = frequencia;
    }

    public void setSituacao(SituacaoFinal situacao) {
        this.situacao = situacao;
    }

    /**
     * Fecha a avaliação: a partir daqui as notas não podem mais ser editadas (RF de edição — task
     * L2).
     */
    public void fechar() {
        this.fechada = true;
    }

    /**
     * RF48: lança a nota do aluno para uma avaliação específica do diário (identificada por {@code
     * codigoAvaliacao}). Valida RN07 (0 a {@code notaMaxima}, que vem da própria {@link
     * AvaliacaoDiario}) e bloqueia se o boletim já estiver fechado. Só pode haver uma nota por
     * avaliação — para corrigir um valor já lançado, use {@link #alterarNotaAvaliacao(String,
     * double, double)}.
     */
    public void lancarNotaAvaliacao(String codigoAvaliacao, double nota, double notaMaxima) {
        if (fechada) {
            throw new IllegalArgumentException(
                    "Avaliação fechada — não é possível lançar/editar notas.");
        }
        if (codigoAvaliacao == null || codigoAvaliacao.isBlank()) {
            throw new IllegalArgumentException("Código da avaliação não pode ser vazio.");
        }
        if (nota < 0 || nota > notaMaxima) {
            throw new IllegalArgumentException(
                    "Nota deve estar entre 0 e " + notaMaxima + ". (RN07)");
        }
        if (notasPorAvaliacao.containsKey(codigoAvaliacao)) {
            throw new IllegalArgumentException(
                    "Já existe nota lançada para esta avaliação. Use a opção de alterar nota.");
        }
        notasPorAvaliacao.put(codigoAvaliacao, nota);
    }

    /**
     * RF48/RF34: altera a nota já lançada para uma avaliação específica do diário, validando RN07 e
     * o fechamento.
     */
    public void alterarNotaAvaliacao(String codigoAvaliacao, double novaNota, double notaMaxima) {
        if (fechada) {
            throw new IllegalArgumentException(
                    "Avaliação fechada — não é possível lançar/editar notas.");
        }
        if (!notasPorAvaliacao.containsKey(codigoAvaliacao)) {
            throw new IllegalArgumentException(
                    "Nenhuma nota lançada para esta avaliação. Use a opção de lançar nota.");
        }
        if (novaNota < 0 || novaNota > notaMaxima) {
            throw new IllegalArgumentException(
                    "Nota deve estar entre 0 e " + notaMaxima + ". (RN07)");
        }
        notasPorAvaliacao.put(codigoAvaliacao, novaNota);
    }

    /** Diz se já há uma nota lançada para a avaliação informada. */
    public boolean possuiNotaPara(String codigoAvaliacao) {
        return notasPorAvaliacao.containsKey(codigoAvaliacao);
    }

    /**
     * Média aritmética simples das notas lançadas, sem considerar peso. Serve de fallback quando
     * não há informação de peso disponível; a média oficial do RF32 (ponderada pelos pesos das
     * avaliações do diário) é calculada em {@code AvaliacaoService}.
     */
    public double calcularMedia() {
        if (notasPorAvaliacao.isEmpty()) {
            return 0.0;
        }
        double soma = 0.0;
        for (double n : notasPorAvaliacao.values()) {
            soma += n;
        }
        return soma / notasPorAvaliacao.size();
    }

    @Override
    public String toString() {
        return "Avaliacao{"
                + "aluno='"
                + matriculaAluno
                + '\''
                + ", turma='"
                + codigoTurma
                + '\''
                + ", notasPorAvaliacao="
                + notasPorAvaliacao
                + ", frequencia="
                + frequencia
                + "%"
                + ", situacao="
                + situacao
                + ", fechada="
                + fechada
                + '}';
    }
}

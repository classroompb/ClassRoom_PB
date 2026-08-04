package org.example.classroompb.model;

import java.io.Serializable;
import java.util.UUID;

/**
 * RF47: avaliação cadastrada pelo professor dentro de um diário.
 *
 * <p>Não confundir com {@link Avaliacao}, que é o boletim de um aluno numa turma. Esta classe é a
 * prova/trabalho em si: existe uma por diário e vale para todos os alunos dele. As notas de cada
 * aluno por avaliação são lançadas no RF48.
 */
public class AvaliacaoDiario implements Serializable {

    private static final long serialVersionUID = 1L;

    private String codigo;
    private String codigoDiario;
    private String descricao;
    private int etapa;
    private double peso;
    private double notaMaxima;

    public AvaliacaoDiario(
            String codigo,
            String codigoDiario,
            String descricao,
            int etapa,
            double peso,
            double notaMaxima) {
        this.codigo = (codigo != null && !codigo.isBlank()) ? codigo : UUID.randomUUID().toString();
        this.codigoDiario = codigoDiario;
        this.descricao = descricao;
        this.etapa = etapa;
        this.peso = peso;
        this.notaMaxima = notaMaxima;
    }

    public AvaliacaoDiario(
            String codigoDiario, String descricao, int etapa, double peso, double notaMaxima) {
        this(null, codigoDiario, descricao, etapa, peso, notaMaxima);
    }

    public String getCodigo() {
        return codigo;
    }

    public String getCodigoDiario() {
        return codigoDiario;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public int getEtapa() {
        return etapa;
    }

    public void setEtapa(int etapa) {
        this.etapa = etapa;
    }

    public double getPeso() {
        return peso;
    }

    public void setPeso(double peso) {
        this.peso = peso;
    }

    public double getNotaMaxima() {
        return notaMaxima;
    }

    public void setNotaMaxima(double notaMaxima) {
        this.notaMaxima = notaMaxima;
    }

    /** Valida se uma nota cabe nesta avaliação. Usado pelo lançamento de notas (RF48). */
    public boolean notaValida(double nota) {
        return nota >= 0 && nota <= notaMaxima;
    }

    @Override
    public String toString() {
        return "Avaliacao{"
                + "codigo='"
                + codigo
                + '\''
                + ", diario='"
                + codigoDiario
                + '\''
                + ", descricao='"
                + descricao
                + '\''
                + ", etapa="
                + etapa
                + ", peso="
                + peso
                + ", notaMaxima="
                + notaMaxima
                + '}';
    }
}

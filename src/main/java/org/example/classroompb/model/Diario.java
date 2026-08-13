package org.example.classroompb.model;

import java.io.Serializable;
import java.util.UUID;

public class Diario implements Serializable {

    private static final long serialVersionUID = 1L;

    private String codigo;
    private Turma turmaAssociada;
    private String descricao;
    private Professor professorResponsavel;
    private String horario;
    private String sala;
    private int cargaHoraria;
    private SituacaoDiario situacao;
    private boolean aulasConcluidas;

    public Diario(
            String codigo,
            Turma turmaAssociada,
            String descricao,
            Professor professorResponsavel,
            String horario,
            String sala,
            int cargaHoraria,
            SituacaoDiario situacao) {
        this.codigo = (codigo != null && !codigo.isBlank()) ? codigo : UUID.randomUUID().toString();
        this.turmaAssociada = turmaAssociada;
        this.descricao = descricao;
        this.professorResponsavel = professorResponsavel;
        this.horario = horario;
        this.sala = sala;
        this.cargaHoraria = cargaHoraria;
        this.situacao = (situacao != null) ? situacao : SituacaoDiario.ATIVO;
        this.aulasConcluidas = false;
    }

    public Diario(
            String codigo,
            Turma turmaAssociada,
            String descricao,
            Professor professorResponsavel,
            String horario,
            String sala,
            int cargaHoraria) {
        this(
                codigo,
                turmaAssociada,
                descricao,
                professorResponsavel,
                horario,
                sala,
                cargaHoraria,
                SituacaoDiario.ATIVO);
    }

    public Diario(
            Turma turmaAssociada,
            String descricao,
            Professor professorResponsavel,
            String horario,
            String sala,
            int cargaHoraria) {
        this(
                UUID.randomUUID().toString(),
                turmaAssociada,
                descricao,
                professorResponsavel,
                horario,
                sala,
                cargaHoraria,
                SituacaoDiario.ATIVO);
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public Turma getTurmaAssociada() {
        return turmaAssociada;
    }

    public void setTurmaAssociada(Turma turmaAssociada) {
        this.turmaAssociada = turmaAssociada;
    }

    public String getCodigoTurma() {
        return turmaAssociada != null ? turmaAssociada.getCodigo() : null;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public Professor getProfessorResponsavel() {
        return professorResponsavel;
    }

    public void setProfessorResponsavel(Professor professorResponsavel) {
        this.professorResponsavel = professorResponsavel;
    }

    public String getMatriculaProfessor() {
        return professorResponsavel != null ? professorResponsavel.getMatricula() : null;
    }

    public String getHorario() {
        return horario;
    }

    public void setHorario(String horario) {
        this.horario = horario;
    }

    public String getSala() {
        return sala;
    }

    public void setSala(String sala) {
        this.sala = sala;
    }

    public int getCargaHoraria() {
        return cargaHoraria;
    }

    public void setCargaHoraria(int cargaHoraria) {
        this.cargaHoraria = cargaHoraria;
    }

    public SituacaoDiario getSituacao() {
        return situacao;
    }

    public void setSituacao(SituacaoDiario situacao) {
        this.situacao = situacao;
    }

    public boolean isAulasConcluidas() {
        return aulasConcluidas;
    }

    public void setAulasConcluidas(boolean aulasConcluidas) {
        this.aulasConcluidas = aulasConcluidas;
    }

    public boolean isEncerrado() {
        return situacao == SituacaoDiario.ENCERRADO;
    }

    @Override
    public String toString() {
        return "Diario{"
                + "codigo='"
                + codigo
                + '\''
                + ", turma="
                + (turmaAssociada != null ? turmaAssociada.getCodigo() : "null")
                + ", descricao='"
                + descricao
                + '\''
                + ", professor="
                + (professorResponsavel != null ? professorResponsavel.getNome() : "null")
                + ", horario='"
                + horario
                + '\''
                + ", sala='"
                + sala
                + '\''
                + ", cargaHoraria="
                + cargaHoraria
                + ", situacao="
                + situacao
                + ", aulasConcluidas="
                + aulasConcluidas
                + '}';
    }
}

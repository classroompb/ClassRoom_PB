package classroompb.service;

import static org.junit.jupiter.api.Assertions.*;

import org.example.classroompb.model.AvaliacaoDiario;
import org.example.classroompb.model.Diario;
import org.example.classroompb.model.Disciplina;
import org.example.classroompb.model.PeriodoLetivo;
import org.example.classroompb.model.Professor;
import org.example.classroompb.model.SituacaoDiario;
import org.example.classroompb.model.Turma;
import org.junit.jupiter.api.Test;

class DiarioEAvaliacaoDiarioModelTest {

    private Turma turma(String codigo) {
        return new Turma(
                codigo, new Disciplina("D001", "POO", 60, 4), new PeriodoLetivo("2026.2"), 30);
    }

    private Professor professor(String matricula) {
        return new Professor("Professor", matricula, matricula + "@email.com", "1234");
    }

    @Test
    void deveCriarDiarioComCodigoESituacaoInformados() {
        Turma turma = turma("T001");
        Professor professor = professor("P001");
        Diario diario =
                new Diario(
                        "DIA1",
                        turma,
                        "Teoria",
                        professor,
                        "08:00-10:00",
                        "S1",
                        60,
                        SituacaoDiario.CANCELADO);

        assertEquals("DIA1", diario.getCodigo());
        assertSame(turma, diario.getTurmaAssociada());
        assertEquals("T001", diario.getCodigoTurma());
        assertEquals("Teoria", diario.getDescricao());
        assertSame(professor, diario.getProfessorResponsavel());
        assertEquals("P001", diario.getMatriculaProfessor());
        assertEquals("08:00-10:00", diario.getHorario());
        assertEquals("S1", diario.getSala());
        assertEquals(60, diario.getCargaHoraria());
        assertEquals(SituacaoDiario.CANCELADO, diario.getSituacao());
        assertFalse(diario.isAulasConcluidas());
        assertFalse(diario.isEncerrado());
    }

    @Test
    void deveGerarCodigoEUsarSituacaoAtivaComoPadrao() {
        Diario codigoNulo =
                new Diario(null, turma("T1"), "Teoria", professor("P1"), "08:00", "S1", 30, null);
        Diario codigoVazio =
                new Diario(" ", turma("T2"), "Prática", professor("P2"), "10:00", "L1", 30);
        Diario construtorCurto =
                new Diario(turma("T3"), "Seminário", professor("P3"), "14:00", "S2", 15);

        assertNotNull(codigoNulo.getCodigo());
        assertFalse(codigoNulo.getCodigo().isBlank());
        assertNotNull(codigoVazio.getCodigo());
        assertNotNull(construtorCurto.getCodigo());
        assertEquals(SituacaoDiario.ATIVO, codigoNulo.getSituacao());
        assertEquals(SituacaoDiario.ATIVO, codigoVazio.getSituacao());
        assertEquals(SituacaoDiario.ATIVO, construtorCurto.getSituacao());
    }

    @Test
    void deveAlterarTodosOsDadosDoDiario() {
        Diario diario = new Diario("D1", turma("T1"), "Teoria", professor("P1"), "08:00", "S1", 30);
        Turma novaTurma = turma("T2");
        Professor novoProfessor = professor("P2");

        diario.setCodigo("D2");
        diario.setTurmaAssociada(novaTurma);
        diario.setDescricao("Laboratório");
        diario.setProfessorResponsavel(novoProfessor);
        diario.setHorario("10:00");
        diario.setSala("L2");
        diario.setCargaHoraria(45);
        diario.setSituacao(SituacaoDiario.ENCERRADO);
        diario.setAulasConcluidas(true);

        assertEquals("D2", diario.getCodigo());
        assertSame(novaTurma, diario.getTurmaAssociada());
        assertEquals("T2", diario.getCodigoTurma());
        assertEquals("Laboratório", diario.getDescricao());
        assertSame(novoProfessor, diario.getProfessorResponsavel());
        assertEquals("P2", diario.getMatriculaProfessor());
        assertEquals("10:00", diario.getHorario());
        assertEquals("L2", diario.getSala());
        assertEquals(45, diario.getCargaHoraria());
        assertTrue(diario.isEncerrado());
        assertTrue(diario.isAulasConcluidas());
    }

    @Test
    void deveTratarAssociacoesNulasNoDiario() {
        Diario diario = new Diario("D1", null, "Livre", null, "08:00", "S1", 15);

        assertNull(diario.getCodigoTurma());
        assertNull(diario.getMatriculaProfessor());
        assertTrue(diario.toString().contains("turma=null"));
        assertTrue(diario.toString().contains("professor=null"));
    }

    @Test
    void deveRepresentarDiarioComoTexto() {
        Diario diario = new Diario("D1", turma("T1"), "Teoria", professor("P1"), "08:00", "S1", 30);
        String texto = diario.toString();

        assertTrue(texto.contains("D1"));
        assertTrue(texto.contains("T1"));
        assertTrue(texto.contains("Teoria"));
        assertTrue(texto.contains("Professor"));
    }

    @Test
    void deveCriarAlterarEValidarAvaliacaoDoDiario() {
        AvaliacaoDiario avaliacao = new AvaliacaoDiario("AV1", "D1", "Prova", 1, 2.0, 10.0);

        assertEquals("AV1", avaliacao.getCodigo());
        assertEquals("D1", avaliacao.getCodigoDiario());
        assertEquals("Prova", avaliacao.getDescricao());
        assertEquals(1, avaliacao.getEtapa());
        assertEquals(2.0, avaliacao.getPeso());
        assertEquals(10.0, avaliacao.getNotaMaxima());
        assertTrue(avaliacao.notaValida(0.0));
        assertTrue(avaliacao.notaValida(10.0));
        assertFalse(avaliacao.notaValida(-0.1));
        assertFalse(avaliacao.notaValida(10.1));

        avaliacao.setDescricao("Trabalho");
        avaliacao.setEtapa(2);
        avaliacao.setPeso(1.5);
        avaliacao.setNotaMaxima(8.0);

        assertEquals("Trabalho", avaliacao.getDescricao());
        assertEquals(2, avaliacao.getEtapa());
        assertEquals(1.5, avaliacao.getPeso());
        assertEquals(8.0, avaliacao.getNotaMaxima());
        assertTrue(avaliacao.toString().contains("Trabalho"));
    }

    @Test
    void deveGerarCodigoParaAvaliacaoDoDiario() {
        AvaliacaoDiario codigoNulo = new AvaliacaoDiario(null, "D1", "Prova", 1, 1.0, 10.0);
        AvaliacaoDiario codigoVazio = new AvaliacaoDiario(" ", "D1", "Prova", 1, 1.0, 10.0);
        AvaliacaoDiario construtorCurto = new AvaliacaoDiario("D1", "Prova", 1, 1.0, 10.0);

        assertNotNull(codigoNulo.getCodigo());
        assertFalse(codigoNulo.getCodigo().isBlank());
        assertNotNull(codigoVazio.getCodigo());
        assertNotNull(construtorCurto.getCodigo());
    }
}

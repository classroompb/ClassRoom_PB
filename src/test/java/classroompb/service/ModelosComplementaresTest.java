package classroompb.service;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.example.classroompb.model.*;
import org.junit.jupiter.api.Test;

class ModelosComplementaresTest {

    @Test
    void deveCobrirUsuarioAlunoEPerfis() {
        Aluno aluno = new Aluno("Aluno", "A001", "aluno@email.com", "1234");
        Professor professor = new Professor("Professor", "P001", "prof@email.com", "1234");
        Coordenador coordenador = new Coordenador("Coord", "C001", "coord@email.com", "1234");
        Administrador administrador = new Administrador("Admin", "AD01", "adm@email.com", "1234");

        assertEquals("Aluno", aluno.getNome());
        assertEquals("A001", aluno.getMatricula());
        assertEquals("aluno@email.com", aluno.getEmail());
        assertEquals("1234", aluno.getSenha());
        assertEquals(TipoUsuario.ALUNO, aluno.getTipo());
        assertEquals(TipoUsuario.PROFESSOR, professor.getTipo());
        assertEquals(TipoUsuario.COORDENADOR, coordenador.getTipo());
        assertEquals(TipoUsuario.ADMINISTRADOR, administrador.getTipo());

        aluno.setSenha("nova");
        aluno.vincularCurso("CC");
        assertEquals("nova", aluno.getSenha());
        assertEquals("CC", aluno.getCodigoCurso());
        assertTrue(aluno.toString().contains("[ALUNO]"));
        assertTrue(aluno.toString().contains("A001"));
    }

    @Test
    void deveCobrirCursoEDisciplina() {
        Curso curso = new Curso("CC", "Ciência da Computação");
        Disciplina disciplina = new Disciplina("D001", "POO", 60, 4);

        disciplina.adicionarPreRequisito("D000");

        assertEquals("CC", curso.getCodigo());
        assertEquals("Ciência da Computação", curso.getNome());
        assertEquals("[CC] Ciência da Computação", curso.toString());
        assertEquals("D001", disciplina.getCodigo());
        assertEquals("POO", disciplina.getNome());
        assertEquals(60, disciplina.getCargaHoraria());
        assertEquals(4, disciplina.getCreditos());
        assertEquals(List.of("D000"), disciplina.getPreRequisitos());
    }

    @Test
    void deveCobrirCicloDoPeriodoLetivo() {
        LocalDate inicio = LocalDate.of(2026, 8, 1);
        LocalDate fim = LocalDate.of(2026, 12, 15);
        PeriodoLetivo periodo = new PeriodoLetivo("2026.2", inicio, fim, LocalDate.now());

        assertEquals("2026.2", periodo.getIdentificador());
        assertEquals(StatusPeriodoLetivo.INATIVO, periodo.getStatus());
        assertEquals(inicio, periodo.getDataInicio());
        assertEquals(fim, periodo.getDataFim());
        assertTrue(periodo.permiteCancelamento());

        periodo.ativar();
        assertEquals(StatusPeriodoLetivo.ATIVO, periodo.getStatus());
        periodo.inativar();
        assertEquals(StatusPeriodoLetivo.INATIVO, periodo.getStatus());
        periodo.encerrar();
        assertEquals(StatusPeriodoLetivo.ENCERRADO, periodo.getStatus());
        assertEquals("2026.2 - ENCERRADO", periodo.toString());

        periodo.setDataInicio(inicio.plusDays(1));
        periodo.setDataFim(fim.plusDays(1));
        periodo.setDataLimiteCancelamento(LocalDate.now().minusDays(1));
        assertEquals(inicio.plusDays(1), periodo.getDataInicio());
        assertEquals(fim.plusDays(1), periodo.getDataFim());
        assertFalse(periodo.permiteCancelamento());
    }

    @Test
    void devePermitirCancelamentoSemDataLimite() {
        PeriodoLetivo periodo = new PeriodoLetivo("2026.1");

        assertNull(periodo.getDataInicio());
        assertNull(periodo.getDataFim());
        assertNull(periodo.getDataLimiteCancelamento());
        assertTrue(periodo.permiteCancelamento());
    }

    @Test
    void deveCobrirRegistroDePresencaEFalta() {
        LocalDate data = LocalDate.of(2026, 8, 10);
        RegistroFrequencia presenca = new RegistroFrequencia("D1", "A1", data, true);
        RegistroFrequencia falta = new RegistroFrequencia("D1", "A2", data, false);

        assertEquals("D1", presenca.getCodigoDiario());
        assertEquals("A1", presenca.getMatriculaAluno());
        assertEquals(data, presenca.getData());
        assertTrue(presenca.isPresente());
        assertFalse(presenca.isFalta());
        assertTrue(presenca.toString().contains("PRESENTE"));

        assertFalse(falta.isPresente());
        assertTrue(falta.isFalta());
        assertTrue(falta.toString().contains("FALTA"));
    }

    @Test
    void deveCobrirRecordsDeRelatorioEHistorico() {
        ItemHistoricoAcademico item =
                new ItemHistoricoAcademico(
                        "2026.2", "D001", "POO", "T001", 8.5, 90.0, SituacaoFinal.APROVADO);
        List<ItemHistoricoAcademico> itens = new ArrayList<>();
        itens.add(item);
        HistoricoAlunoCurso historico = new HistoricoAlunoCurso("A001", "Aluno", itens);
        ItemListaEspera espera = new ItemListaEspera(1, "A001", "Aluno");
        ItemRelatorioTurma relatorio =
                new ItemRelatorioTurma(
                        "A001", List.of(8.0, 9.0), 8.5, 90.0, SituacaoFinal.APROVADO);

        assertEquals("2026.2", item.periodoLetivo());
        assertEquals("D001", item.codigoDisciplina());
        assertEquals("POO", item.nomeDisciplina());
        assertEquals("T001", item.codigoTurma());
        assertEquals(8.5, item.notaFinal());
        assertEquals(90.0, item.frequenciaFinal());
        assertEquals(SituacaoFinal.APROVADO, item.situacao());
        assertTrue(
                item.toString().contains("nota final=8,50")
                        || item.toString().contains("nota final=8.50"));

        assertEquals("A001", historico.matriculaAluno());
        assertEquals("Aluno", historico.nomeAluno());
        assertSame(itens, historico.itens());
        assertTrue(historico.toString().contains("1 item(ns)"));

        assertEquals(1, espera.posicao());
        assertEquals("A001", espera.matriculaAluno());
        assertEquals("Aluno", espera.nomeAluno());
        assertEquals("1º - Aluno (A001)", espera.toString());

        assertEquals("A001", relatorio.matriculaAluno());
        assertEquals(List.of(8.0, 9.0), relatorio.notas());
        assertEquals(8.5, relatorio.media());
        assertEquals(90.0, relatorio.frequencia());
        assertEquals(SituacaoFinal.APROVADO, relatorio.situacao());
        assertTrue(relatorio.toString().contains("A001"));
    }

    @Test
    void deveCobrirValoresDosEnums() {
        assertArrayEquals(
                new TipoUsuario[] {
                    TipoUsuario.ALUNO,
                    TipoUsuario.PROFESSOR,
                    TipoUsuario.COORDENADOR,
                    TipoUsuario.ADMINISTRADOR
                },
                TipoUsuario.values());
        assertEquals(SituacaoDiario.ENCERRADO, SituacaoDiario.valueOf("ENCERRADO"));
        assertEquals(SituacaoFinal.RECUPERACAO, SituacaoFinal.valueOf("RECUPERACAO"));
        assertEquals(StatusPeriodoLetivo.ATIVO, StatusPeriodoLetivo.valueOf("ATIVO"));
    }
}

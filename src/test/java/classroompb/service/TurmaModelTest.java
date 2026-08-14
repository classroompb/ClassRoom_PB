package classroompb.service;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.example.classroompb.model.Disciplina;
import org.example.classroompb.model.PeriodoLetivo;
import org.example.classroompb.model.Professor;
import org.example.classroompb.model.Turma;
import org.junit.jupiter.api.Test;

class TurmaModelTest {

    private Turma novaTurma(int limite) {
        return new Turma(
                "T001", new Disciplina("D001", "POO", 60, 4), new PeriodoLetivo("2026.2"), limite);
    }

    @Test
    void deveInicializarTurmaEUsarConstrutoresLegados() {
        Disciplina disciplina = new Disciplina("D001", "POO", 60, 4);
        PeriodoLetivo periodo = new PeriodoLetivo("2026.2");
        Professor professor = new Professor("Ana", "P001", "ana@email.com", "1234");

        Turma atual = new Turma("T1", disciplina, periodo, 2);
        Turma legadoSemProfessor = new Turma("T2", disciplina, periodo, 3, "08:00", "S1");
        Turma legadoComProfessor =
                new Turma("T3", disciplina, professor, periodo, 4, "10:00", "S2");

        assertEquals(2, atual.getVagasDisponiveis());
        assertEquals(3, legadoSemProfessor.getLimiteVagas());
        assertEquals(4, legadoComProfessor.getLimiteVagas());
        assertSame(disciplina, atual.getDisciplina());
        assertSame(periodo, atual.getPeriodoLetivo());
    }

    @Test
    void deveMatricularCancelarEManterCopiasDefensivas() {
        Turma turma = novaTurma(2);

        turma.matricularAluno("A001");
        assertTrue(turma.alunoJaMatriculado("A001"));
        assertEquals(1, turma.getTotalMatriculados());
        assertEquals(1, turma.getVagasDisponiveis());

        List<String> matriculados = turma.getAlunoMatriculados();
        matriculados.clear();
        assertEquals(List.of("A001"), turma.getAlunoMatriculados());

        turma.cancelarMatricula("A001");
        assertFalse(turma.alunoJaMatriculado("A001"));
        assertEquals(2, turma.getVagasDisponiveis());

        turma.cancelarMatricula("INEXISTENTE");
        assertEquals(2, turma.getVagasDisponiveis());
    }

    @Test
    void deveRejeitarMatriculaDuplicadaOuSemVaga() {
        Turma turma = novaTurma(1);
        turma.matricularAluno("A001");

        assertFalse(turma.temVagasDisponiveis());
        assertThrows(IllegalArgumentException.class, () -> turma.matricularAluno("A002"));

        Turma outra = novaTurma(2);
        outra.matricularAluno("A001");
        assertThrows(IllegalArgumentException.class, () -> outra.matricularAluno("A001"));
    }

    @Test
    void deveAjustarLimiteDeVagas() {
        Turma turma = novaTurma(2);
        turma.matricularAluno("A001");

        turma.ajustarLimiteVagas(4);
        assertEquals(4, turma.getLimiteVagas());
        assertEquals(3, turma.getVagasDisponiveis());

        turma.setLimiteVagas(5);
        assertEquals(5, turma.getLimiteVagas());

        assertThrows(IllegalArgumentException.class, () -> turma.ajustarLimiteVagas(0));
        assertThrows(IllegalArgumentException.class, () -> turma.ajustarLimiteVagas(-1));
        assertThrows(IllegalArgumentException.class, () -> turma.ajustarLimiteVagas(0));
    }

    @Test
    void deveRejeitarReducaoAbaixoDoNumeroDeMatriculados() {
        Turma turma = novaTurma(3);
        turma.matricularAluno("A001");
        turma.matricularAluno("A002");

        assertThrows(IllegalArgumentException.class, () -> turma.ajustarLimiteVagas(1));
    }

    @Test
    void deveGerenciarListaDeEsperaEPromoverAluno() {
        Turma turma = novaTurma(1);
        turma.adicionarAlunoEmEspera("A001");
        turma.adicionarAlunoEmEspera("A002");

        assertTrue(turma.alunoJaEmEspera("A001"));
        assertEquals(2, turma.getTotalEmEspera());
        assertEquals(1, turma.obterPosicaoEmEspera("A001"));
        assertEquals(2, turma.obterPosicaoEmEspera("A002"));
        assertEquals(-1, turma.obterPosicaoEmEspera("A999"));

        List<String> espera = turma.getAlunosEmEspera();
        espera.clear();
        assertEquals(List.of("A001", "A002"), turma.getAlunosEmEspera());

        assertEquals("A001", turma.promoverDaEspera());
        assertTrue(turma.alunoJaMatriculado("A001"));
        assertEquals(1, turma.getTotalEmEspera());
        assertNull(turma.promoverDaEspera());
        assertEquals(List.of("A002"), turma.getAlunosEmEspera());

        turma.cancelarMatricula("A001");
        assertEquals("A002", turma.promoverDaEspera());
        assertNull(turma.promoverDaEspera());
    }

    @Test
    void deveRejeitarDuplicidadeNaListaDeEspera() {
        Turma turma = novaTurma(2);
        turma.matricularAluno("A001");

        assertThrows(IllegalArgumentException.class, () -> turma.adicionarAlunoEmEspera("A001"));

        turma.adicionarAlunoEmEspera("A002");
        assertThrows(IllegalArgumentException.class, () -> turma.adicionarAlunoEmEspera("A002"));

        turma.removerDaEspera("A002");
        assertFalse(turma.alunoJaEmEspera("A002"));
    }

    @Test
    void deveFecharTurmaUmaUnicaVez() {
        Turma turma = novaTurma(1);

        turma.fechar();
        assertTrue(turma.isFechada());
        assertThrows(IllegalStateException.class, turma::fechar);
    }

    @Test
    void deveRepresentarTurmaComESemDisciplina() {
        Turma turma = novaTurma(2);
        turma.adicionarAlunoEmEspera("A001");
        assertTrue(turma.toString().contains("POO"));
        assertTrue(turma.toString().contains("emEspera=1"));

        Turma semDisciplina = new Turma("T002", null, new PeriodoLetivo("2026.2"), 1);
        assertTrue(semDisciplina.toString().contains("disciplina=null"));
    }
}

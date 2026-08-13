package classroompb.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.example.classroompb.model.Avaliacao;
import org.example.classroompb.model.AvaliacaoDiario;
import org.example.classroompb.model.Diario;
import org.example.classroompb.model.Disciplina;
import org.example.classroompb.model.PeriodoLetivo;
import org.example.classroompb.model.SituacaoFinal;
import org.example.classroompb.model.Turma;
import org.example.classroompb.model.Usuario;
import org.example.classroompb.repository.AvaliacaoDiarioRepository;
import org.example.classroompb.repository.AvaliacaoRepository;
import org.example.classroompb.repository.DiarioRepository;
import org.example.classroompb.repository.DisciplinaRepository;
import org.example.classroompb.repository.PeriodoLetivoRepository;
import org.example.classroompb.repository.TurmaRepository;
import org.example.classroompb.repository.UsuarioRepository;
import org.example.classroompb.service.AvaliacaoDiarioService;
import org.example.classroompb.service.AvaliacaoService;
import org.example.classroompb.service.DiarioService;
import org.example.classroompb.service.DisciplinaService;
import org.example.classroompb.service.PeriodoLetivoService;
import org.example.classroompb.service.TurmaService;
import org.example.classroompb.service.UsuarioService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** RF36 — o professor deve poder fechar as notas de uma turma. */
class RF36FecharNotasTurmaTest {

    private AvaliacaoService avaliacaoService;
    private TurmaService turmaService;
    private DiarioService diarioService;
    private AvaliacaoDiarioService avaliacaoDiarioService;
    private Turma turma;
    private AvaliacaoDiario avaliacao1;

    static class AvaliacaoRepositorioFake extends AvaliacaoRepository {
        private final List<Avaliacao> lista = new ArrayList<>();

        @Override
        public List<Avaliacao> carregarTodos() {
            return new ArrayList<>(lista);
        }

        @Override
        public void salvarTodos(List<Avaliacao> avaliacoes) {
            lista.clear();
            lista.addAll(avaliacoes);
        }
    }

    static class DiarioRepositorioFake extends DiarioRepository {
        private final List<Diario> lista = new ArrayList<>();

        @Override
        public List<Diario> carregarTodos() {
            return new ArrayList<>(lista);
        }

        @Override
        public void salvarTodos(List<Diario> diarios) {
            lista.clear();
            lista.addAll(diarios);
        }
    }

    static class AvaliacaoDiarioRepositorioFake extends AvaliacaoDiarioRepository {
        private final List<AvaliacaoDiario> lista = new ArrayList<>();

        @Override
        public List<AvaliacaoDiario> carregarTodos() {
            return new ArrayList<>(lista);
        }

        @Override
        public void salvarTodos(List<AvaliacaoDiario> avaliacoes) {
            lista.clear();
            lista.addAll(avaliacoes);
        }
    }

    static class TurmaRepositorioFake extends TurmaRepository {
        private final List<Turma> lista = new ArrayList<>();

        @Override
        public List<Turma> carregarTodos() {
            return new ArrayList<>(lista);
        }

        @Override
        public void salvarTodos(List<Turma> turmas) {
            lista.clear();
            lista.addAll(turmas);
        }
    }

    static class UsuarioRepositorioFake extends UsuarioRepository {
        private final List<Usuario> lista = new ArrayList<>();

        @Override
        public List<Usuario> carregarTodos() {
            return new ArrayList<>(lista);
        }

        @Override
        public void salvarTodos(List<Usuario> usuarios) {
            lista.clear();
            lista.addAll(usuarios);
        }
    }

    static class DisciplinaRepositorioFake extends DisciplinaRepository {
        private final List<Disciplina> lista = new ArrayList<>();

        @Override
        public List<Disciplina> carregarTodos() {
            return new ArrayList<>(lista);
        }

        @Override
        public void salvarTodos(List<Disciplina> disciplinas) {
            lista.clear();
            lista.addAll(disciplinas);
        }
    }

    static class PeriodoLetivoRepositorioFake extends PeriodoLetivoRepository {
        private final List<PeriodoLetivo> lista = new ArrayList<>();

        @Override
        public List<PeriodoLetivo> carregarTodos() {
            return new ArrayList<>(lista);
        }

        @Override
        public void salvarTodos(List<PeriodoLetivo> periodos) {
            lista.clear();
            lista.addAll(periodos);
        }
    }

    @BeforeEach
    void setUp() {
        var usuarioService = new UsuarioService(new UsuarioRepositorioFake());
        var disciplinaService = new DisciplinaService(new DisciplinaRepositorioFake());
        var periodoLetivoService = new PeriodoLetivoService(new PeriodoLetivoRepositorioFake());
        turmaService =
                new TurmaService(new TurmaRepositorioFake(), usuarioService, disciplinaService);
        diarioService =
                new DiarioService(new DiarioRepositorioFake(), turmaService, usuarioService);
        avaliacaoDiarioService =
                new AvaliacaoDiarioService(new AvaliacaoDiarioRepositorioFake(), diarioService);
        avaliacaoService =
                new AvaliacaoService(
                        new AvaliacaoRepositorioFake(),
                        turmaService,
                        diarioService,
                        avaliacaoDiarioService);

        usuarioService.cadastrar("PROFESSOR", "Prof. Ana", "P001", "ana@example.com", "1234");
        usuarioService.cadastrar("ALUNO", "Aluno 1", "A001", "aluno1@example.com", "1234");

        disciplinaService.cadastrar("CC101", "Programacao I", 60, 4);
        periodoLetivoService.cadastrar("2026.1");
        PeriodoLetivo periodo = periodoLetivoService.buscarPorIdentificador("2026.1");

        turma = turmaService.ofertarTurma("CC101", "P001", periodo, 5, "08:00-10:00", "Sala A1");
        turmaService.solicitarMatricula(turma.getCodigo(), "A001");

        Diario diario =
                diarioService.cadastrarDiario(
                        turma.getCodigo(),
                        "Diário " + turma.getCodigo(),
                        "P001",
                        "08:00-10:00",
                        "Sala A1",
                        60);
        avaliacao1 =
                avaliacaoDiarioService.cadastrarAvaliacao(
                        diario.getCodigo(), "P001", "Avaliação 1", 1, 1.0, 10.0);
    }

    @Test
    void deveFecharTurmaComSucessoSeTodosOsAlunosPossuemNotas() {
        avaliacaoService.lancarNota(avaliacao1.getCodigo(), "P001", "A001", 8.5);
        assertFalse(turma.isFechada());

        avaliacaoService.fecharTurma(turma.getCodigo());

        assertTrue(turma.isFechada());
        // Garante que todas as avaliações dos alunos foram fechadas também
        assertTrue(avaliacaoService.buscarAvaliacao(turma.getCodigo(), "A001").isFechada());
    }

    @Test
    void deveRejeitarFechamentoDeTurmaJaFechada() {
        avaliacaoService.lancarNota(avaliacao1.getCodigo(), "P001", "A001", 8.5);
        avaliacaoService.fecharTurma(turma.getCodigo());

        assertThrows(
                IllegalStateException.class, () -> avaliacaoService.fecharTurma(turma.getCodigo()));
    }

    @Test
    void deveRejeitarFechamentoSeAlgumAlunoNaoPossuiNotas() {
        // Aluno 1 está matriculado mas não tem nenhuma nota lançada

        assertThrows(
                IllegalStateException.class, () -> avaliacaoService.fecharTurma(turma.getCodigo()));
    }

    @Test
    void deveBloquearLancamentoDeNotasAposFechamentoDaTurma() {
        avaliacaoService.lancarNota(avaliacao1.getCodigo(), "P001", "A001", 8.5);
        avaliacaoService.fecharTurma(turma.getCodigo());

        assertThrows(
                IllegalStateException.class,
                () -> avaliacaoService.lancarNota(avaliacao1.getCodigo(), "P001", "A001", 7.0));
    }

    @Test
    void deveBloquearEdicaoDeNotasAposFechamentoDaTurma() {
        avaliacaoService.lancarNota(avaliacao1.getCodigo(), "P001", "A001", 8.5);
        avaliacaoService.fecharTurma(turma.getCodigo());

        assertThrows(
                IllegalStateException.class,
                () -> avaliacaoService.alterarNota(avaliacao1.getCodigo(), "P001", "A001", 9.0));
    }

    // Fechar a turma consolida a situação final; ela não pode ficar EM_ANDAMENTO depois.
    @Test
    void fechamentoConsolidaSituacaoFinalComAFrequenciaInformada() {
        avaliacaoService.lancarNota(avaliacao1.getCodigo(), "P001", "A001", 8.5);
        avaliacaoService.registrarFrequencia(turma.getCodigo(), "A001", 90.0);

        avaliacaoService.fecharTurma(turma.getCodigo());

        Avaliacao avaliacao = avaliacaoService.buscarAvaliacao(turma.getCodigo(), "A001");
        assertEquals(SituacaoFinal.APROVADO, avaliacao.getSituacao());
    }

    // Sem frequência lançada, o fechamento assume 0% e reprova por falta (RN12) — nunca deixa
    // a avaliação EM_ANDAMENTO.
    @Test
    void fechamentoSemFrequenciaReprovaPorFalta() {
        avaliacaoService.lancarNota(avaliacao1.getCodigo(), "P001", "A001", 8.5);

        avaliacaoService.fecharTurma(turma.getCodigo());

        Avaliacao avaliacao = avaliacaoService.buscarAvaliacao(turma.getCodigo(), "A001");
        assertEquals(SituacaoFinal.REPROVADO_POR_FALTA, avaliacao.getSituacao());
    }
}

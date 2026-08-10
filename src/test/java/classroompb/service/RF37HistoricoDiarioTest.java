package classroompb.service;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.example.classroompb.model.*;
import org.example.classroompb.repository.*;
import org.example.classroompb.service.*;
import org.junit.jupiter.api.*;

/**
 * RF37 (task 2763): o histórico acadêmico continua consolidando por turma depois que nota e
 * frequência migraram para o diário.
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class RF37HistoricoDiarioTest {

    private AvaliacaoService avaliacaoService;
    private AvaliacaoDiarioService avaliacaoDiarioService;
    private DiarioService diarioService;
    private FrequenciaService frequenciaService;
    private TurmaService turmaService;
    private UsuarioService usuarioService;
    private DisciplinaService disciplinaService;
    private PeriodoLetivoService periodoLetivoService;

    private Turma turma;
    private Diario diarioTeorico;
    private Diario diarioPratico;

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

    static class FrequenciaRepositorioFake extends FrequenciaRepository {
        private final List<RegistroFrequencia> lista = new ArrayList<>();

        @Override
        public List<RegistroFrequencia> carregarTodos() {
            return new ArrayList<>(lista);
        }

        @Override
        public void salvarTodos(List<RegistroFrequencia> registros) {
            lista.clear();
            lista.addAll(registros);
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
        var usuarioRepo = new UsuarioRepositorioFake();
        var disciplinaRepo = new DisciplinaRepositorioFake();
        var periodoRepo = new PeriodoLetivoRepositorioFake();
        var turmaRepo = new TurmaRepositorioFake();
        var diarioRepo = new DiarioRepositorioFake();

        usuarioService = new UsuarioService(usuarioRepo);
        disciplinaService = new DisciplinaService(disciplinaRepo);
        periodoLetivoService = new PeriodoLetivoService(periodoRepo);
        turmaService = new TurmaService(turmaRepo, usuarioService, disciplinaService);
        diarioService = new DiarioService(diarioRepo, turmaService, usuarioService);
        turmaService.setDiarioService(diarioService);
        frequenciaService =
                new FrequenciaService(new FrequenciaRepositorioFake(), usuarioService, turmaService);
        avaliacaoDiarioService =
                new AvaliacaoDiarioService(new AvaliacaoDiarioRepositorioFake(), diarioService);
        avaliacaoService =
                new AvaliacaoService(
                        new AvaliacaoRepositorioFake(),
                        turmaService,
                        frequenciaService,
                        diarioService,
                        avaliacaoDiarioService);

        usuarioService.cadastrar("PROFESSOR", "Prof. Carlos", "P001", "carlos@example.com", "1234");
        usuarioService.cadastrar("PROFESSOR", "Prof. Ana", "P002", "ana@example.com", "1234");
        usuarioService.cadastrar("ALUNO", "João Silva", "A001", "joao@example.com", "1234");

        disciplinaService.cadastrar("CC101", "Programação I", 60, 4);
        periodoLetivoService.cadastrar("2026.1");

        PeriodoLetivo periodo = periodoLetivoService.buscarPorIdentificador("2026.1");
        turma = turmaService.ofertarTurma("CC101", periodo, 60, "08:00-12:00", "Auditório 1");
        turma.matricularAluno("A001");

        // A mesma turma com dois diários (RF45), cada um com seu professor.
        diarioTeorico =
                diarioService.cadastrarDiario(
                        turma.getCodigo(), "Teórica A", "P001", "24M12", "Sala 101", 30);
        diarioPratico =
                diarioService.cadastrarDiario(
                        turma.getCodigo(), "Prática B", "P002", "35M12", "Lab 01", 30);
    }

    @Test
    @Order(1)
    @DisplayName("RF37: nota lançada só pelo diário (RF48) aparece no histórico do aluno")
    void notaLancadaNoDiarioApareceNoHistorico() {
        avaliacaoDiarioService.lancarNota(diarioTeorico.getCodigo(), "A001", 1, 8.0);

        List<ItemHistoricoAcademico> historico =
                avaliacaoService.consultarHistoricoAcademico("A001");

        assertEquals(1, historico.size(), "O aluno deve ter uma entrada no histórico.");
        assertEquals("CC101", historico.get(0).codigoDisciplina());
        assertEquals(turma.getCodigo(), historico.get(0).codigoTurma());
        assertEquals(8.0, historico.get(0).media(), 0.001);
    }

    @Test
    @Order(2)
    @DisplayName("RF37: dois diários da mesma turma viram UMA linha só no histórico")
    void diariosDaMesmaTurmaViramUmaLinhaSo() {
        avaliacaoDiarioService.lancarNota(diarioTeorico.getCodigo(), "A001", 1, 8.0);
        avaliacaoDiarioService.lancarNota(diarioPratico.getCodigo(), "A001", 1, 6.0);

        List<ItemHistoricoAcademico> historico =
                avaliacaoService.consultarHistoricoAcademico("A001");

        assertEquals(
                1,
                historico.size(),
                "A turma é a unidade do histórico: dois diários não podem virar duas linhas.");
        assertEquals(2, historico.get(0).notas().size(), "As duas notas devem estar consolidadas.");
        assertEquals(7.0, historico.get(0).media(), 0.001, "Média das duas notas de peso igual.");
    }

    @Test
    @Order(3)
    @DisplayName("RF37: a média consolidada respeita o peso de cada avaliação (RF47)")
    void mediaConsolidadaRespeitaOPeso() {
        // Peso 1 para a primeira avaliação, peso 3 para a segunda.
        avaliacaoDiarioService.cadastrarAvaliacao(
                diarioTeorico.getCodigo(), "P001", "Prova 1", 1, 1.0, 10.0);
        avaliacaoDiarioService.cadastrarAvaliacao(
                diarioTeorico.getCodigo(), "P001", "Prova 2", 2, 3.0, 10.0);

        avaliacaoDiarioService.lancarNota(diarioTeorico.getCodigo(), "A001", 1, 4.0);
        avaliacaoDiarioService.lancarNota(diarioTeorico.getCodigo(), "A001", 2, 8.0);

        List<ItemHistoricoAcademico> historico =
                avaliacaoService.consultarHistoricoAcademico("A001");

        // (4*1 + 8*3) / 4 = 7.0, e não 6.0 da média simples.
        assertEquals(7.0, historico.get(0).media(), 0.001);
    }

    @Test
    @Order(4)
    @DisplayName("RF37: situação final sai da regra de RN08 a RN12 sobre o consolidado da turma")
    void situacaoFinalUsaAsMesmasRegras() {
        frequenciaService.registrarFrequencia(
                turma.getCodigo(), "A001", LocalDate.of(2026, 3, 2), true);
        frequenciaService.registrarFrequencia(
                turma.getCodigo(), "A001", LocalDate.of(2026, 3, 9), true);
        frequenciaService.registrarFrequencia(
                turma.getCodigo(), "A001", LocalDate.of(2026, 3, 16), true);
        frequenciaService.registrarFrequencia(
                turma.getCodigo(), "A001", LocalDate.of(2026, 3, 23), true);

        avaliacaoDiarioService.lancarNota(diarioTeorico.getCodigo(), "A001", 1, 9.0);

        ItemHistoricoAcademico item = avaliacaoService.consultarHistoricoAcademico("A001").get(0);

        assertEquals(100.0, item.frequencia(), 0.001);
        assertEquals(SituacaoFinal.APROVADO, item.situacao());
    }

    @Test
    @Order(5)
    @DisplayName("RF37: reprovação por falta continua prevalecendo sobre a nota (RN12)")
    void reprovacaoPorFaltaPrevaleceNoConsolidado() {
        frequenciaService.registrarFrequencia(
                turma.getCodigo(), "A001", LocalDate.of(2026, 3, 2), true);
        frequenciaService.registrarFrequencia(
                turma.getCodigo(), "A001", LocalDate.of(2026, 3, 9), false);
        frequenciaService.registrarFrequencia(
                turma.getCodigo(), "A001", LocalDate.of(2026, 3, 16), false);
        frequenciaService.registrarFrequencia(
                turma.getCodigo(), "A001", LocalDate.of(2026, 3, 23), false);

        avaliacaoDiarioService.lancarNota(diarioTeorico.getCodigo(), "A001", 1, 10.0);

        ItemHistoricoAcademico item = avaliacaoService.consultarHistoricoAcademico("A001").get(0);

        assertEquals(25.0, item.frequencia(), 0.001);
        assertEquals(SituacaoFinal.REPROVADO_POR_FALTA, item.situacao());
    }

    @Test
    @Order(6)
    @DisplayName("RF37: aluno sem nenhuma nota lançada não entra no histórico")
    void alunoSemNotaNaoEntraNoHistorico() {
        assertTrue(avaliacaoService.consultarHistoricoAcademico("A001").isEmpty());
    }

    @Test
    @Order(7)
    @DisplayName("RF37: nota de um aluno não vaza para o histórico de outro")
    void notaDeUmAlunoNaoVazaParaOutro() {
        usuarioService.cadastrar("ALUNO", "Maria Santos", "A002", "maria@example.com", "1234");
        turma.matricularAluno("A002");

        avaliacaoDiarioService.lancarNota(diarioTeorico.getCodigo(), "A001", 1, 8.0);

        assertEquals(1, avaliacaoService.consultarHistoricoAcademico("A001").size());
        assertTrue(
                avaliacaoService.consultarHistoricoAcademico("A002").isEmpty(),
                "A002 não teve nota lançada, não pode aparecer no histórico.");
    }

    @Test
    @Order(8)
    @DisplayName("RF37: o coordenador vê o mesmo consolidado no histórico por curso (RF39)")
    void historicoPorCursoUsaOMesmoConsolidado() {
        avaliacaoDiarioService.lancarNota(diarioTeorico.getCodigo(), "A001", 1, 8.0);
        avaliacaoDiarioService.lancarNota(diarioPratico.getCodigo(), "A001", 1, 6.0);

        Aluno aluno = (Aluno) usuarioService.buscarPorMatricula("A001");
        List<HistoricoAlunoCurso> porCurso =
                avaliacaoService.consultarHistoricoPorCurso(List.of(aluno));

        assertEquals(1, porCurso.size());
        assertEquals(1, porCurso.get(0).itens().size(), "Uma linha por turma, não por diário.");
        assertEquals(7.0, porCurso.get(0).itens().get(0).media(), 0.001);
    }
}

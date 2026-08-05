package classroompb.service;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import org.example.classroompb.exception.AcessoNegadoException;
import org.example.classroompb.model.*;
import org.example.classroompb.repository.AvaliacaoDiarioRepository;
import org.example.classroompb.repository.DiarioRepository;
import org.example.classroompb.repository.DisciplinaRepository;
import org.example.classroompb.repository.PeriodoLetivoRepository;
import org.example.classroompb.repository.TurmaRepository;
import org.example.classroompb.repository.UsuarioRepository;
import org.example.classroompb.service.AvaliacaoDiarioService;
import org.example.classroompb.service.DiarioService;
import org.example.classroompb.service.DisciplinaService;
import org.example.classroompb.service.PeriodoLetivoService;
import org.example.classroompb.service.TurmaService;
import org.example.classroompb.service.UsuarioService;
import org.junit.jupiter.api.*;

/** RF47: o professor cadastra avaliações diretamente no diário. */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class RF47AvaliacoesDiarioTest {

    private AvaliacaoDiarioService avaliacaoDiarioService;
    private DiarioService diarioService;
    private TurmaService turmaService;
    private UsuarioService usuarioService;
    private DisciplinaService disciplinaService;
    private PeriodoLetivoService periodoLetivoService;

    private Diario diario;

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
        var avaliacaoRepo = new AvaliacaoDiarioRepositorioFake();

        usuarioService = new UsuarioService(usuarioRepo);
        disciplinaService = new DisciplinaService(disciplinaRepo);
        periodoLetivoService = new PeriodoLetivoService(periodoRepo);
        turmaService = new TurmaService(turmaRepo, usuarioService, disciplinaService);
        diarioService = new DiarioService(diarioRepo, turmaService, usuarioService);
        turmaService.setDiarioService(diarioService);
        avaliacaoDiarioService = new AvaliacaoDiarioService(avaliacaoRepo, diarioService);

        usuarioService.cadastrar("PROFESSOR", "Prof. Carlos", "P001", "carlos@example.com", "1234");
        usuarioService.cadastrar("PROFESSOR", "Prof. Ana", "P002", "ana@example.com", "1234");

        disciplinaService.cadastrar("CC101", "Programação I", 60, 4);
        periodoLetivoService.cadastrar("2024.1");

        PeriodoLetivo periodo = periodoLetivoService.buscarPorIdentificador("2024.1");
        Turma turma = turmaService.ofertarTurma("CC101", periodo, 60, "08:00-12:00", "Auditório 1");
        diario =
                diarioService.cadastrarDiario(
                        turma.getCodigo(),
                        "Turma Teórica A",
                        "P001",
                        "08:00-10:00",
                        "Sala 101",
                        30);
    }

    @Test
    @Order(1)
    @DisplayName(
            "RF47: professor responsável cadastra avaliação com descrição, etapa, peso e nota máxima")
    void deveCadastrarAvaliacaoNoDiario() {
        AvaliacaoDiario prova =
                avaliacaoDiarioService.cadastrarAvaliacao(
                        diario.getCodigo(), "P001", "Prova 1", 1, 4.0, 10.0);

        assertNotNull(prova);
        assertNotNull(prova.getCodigo());
        assertEquals(diario.getCodigo(), prova.getCodigoDiario());
        assertEquals("Prova 1", prova.getDescricao());
        assertEquals(1, prova.getEtapa());
        assertEquals(4.0, prova.getPeso());
        assertEquals(10.0, prova.getNotaMaxima());
    }

    @Test
    @Order(2)
    @DisplayName("RF47: o diário lista as avaliações cadastradas, ordenadas por etapa")
    void deveListarAvaliacoesDoDiarioOrdenadasPorEtapa() {
        avaliacaoDiarioService.cadastrarAvaliacao(
                diario.getCodigo(), "P001", "Prova 2", 2, 6.0, 10.0);
        avaliacaoDiarioService.cadastrarAvaliacao(
                diario.getCodigo(), "P001", "Prova 1", 1, 4.0, 10.0);

        List<AvaliacaoDiario> lista = avaliacaoDiarioService.listarPorDiario(diario.getCodigo());

        assertEquals(2, lista.size());
        assertEquals("Prova 1", lista.get(0).getDescricao());
        assertEquals("Prova 2", lista.get(1).getDescricao());
    }

    @Test
    @Order(3)
    @DisplayName("RF47: só o professor responsável pelo diário pode cadastrar avaliação")
    void deveImpedirCadastroPorProfessorQueNaoEhResponsavel() {
        AcessoNegadoException erro =
                assertThrows(
                        AcessoNegadoException.class,
                        () ->
                                avaliacaoDiarioService.cadastrarAvaliacao(
                                        diario.getCodigo(), "P002", "Prova 1", 1, 4.0, 10.0));

        assertTrue(erro.getMessage().contains("professor responsável"));
        assertTrue(avaliacaoDiarioService.listarPorDiario(diario.getCodigo()).isEmpty());
    }

    @Test
    @Order(4)
    @DisplayName("RF47: recusa peso, nota máxima e etapa fora do válido, e descrição vazia")
    void deveValidarOsCamposDaAvaliacao() {
        String cod = diario.getCodigo();

        assertThrows(
                IllegalArgumentException.class,
                () -> avaliacaoDiarioService.cadastrarAvaliacao(cod, "P001", "  ", 1, 4.0, 10.0),
                "descrição em branco");

        assertThrows(
                IllegalArgumentException.class,
                () -> avaliacaoDiarioService.cadastrarAvaliacao(cod, "P001", "Prova", 0, 4.0, 10.0),
                "etapa zero");

        assertThrows(
                IllegalArgumentException.class,
                () -> avaliacaoDiarioService.cadastrarAvaliacao(cod, "P001", "Prova", 1, 0.0, 10.0),
                "peso zero");

        assertThrows(
                IllegalArgumentException.class,
                () -> avaliacaoDiarioService.cadastrarAvaliacao(cod, "P001", "Prova", 1, 4.0, 0.0),
                "nota máxima zero");
    }

    @Test
    @Order(5)
    @DisplayName("RF47: recusa avaliação em diário inexistente")
    void deveRecusarDiarioInexistente() {
        IllegalArgumentException erro =
                assertThrows(
                        IllegalArgumentException.class,
                        () ->
                                avaliacaoDiarioService.cadastrarAvaliacao(
                                        "DIARIO-QUE-NAO-EXISTE", "P001", "Prova 1", 1, 4.0, 10.0));

        assertTrue(erro.getMessage().contains("não encontrado"));
    }

    @Test
    @Order(6)
    @DisplayName("RF47: recusa duas avaliações com a mesma descrição na mesma etapa do diário")
    void deveRecusarDescricaoDuplicadaNaMesmaEtapa() {
        avaliacaoDiarioService.cadastrarAvaliacao(
                diario.getCodigo(), "P001", "Prova 1", 1, 4.0, 10.0);

        assertThrows(
                IllegalArgumentException.class,
                () ->
                        avaliacaoDiarioService.cadastrarAvaliacao(
                                diario.getCodigo(), "P001", "prova 1", 1, 5.0, 10.0));

        // a mesma descrição em outra etapa é permitida
        assertNotNull(
                avaliacaoDiarioService.cadastrarAvaliacao(
                        diario.getCodigo(), "P001", "Prova 1", 2, 5.0, 10.0));
    }

    @Test
    @Order(7)
    @DisplayName("RF47: professor altera uma avaliação enquanto o diário está aberto")
    void deveAlterarAvaliacao() {
        AvaliacaoDiario prova =
                avaliacaoDiarioService.cadastrarAvaliacao(
                        diario.getCodigo(), "P001", "Prova 1", 1, 4.0, 10.0);

        avaliacaoDiarioService.alterarAvaliacao(
                prova.getCodigo(), "P001", "Prova 1 (reaplicada)", 1, 5.0, 8.0);

        AvaliacaoDiario alterada = avaliacaoDiarioService.buscarPorCodigo(prova.getCodigo());
        assertEquals("Prova 1 (reaplicada)", alterada.getDescricao());
        assertEquals(5.0, alterada.getPeso());
        assertEquals(8.0, alterada.getNotaMaxima());
    }

    @Test
    @Order(8)
    @DisplayName("RF47: professor remove uma avaliação do diário")
    void deveRemoverAvaliacao() {
        AvaliacaoDiario prova =
                avaliacaoDiarioService.cadastrarAvaliacao(
                        diario.getCodigo(), "P001", "Prova 1", 1, 4.0, 10.0);

        avaliacaoDiarioService.removerAvaliacao(prova.getCodigo(), "P001");

        assertTrue(avaliacaoDiarioService.listarPorDiario(diario.getCodigo()).isEmpty());
        assertNull(avaliacaoDiarioService.buscarPorCodigo(prova.getCodigo()));
    }

    @Test
    @Order(9)
    @DisplayName("RF47/RF49: diário encerrado bloqueia cadastrar, alterar e remover avaliação")
    void deveBloquearAlteracoesEmDiarioEncerrado() {
        AvaliacaoDiario prova =
                avaliacaoDiarioService.cadastrarAvaliacao(
                        diario.getCodigo(), "P001", "Prova 1", 1, 4.0, 10.0);

        diario.setSituacao(SituacaoDiario.ENCERRADO);

        assertThrows(
                IllegalArgumentException.class,
                () ->
                        avaliacaoDiarioService.cadastrarAvaliacao(
                                diario.getCodigo(), "P001", "Prova 2", 2, 6.0, 10.0));

        assertThrows(
                IllegalArgumentException.class,
                () ->
                        avaliacaoDiarioService.alterarAvaliacao(
                                prova.getCodigo(), "P001", "Prova 1", 1, 9.0, 10.0));

        assertThrows(
                IllegalArgumentException.class,
                () -> avaliacaoDiarioService.removerAvaliacao(prova.getCodigo(), "P001"));
    }

    @Test
    @Order(10)
    @DisplayName("RF47: soma dos pesos e presença de avaliações servem de apoio ao RF48 e ao RF49")
    void deveSomarPesosEInformarSeDiarioTemAvaliacoes() {
        assertFalse(avaliacaoDiarioService.possuiAvaliacoes(diario.getCodigo()));
        assertEquals(0.0, avaliacaoDiarioService.somaDosPesos(diario.getCodigo()));

        avaliacaoDiarioService.cadastrarAvaliacao(
                diario.getCodigo(), "P001", "Prova 1", 1, 4.0, 10.0);
        avaliacaoDiarioService.cadastrarAvaliacao(
                diario.getCodigo(), "P001", "Prova 2", 2, 6.0, 10.0);

        assertTrue(avaliacaoDiarioService.possuiAvaliacoes(diario.getCodigo()));
        assertEquals(10.0, avaliacaoDiarioService.somaDosPesos(diario.getCodigo()));
    }

    @Test
    @Order(11)
    @DisplayName("RF47: avaliações de um diário não vazam para outro diário da mesma turma")
    void naoDeveMisturarAvaliacoesDeDiariosDiferentes() {
        Diario outro =
                diarioService.cadastrarDiario(
                        diario.getCodigoTurma(),
                        "Turma Prática B",
                        "P002",
                        "10:00-12:00",
                        "Lab 01",
                        30);

        avaliacaoDiarioService.cadastrarAvaliacao(
                diario.getCodigo(), "P001", "Prova 1", 1, 4.0, 10.0);
        avaliacaoDiarioService.cadastrarAvaliacao(
                outro.getCodigo(), "P002", "Trabalho", 1, 10.0, 10.0);

        assertEquals(1, avaliacaoDiarioService.listarPorDiario(diario.getCodigo()).size());
        assertEquals(1, avaliacaoDiarioService.listarPorDiario(outro.getCodigo()).size());
        assertEquals(
                "Trabalho",
                avaliacaoDiarioService.listarPorDiario(outro.getCodigo()).get(0).getDescricao());
    }

    @Test
    @Order(12)
    @DisplayName("RF47: a nota máxima da avaliação define o que o RF48 pode aceitar")
    void notaValidaRespeitaNotaMaxima() {
        AvaliacaoDiario prova =
                avaliacaoDiarioService.cadastrarAvaliacao(
                        diario.getCodigo(), "P001", "Prova 1", 1, 4.0, 8.0);

        assertTrue(prova.notaValida(0.0));
        assertTrue(prova.notaValida(8.0));
        assertFalse(prova.notaValida(8.1));
        assertFalse(prova.notaValida(-0.1));
    }

    @Test
    @Order(13)
    @DisplayName("RF47: listar por etapa devolve só as avaliações daquela etapa")
    void deveListarPorEtapa() {
        avaliacaoDiarioService.cadastrarAvaliacao(
                diario.getCodigo(), "P001", "Prova 1", 1, 4.0, 10.0);
        avaliacaoDiarioService.cadastrarAvaliacao(
                diario.getCodigo(), "P001", "Trabalho 1", 1, 2.0, 10.0);
        avaliacaoDiarioService.cadastrarAvaliacao(
                diario.getCodigo(), "P001", "Prova 2", 2, 4.0, 10.0);

        assertEquals(2, avaliacaoDiarioService.listarPorEtapa(diario.getCodigo(), 1).size());
        assertEquals(1, avaliacaoDiarioService.listarPorEtapa(diario.getCodigo(), 2).size());
        assertEquals(0, avaliacaoDiarioService.listarPorEtapa(diario.getCodigo(), 3).size());
    }
}

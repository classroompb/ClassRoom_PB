package classroompb.service;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import org.example.classroompb.model.*;
import org.example.classroompb.repository.*;
import org.example.classroompb.service.*;
import org.junit.jupiter.api.*;

/** RF48: Lançamento de notas por avaliação dentro do diário. */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class RF48LancarNotasDiarioTest {

    private AvaliacaoDiarioService avaliacaoDiarioService;
    private DiarioService diarioService;
    private TurmaService turmaService;
    private UsuarioService usuarioService;
    private DisciplinaService disciplinaService;
    private PeriodoLetivoService periodoLetivoService;

    private Diario diario;
    private Turma turma;
    private Aluno aluno;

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

        public int getQuantidadeSalva() {
            return lista.size();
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

    private AvaliacaoDiarioRepositorioFake avaliacaoRepo;

    @BeforeEach
    void setUp() {
        var usuarioRepo = new UsuarioRepositorioFake();
        var disciplinaRepo = new DisciplinaRepositorioFake();
        var periodoRepo = new PeriodoLetivoRepositorioFake();
        var turmaRepo = new TurmaRepositorioFake();
        var diarioRepo = new DiarioRepositorioFake();
        avaliacaoRepo = new AvaliacaoDiarioRepositorioFake();

        usuarioService = new UsuarioService(usuarioRepo);
        disciplinaService = new DisciplinaService(disciplinaRepo);
        periodoLetivoService = new PeriodoLetivoService(periodoRepo);
        turmaService = new TurmaService(turmaRepo, usuarioService, disciplinaService);
        diarioService = new DiarioService(diarioRepo, turmaService, usuarioService);
        turmaService.setDiarioService(diarioService);
        avaliacaoDiarioService = new AvaliacaoDiarioService(avaliacaoRepo, diarioService);

        usuarioService.cadastrar("PROFESSOR", "Prof. Carlos", "P001", "carlos@example.com", "1234");
        aluno = (Aluno) usuarioService.cadastrar("ALUNO", "João Silva", "A001", "joao@example.com", "1234");

        disciplinaService.cadastrar("CC101", "Programação I", 60, 4);
        periodoLetivoService.cadastrar("2024.1");

        PeriodoLetivo periodo = periodoLetivoService.buscarPorIdentificador("2024.1");
        turma = turmaService.ofertarTurma("CC101", periodo, 60, "08:00-12:00", "Auditório 1");
        turma.matricularAluno(aluno.getMatricula());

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
    @DisplayName("Test 1 (Caminho Feliz): Lançar uma nota válida e verificar armazenamento correto na etapa")
    void deveLancarNotaValidaComSucesso() {
        // Lança nota 8.5 para o aluno A001 na etapa 1 do diário
        AvaliacaoDiario avaliacao = avaliacaoDiarioService.lancarNota(diario.getCodigo(), "A001", 1, 8.5);

        assertNotNull(avaliacao);
        assertEquals(diario.getCodigo(), avaliacao.getCodigoDiario());
        assertEquals(1, avaliacao.getEtapa());
        assertEquals(8.5, avaliacao.getNotaAluno("A001"));
        assertEquals(8.5, avaliacaoDiarioService.buscarNota(diario.getCodigo(), "A001", 1));
    }

    @Test
    @Order(2)
    @DisplayName("Test 2 (Boundary Value): Tentar lançar nota inválida (< 0.0 ou > 10.0) e garantir IllegalArgumentException")
    void deveLancarExcecaoParaNotaInvalida() {
        // Nota negativa (-1.0)
        assertThrows(
                IllegalArgumentException.class,
                () -> avaliacaoDiarioService.lancarNota(diario.getCodigo(), "A001", 1, -1.0),
                "Nota abaixo de 0.0 deve ser recusada");

        // Nota acima de 10.0 (10.1)
        assertThrows(
                IllegalArgumentException.class,
                () -> avaliacaoDiarioService.lancarNota(diario.getCodigo(), "A001", 1, 10.1),
                "Nota acima de 10.0 deve ser recusada");

        // Garante que nenhuma alteração foi persistida para valores inválidos
        assertNull(avaliacaoDiarioService.buscarNota(diario.getCodigo(), "A001", 1));
    }

    @Test
    @Order(3)
    @DisplayName("Test 3 (Segurança): Tentar lançar nota em diário encerrado e garantir bloqueio via assertThrows")
    void deveBloquearLancamentoEmDiarioEncerrado() {
        // Encerra o diário
        diario.setSituacao(SituacaoDiario.ENCERRADO);

        IllegalArgumentException erro = assertThrows(
                IllegalArgumentException.class,
                () -> avaliacaoDiarioService.lancarNota(diario.getCodigo(), "A001", 1, 8.5));

        assertTrue(erro.getMessage().toLowerCase().contains("fechado") || erro.getMessage().toLowerCase().contains("encerrado"));
        assertNull(avaliacaoDiarioService.buscarNota(diario.getCodigo(), "A001", 1));
    }

    @Test
    @Order(4)
    @DisplayName("Test Extra: Deve impedir lançamento para aluno não pertencente à turma vinculada ao diário")
    void deveImpedirLancamentoParaAlunoNaoMatriculadoNaTurma() {
        usuarioService.cadastrar("ALUNO", "Maria Santos", "A999", "maria@example.com", "1234");

        assertThrows(
                IllegalArgumentException.class,
                () -> avaliacaoDiarioService.lancarNota(diario.getCodigo(), "A999", 1, 9.0));
    }

    @Test
    @Order(5)
    @DisplayName("Test Extra: Deve impedir lançamento em diário inexistente")
    void deveImpedirLancamentoEmDiarioInexistente() {
        assertThrows(
                IllegalArgumentException.class,
                () -> avaliacaoDiarioService.lancarNota("DIARIO_INEXISTENTE", "A001", 1, 7.0));
    }
}

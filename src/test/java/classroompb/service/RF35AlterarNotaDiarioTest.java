package classroompb.service;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import org.example.classroompb.exception.AcessoNegadoException;
import org.example.classroompb.model.*;
import org.example.classroompb.repository.*;
import org.example.classroompb.service.*;
import org.junit.jupiter.api.*;

/** RF35: professor altera uma nota já lançada, enquanto o diário estiver aberto. */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class RF35AlterarNotaDiarioTest {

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
        aluno = (Aluno) usuarioService.cadastrar("ALUNO", "João Silva", "A001", "joao@example.com", "1234");

        disciplinaService.cadastrar("CC101", "Programação I", 60, 4);
        periodoLetivoService.cadastrar("2024.1");

        PeriodoLetivo periodo = periodoLetivoService.buscarPorIdentificador("2024.1");
        turma = turmaService.ofertarTurma("CC101", periodo, 60, "08:00-12:00", "Auditório 1");
        turma.matricularAluno(aluno.getMatricula());

        diario =
                diarioService.cadastrarDiario(
                        turma.getCodigo(), "Turma Teórica A", "P001", "08:00-10:00", "Sala 101", 30);

        avaliacaoDiarioService.lancarNota(diario.getCodigo(), "A001", 1, 6.0);
    }

    @Test
    @Order(1)
    @DisplayName("Test 1 (Caminho Feliz): Professor responsável altera nota já lançada, diário ativo")
    void deveAlterarNotaComSucesso() {
        AvaliacaoDiario avaliacao =
                avaliacaoDiarioService.alterarNota(diario.getCodigo(), "P001", "A001", 1, 8.5);

        assertNotNull(avaliacao);
        assertEquals(8.5, avaliacao.getNotaAluno("A001"));
        assertEquals(8.5, avaliacaoDiarioService.buscarNota(diario.getCodigo(), "A001", 1));
    }

    @Test
    @Order(2)
    @DisplayName("Test 2 (Segurança): Bloqueia alteração de nota em diário encerrado")
    void deveBloquearAlteracaoEmDiarioEncerrado() {
        diario.setSituacao(SituacaoDiario.ENCERRADO);

        IllegalArgumentException erro =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> avaliacaoDiarioService.alterarNota(diario.getCodigo(), "P001", "A001", 1, 9.0));

        assertTrue(erro.getMessage().toLowerCase().contains("ativo"));
        assertEquals(6.0, avaliacaoDiarioService.buscarNota(diario.getCodigo(), "A001", 1));
    }

    @Test
    @Order(3)
    @DisplayName("Test 3 (Autorização): Só o professor responsável pelo diário pode alterar a nota")
    void deveImpedirAlteracaoPorProfessorNaoResponsavel() {
        assertThrows(
                AcessoNegadoException.class,
                () -> avaliacaoDiarioService.alterarNota(diario.getCodigo(), "P002", "A001", 1, 9.0));

        assertEquals(6.0, avaliacaoDiarioService.buscarNota(diario.getCodigo(), "A001", 1));
    }

    @Test
    @Order(4)
    @DisplayName("Test 4 (Boundary Value): Recusa nova nota fora de 0.0 a 10.0")
    void deveRecusarNotaForaDoLimite() {
        assertThrows(
                IllegalArgumentException.class,
                () -> avaliacaoDiarioService.alterarNota(diario.getCodigo(), "P001", "A001", 1, -0.5));
        assertThrows(
                IllegalArgumentException.class,
                () -> avaliacaoDiarioService.alterarNota(diario.getCodigo(), "P001", "A001", 1, 10.1));

        assertEquals(6.0, avaliacaoDiarioService.buscarNota(diario.getCodigo(), "A001", 1));
    }

    @Test
    @Order(5)
    @DisplayName("Test Extra: Recusa alterar nota de aluno que ainda não tem nota lançada nesta etapa")
    void deveRecusarAlteracaoSemNotaLancada() {
        usuarioService.cadastrar("ALUNO", "Maria Santos", "A002", "maria@example.com", "1234");
        turma.matricularAluno("A002");

        assertThrows(
                IllegalArgumentException.class,
                () -> avaliacaoDiarioService.alterarNota(diario.getCodigo(), "P001", "A002", 1, 7.0));
    }

    @Test
    @Order(6)
    @DisplayName("Test Extra: Recusa alterar nota em etapa sem avaliação cadastrada")
    void deveRecusarAlteracaoEmEtapaInexistente() {
        assertThrows(
                IllegalArgumentException.class,
                () -> avaliacaoDiarioService.alterarNota(diario.getCodigo(), "P001", "A001", 2, 7.0));
    }

    @Test
    @Order(7)
    @DisplayName("Test Extra: Recusa alterar nota em diário inexistente")
    void deveRecusarAlteracaoEmDiarioInexistente() {
        assertThrows(
                IllegalArgumentException.class,
                () -> avaliacaoDiarioService.alterarNota("DIARIO_INEXISTENTE", "P001", "A001", 1, 7.0));
    }
}

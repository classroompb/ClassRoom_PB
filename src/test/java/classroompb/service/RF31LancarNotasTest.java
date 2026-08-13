package classroompb.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.example.classroompb.exception.AcessoNegadoException;
import org.example.classroompb.model.Avaliacao;
import org.example.classroompb.model.AvaliacaoDiario;
import org.example.classroompb.model.Diario;
import org.example.classroompb.model.Disciplina;
import org.example.classroompb.model.PeriodoLetivo;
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

/** RF31/RF48 — o professor lança as notas dos alunos por avaliação dentro do diário. */
class RF31LancarNotasTest {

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
        usuarioService.cadastrar("PROFESSOR", "Prof. Bruno", "P002", "bruno@example.com", "1234");
        usuarioService.cadastrar("ALUNO", "Aluno 1", "A001", "aluno1@example.com", "1234");
        usuarioService.cadastrar("ALUNO", "Aluno 2", "A002", "aluno2@example.com", "1234");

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

    /** Cadastra uma segunda avaliação (mesmo peso e nota máxima) para testes com várias notas. */
    private AvaliacaoDiario cadastrarSegundaAvaliacao() {
        Diario diario = diarioService.listarDiariosPorTurma(turma.getCodigo()).get(0);
        return avaliacaoDiarioService.cadastrarAvaliacao(
                diario.getCodigo(), "P001", "Avaliação 2", 1, 1.0, 10.0);
    }

    @Test
    void deveRejeitarLancamentoPorProfessorQueNaoEResponsavelPeloDiario() {
        assertThrows(
                AcessoNegadoException.class,
                () -> avaliacaoService.lancarNota(avaliacao1.getCodigo(), "P002", "A001", 8.0));
    }

    @Test
    void deveRejeitarAlteracaoPorProfessorQueNaoEResponsavelPeloDiario() {
        avaliacaoService.lancarNota(avaliacao1.getCodigo(), "P001", "A001", 8.0);

        assertThrows(
                AcessoNegadoException.class,
                () -> avaliacaoService.alterarNota(avaliacao1.getCodigo(), "P002", "A001", 9.0));
    }

    @Test
    void deveLancarNotaParaAlunoMatriculado() {
        avaliacaoService.lancarNota(avaliacao1.getCodigo(), "P001", "A001", 8.5);

        Avaliacao avaliacao = avaliacaoService.buscarAvaliacao(turma.getCodigo(), "A001");
        assertEquals(1, avaliacao.getNotas().size());
        assertEquals(8.5, avaliacao.getNotas().get(0), 0.001);
    }

    @Test
    void deveLancarVariasNotasParaOMesmoAluno() {
        AvaliacaoDiario avaliacao2 = cadastrarSegundaAvaliacao();

        avaliacaoService.lancarNota(avaliacao1.getCodigo(), "P001", "A001", 7.0);
        avaliacaoService.lancarNota(avaliacao2.getCodigo(), "P001", "A001", 9.0);

        Avaliacao avaliacao = avaliacaoService.buscarAvaliacao(turma.getCodigo(), "A001");
        assertEquals(2, avaliacao.getNotas().size());
    }

    @Test
    void devePersistirNotaEntreInstanciasDoServico() {
        var repo = new AvaliacaoRepositorioFake();
        var servico =
                new AvaliacaoService(repo, turmaService, diarioService, avaliacaoDiarioService);
        servico.lancarNota(avaliacao1.getCodigo(), "P001", "A001", 6.0);

        var outroServico =
                new AvaliacaoService(repo, turmaService, diarioService, avaliacaoDiarioService);
        assertEquals(6.0, outroServico.calcularMedia(turma.getCodigo(), "A001"), 0.001);
    }

    @Test
    void deveRejeitarNotaAbaixoDeZero() {
        assertThrows(
                IllegalArgumentException.class,
                () -> avaliacaoService.lancarNota(avaliacao1.getCodigo(), "P001", "A001", -1.0));
    }

    @Test
    void deveRejeitarNotaAcimaDaNotaMaximaDaAvaliacao() {
        assertThrows(
                IllegalArgumentException.class,
                () -> avaliacaoService.lancarNota(avaliacao1.getCodigo(), "P001", "A001", 10.5));
    }

    @Test
    void deveRejeitarLancamentoParaAlunoNaoMatriculado() {
        assertThrows(
                IllegalArgumentException.class,
                () -> avaliacaoService.lancarNota(avaliacao1.getCodigo(), "P001", "A002", 8.0));
    }

    @Test
    void deveRejeitarLancamentoEmAvaliacaoInexistente() {
        assertThrows(
                IllegalArgumentException.class,
                () -> avaliacaoService.lancarNota("AVAL-XPTO", "P001", "A001", 8.0));
    }

    @Test
    void deveRejeitarSegundoLancamentoNaMesmaAvaliacao() {
        avaliacaoService.lancarNota(avaliacao1.getCodigo(), "P001", "A001", 8.0);

        assertThrows(
                IllegalArgumentException.class,
                () -> avaliacaoService.lancarNota(avaliacao1.getCodigo(), "P001", "A001", 5.0));
    }

    @Test
    void deveRejeitarLancamentoAposFechamentoDoBoletimDoAluno() {
        avaliacaoService.lancarNota(avaliacao1.getCodigo(), "P001", "A001", 8.0);
        avaliacaoService.buscarAvaliacao(turma.getCodigo(), "A001").fechar();

        AvaliacaoDiario avaliacao2 = cadastrarSegundaAvaliacao();
        assertThrows(
                IllegalArgumentException.class,
                () -> avaliacaoService.lancarNota(avaliacao2.getCodigo(), "P001", "A001", 5.0));
    }

    @Test
    void deveIsolarNotasPorAluno() {
        turmaService.solicitarMatricula(turma.getCodigo(), "A002");
        avaliacaoService.lancarNota(avaliacao1.getCodigo(), "P001", "A001", 8.0);
        avaliacaoService.lancarNota(avaliacao1.getCodigo(), "P001", "A002", 4.0);

        assertEquals(8.0, avaliacaoService.calcularMedia(turma.getCodigo(), "A001"), 0.001);
        assertEquals(4.0, avaliacaoService.calcularMedia(turma.getCodigo(), "A002"), 0.001);
        assertTrue(avaliacaoService.listarPorTurma(turma.getCodigo()).size() == 2);
    }
}

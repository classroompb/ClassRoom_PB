package classroompb.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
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

/**
 * RF32 — o sistema calcula automaticamente a média final do aluno.
 *
 * <p>RF48: a média passou a ser ponderada pelos pesos das avaliações do diário. Neste teste todas
 * as avaliações usadas têm peso 1.0 e nota máxima 10.0, então a média ponderada coincide com a
 * média aritmética simples usada antes da migração — o que preserva os valores esperados originais.
 */
class RF32CalculoMediaTest {

    private AvaliacaoService avaliacaoService;
    private TurmaService turmaService;
    private DiarioService diarioService;
    private AvaliacaoDiarioService avaliacaoDiarioService;
    private Turma turma;
    private int contadorAvaliacoes;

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

        diarioService.cadastrarDiario(
                turma.getCodigo(),
                "Diário " + turma.getCodigo(),
                "P001",
                "08:00-10:00",
                "Sala A1",
                60);
        contadorAvaliacoes = 0;
    }

    /** Cadastra mais uma avaliação (peso 1.0, nota máxima 10.0) no diário da turma. */
    private AvaliacaoDiario novaAvaliacao() {
        Diario diario = diarioService.listarDiariosPorTurma(turma.getCodigo()).get(0);
        contadorAvaliacoes++;
        return avaliacaoDiarioService.cadastrarAvaliacao(
                diario.getCodigo(), "P001", "Avaliação " + contadorAvaliacoes, 1, 1.0, 10.0);
    }

    @Test
    void deveCalcularMediaDeUmaNota() {
        avaliacaoService.lancarNota(novaAvaliacao().getCodigo(), "P001", "A001", 8.0);
        assertEquals(8.0, avaliacaoService.calcularMedia(turma.getCodigo(), "A001"), 0.001);
    }

    @Test
    void deveCalcularMediaAritmeticaDeVariasNotas() {
        avaliacaoService.lancarNota(novaAvaliacao().getCodigo(), "P001", "A001", 6.0);
        avaliacaoService.lancarNota(novaAvaliacao().getCodigo(), "P001", "A001", 9.0);
        avaliacaoService.lancarNota(novaAvaliacao().getCodigo(), "P001", "A001", 7.5);
        // pesos iguais (1.0) -> (6.0 + 9.0 + 7.5) / 3 = 7.5
        assertEquals(7.5, avaliacaoService.calcularMedia(turma.getCodigo(), "A001"), 0.001);
    }

    @Test
    void deveLidarComMediaNaoInteira() {
        avaliacaoService.lancarNota(novaAvaliacao().getCodigo(), "P001", "A001", 7.0);
        avaliacaoService.lancarNota(novaAvaliacao().getCodigo(), "P001", "A001", 8.0);
        // (7.0 + 8.0) / 2 = 7.5
        assertEquals(7.5, avaliacaoService.calcularMedia(turma.getCodigo(), "A001"), 0.001);
    }

    @Test
    void deveReprovarNaMediaComNotasBaixas() {
        avaliacaoService.lancarNota(novaAvaliacao().getCodigo(), "P001", "A001", 2.0);
        avaliacaoService.lancarNota(novaAvaliacao().getCodigo(), "P001", "A001", 3.0);
        assertEquals(2.5, avaliacaoService.calcularMedia(turma.getCodigo(), "A001"), 0.001);
    }

    @Test
    void deveCalcularMediaPonderadaComPesosDiferentes() {
        AvaliacaoDiario prova = novaAvaliacao(); // peso 1.0, nota máxima 10.0
        Diario diario = diarioService.listarDiariosPorTurma(turma.getCodigo()).get(0);
        AvaliacaoDiario trabalho =
                avaliacaoDiarioService.cadastrarAvaliacao(
                        diario.getCodigo(), "P001", "Trabalho com peso maior", 1, 3.0, 10.0);

        avaliacaoService.lancarNota(prova.getCodigo(), "P001", "A001", 4.0);
        avaliacaoService.lancarNota(trabalho.getCodigo(), "P001", "A001", 8.0);

        // (4.0*1.0 + 8.0*3.0) / (1.0 + 3.0) = 28.0 / 4.0 = 7.0
        assertEquals(7.0, avaliacaoService.calcularMedia(turma.getCodigo(), "A001"), 0.001);
    }

    @Test
    void deveNormalizarNotasComNotaMaximaDiferenteDeDez() {
        Diario diario = diarioService.listarDiariosPorTurma(turma.getCodigo()).get(0);
        AvaliacaoDiario provaDeCem =
                avaliacaoDiarioService.cadastrarAvaliacao(
                        diario.getCodigo(), "P001", "Prova valendo 100", 1, 1.0, 100.0);

        avaliacaoService.lancarNota(provaDeCem.getCodigo(), "P001", "A001", 80.0);

        // 80/100 * 10 = 8.0
        assertEquals(8.0, avaliacaoService.calcularMedia(turma.getCodigo(), "A001"), 0.001);
    }

    @Test
    void deveRejeitarMediaSemAvaliacao() {
        assertThrows(
                IllegalArgumentException.class,
                () -> avaliacaoService.calcularMedia(turma.getCodigo(), "A001"));
    }
}

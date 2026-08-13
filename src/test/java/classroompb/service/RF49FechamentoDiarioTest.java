package classroompb.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.example.classroompb.model.Avaliacao;
import org.example.classroompb.model.AvaliacaoDiario;
import org.example.classroompb.model.Diario;
import org.example.classroompb.model.Disciplina;
import org.example.classroompb.model.PeriodoLetivo;
import org.example.classroompb.model.RegistroFrequencia;
import org.example.classroompb.model.SituacaoDiario;
import org.example.classroompb.model.Turma;
import org.example.classroompb.model.Usuario;
import org.example.classroompb.repository.AvaliacaoDiarioRepository;
import org.example.classroompb.repository.AvaliacaoRepository;
import org.example.classroompb.repository.DiarioRepository;
import org.example.classroompb.repository.DisciplinaRepository;
import org.example.classroompb.repository.FrequenciaRepository;
import org.example.classroompb.repository.PeriodoLetivoRepository;
import org.example.classroompb.repository.TurmaRepository;
import org.example.classroompb.repository.UsuarioRepository;
import org.example.classroompb.service.AvaliacaoDiarioService;
import org.example.classroompb.service.AvaliacaoService;
import org.example.classroompb.service.DiarioService;
import org.example.classroompb.service.DisciplinaService;
import org.example.classroompb.service.FrequenciaService;
import org.example.classroompb.service.PeriodoLetivoService;
import org.example.classroompb.service.TurmaService;
import org.example.classroompb.service.UsuarioService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** RF49 e RN21-RN23: fechamento e bloqueio integral do diário. */
class RF49FechamentoDiarioTest {

    private DiarioService diarioService;
    private FrequenciaService frequenciaService;
    private AvaliacaoDiarioService avaliacaoDiarioService;
    private AvaliacaoService avaliacaoService;
    private Diario diario;
    private AvaliacaoDiario prova;

    static class UsuarioRepoFake extends UsuarioRepository {
        private final List<Usuario> dados = new ArrayList<>();

        @Override
        public List<Usuario> carregarTodos() {
            return new ArrayList<>(dados);
        }

        @Override
        public void salvarTodos(List<Usuario> itens) {
            dados.clear();
            dados.addAll(itens);
        }
    }

    static class DisciplinaRepoFake extends DisciplinaRepository {
        private final List<Disciplina> dados = new ArrayList<>();

        @Override
        public List<Disciplina> carregarTodos() {
            return new ArrayList<>(dados);
        }

        @Override
        public void salvarTodos(List<Disciplina> itens) {
            dados.clear();
            dados.addAll(itens);
        }
    }

    static class PeriodoRepoFake extends PeriodoLetivoRepository {
        private final List<PeriodoLetivo> dados = new ArrayList<>();

        @Override
        public List<PeriodoLetivo> carregarTodos() {
            return new ArrayList<>(dados);
        }

        @Override
        public void salvarTodos(List<PeriodoLetivo> itens) {
            dados.clear();
            dados.addAll(itens);
        }
    }

    static class TurmaRepoFake extends TurmaRepository {
        private final List<Turma> dados = new ArrayList<>();

        @Override
        public List<Turma> carregarTodos() {
            return new ArrayList<>(dados);
        }

        @Override
        public void salvarTodos(List<Turma> itens) {
            dados.clear();
            dados.addAll(itens);
        }
    }

    static class DiarioRepoFake extends DiarioRepository {
        private final List<Diario> dados = new ArrayList<>();

        @Override
        public List<Diario> carregarTodos() {
            return new ArrayList<>(dados);
        }

        @Override
        public void salvarTodos(List<Diario> itens) {
            dados.clear();
            dados.addAll(itens);
        }
    }

    static class FrequenciaRepoFake extends FrequenciaRepository {
        private final List<RegistroFrequencia> dados = new ArrayList<>();

        @Override
        public List<RegistroFrequencia> carregarTodos() {
            return new ArrayList<>(dados);
        }

        @Override
        public void salvarTodos(List<RegistroFrequencia> itens) {
            dados.clear();
            dados.addAll(itens);
        }
    }

    static class AvaliacaoDiarioRepoFake extends AvaliacaoDiarioRepository {
        private final List<AvaliacaoDiario> dados = new ArrayList<>();

        @Override
        public List<AvaliacaoDiario> carregarTodos() {
            return new ArrayList<>(dados);
        }

        @Override
        public void salvarTodos(List<AvaliacaoDiario> itens) {
            dados.clear();
            dados.addAll(itens);
        }
    }

    static class AvaliacaoRepoFake extends AvaliacaoRepository {
        private final List<Avaliacao> dados = new ArrayList<>();

        @Override
        public List<Avaliacao> carregarTodos() {
            return new ArrayList<>(dados);
        }

        @Override
        public void salvarTodos(List<Avaliacao> itens) {
            dados.clear();
            dados.addAll(itens);
        }
    }

    @BeforeEach
    void setUp() {
        UsuarioService usuarioService = new UsuarioService(new UsuarioRepoFake());
        DisciplinaService disciplinaService = new DisciplinaService(new DisciplinaRepoFake());
        PeriodoLetivoService periodoService = new PeriodoLetivoService(new PeriodoRepoFake());
        TurmaService turmaService =
                new TurmaService(new TurmaRepoFake(), usuarioService, disciplinaService);
        diarioService = new DiarioService(new DiarioRepoFake(), turmaService, usuarioService);
        turmaService.setDiarioService(diarioService);
        frequenciaService =
                new FrequenciaService(
                        new FrequenciaRepoFake(), usuarioService, turmaService, diarioService);
        avaliacaoDiarioService =
                new AvaliacaoDiarioService(new AvaliacaoDiarioRepoFake(), diarioService);
        avaliacaoService =
                new AvaliacaoService(
                        new AvaliacaoRepoFake(),
                        turmaService,
                        diarioService,
                        avaliacaoDiarioService,
                        frequenciaService);
        diarioService.configurarFechamento(
                frequenciaService, avaliacaoDiarioService, avaliacaoService);

        usuarioService.cadastrar("PROFESSOR", "Prof.", "P001", "p@example.com", "1234");
        usuarioService.cadastrar("ALUNO", "Aluno 1", "A001", "a1@example.com", "1234");
        usuarioService.cadastrar("ALUNO", "Aluno 2", "A002", "a2@example.com", "1234");
        disciplinaService.cadastrar("CC101", "Programação", 60, 4);
        periodoService.cadastrar("2026.1");
        PeriodoLetivo periodo = periodoService.buscarPorIdentificador("2026.1");
        Turma turma = turmaService.ofertarTurma("CC101", periodo, 20, "08:00-10:00", "S1");
        turmaService.solicitarMatricula(turma.getCodigo(), "A001");
        turmaService.solicitarMatricula(turma.getCodigo(), "A002");
        diario =
                diarioService.cadastrarDiario(
                        turma.getCodigo(), "Teoria", "P001", "08:00-10:00", "S1", 30);
        prova =
                avaliacaoDiarioService.cadastrarAvaliacao(
                        diario.getCodigo(), "P001", "Prova", 1, 1.0, 10.0);
    }

    @Test
    void deveFecharQuandoTodasAsPendenciasEstiveremConcluidas() {
        concluirTudo();

        Diario encerrado = diarioService.fecharDiario(diario.getCodigo(), "P001");

        assertEquals(SituacaoDiario.ENCERRADO, encerrado.getSituacao());
    }

    @Test
    void deveRejeitarFechamentoComFrequenciaIncompleta() {
        LocalDate data = LocalDate.of(2026, 8, 10);
        frequenciaService.registrarPresenca(diario.getCodigo(), "P001", "A001", data);
        avaliacaoService.lancarNota(prova.getCodigo(), "P001", "A001", 8.0);
        avaliacaoService.lancarNota(prova.getCodigo(), "P001", "A002", 7.0);
        diarioService.marcarAulasComoConcluidas(diario.getCodigo(), "P001");

        assertThrows(
                IllegalStateException.class,
                () -> diarioService.fecharDiario(diario.getCodigo(), "P001"));
    }

    @Test
    void deveRejeitarFechamentoComNotaPendente() {
        LocalDate data = LocalDate.of(2026, 8, 10);
        frequenciaService.registrarPresenca(diario.getCodigo(), "P001", "A001", data);
        frequenciaService.registrarFalta(diario.getCodigo(), "P001", "A002", data);
        avaliacaoService.lancarNota(prova.getCodigo(), "P001", "A001", 8.0);
        diarioService.marcarAulasComoConcluidas(diario.getCodigo(), "P001");

        assertThrows(
                IllegalStateException.class,
                () -> diarioService.fecharDiario(diario.getCodigo(), "P001"));
    }

    @Test
    void diarioFechadoDeveBloquearFrequenciaNotasEAvaliacoes() {
        concluirTudo();
        diarioService.fecharDiario(diario.getCodigo(), "P001");

        assertThrows(
                IllegalStateException.class,
                () ->
                        frequenciaService.registrarPresenca(
                                diario.getCodigo(), "P001", "A001", LocalDate.of(2026, 8, 11)));
        assertThrows(
                IllegalStateException.class,
                () -> avaliacaoService.alterarNota(prova.getCodigo(), "P001", "A001", 9.0));
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        avaliacaoDiarioService.cadastrarAvaliacao(
                                diario.getCodigo(), "P001", "Trabalho", 1, 1.0, 10.0));
    }

    private void concluirTudo() {
        LocalDate data = LocalDate.of(2026, 8, 10);
        frequenciaService.registrarPresenca(diario.getCodigo(), "P001", "A001", data);
        frequenciaService.registrarFalta(diario.getCodigo(), "P001", "A002", data);
        avaliacaoService.lancarNota(prova.getCodigo(), "P001", "A001", 8.0);
        avaliacaoService.lancarNota(prova.getCodigo(), "P001", "A002", 7.0);
        diarioService.marcarAulasComoConcluidas(diario.getCodigo(), "P001");
    }
}

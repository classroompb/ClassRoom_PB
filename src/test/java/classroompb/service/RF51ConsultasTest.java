package classroompb.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.example.classroompb.dto.ConsultaDiarioAlunoDTO;
import org.example.classroompb.exception.AcessoNegadoException;
import org.example.classroompb.model.Avaliacao;
import org.example.classroompb.model.AvaliacaoDiario;
import org.example.classroompb.model.Diario;
import org.example.classroompb.model.Disciplina;
import org.example.classroompb.model.PeriodoLetivo;
import org.example.classroompb.model.RegistroFrequencia;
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

/** RF51: consultas de diários por coordenador, professor e aluno. */
class RF51ConsultasTest {

    private UsuarioService usuarioService;
    private DiarioService diarioService;
    private FrequenciaService frequenciaService;
    private AvaliacaoDiarioService avaliacaoDiarioService;
    private AvaliacaoService avaliacaoService;
    private Turma turma;
    private Diario diarioP1;
    private Diario diarioP2;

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
        usuarioService = new UsuarioService(new UsuarioRepoFake());
        var disciplinaService = new DisciplinaService(new DisciplinaRepoFake());
        var periodoService = new PeriodoLetivoService(new PeriodoRepoFake());
        var turmaService = new TurmaService(new TurmaRepoFake(), usuarioService, disciplinaService);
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

        usuarioService.cadastrar("COORDENADOR", "Coord.", "C001", "coord@example.com", "1234");
        usuarioService.cadastrar("PROFESSOR", "Prof. Um", "P001", "p1@example.com", "1234");
        usuarioService.cadastrar("PROFESSOR", "Prof. Dois", "P002", "p2@example.com", "1234");
        usuarioService.cadastrar("ALUNO", "Aluno", "A001", "a1@example.com", "1234");
        usuarioService.cadastrar("ALUNO", "Outro", "A002", "a2@example.com", "1234");

        disciplinaService.cadastrar("CC101", "Programação", 60, 4);
        periodoService.cadastrar("2026.1");
        PeriodoLetivo periodo = periodoService.buscarPorIdentificador("2026.1");
        turma = turmaService.ofertarTurma("CC101", periodo, 20, "08:00-10:00", "S1");
        turmaService.solicitarMatricula(turma.getCodigo(), "A001");

        diarioP1 =
                diarioService.cadastrarDiario(
                        turma.getCodigo(), "Teoria", "P001", "08:00-09:00", "S1", 30);
        diarioP2 =
                diarioService.cadastrarDiario(
                        turma.getCodigo(), "Prática", "P002", "09:00-10:00", "L1", 30);
    }

    @Test
    void coordenadorDeveConsultarTodosOsDiariosDaTurma() {
        Usuario coordenador = usuarioService.buscarPorMatricula("C001");
        assertEquals(
                2, diarioService.consultarDiariosDaTurma(coordenador, turma.getCodigo()).size());
    }

    @Test
    void professorDeveVisualizarSomenteSeusDiarios() {
        Usuario professor = usuarioService.buscarPorMatricula("P001");
        List<Diario> diarios = diarioService.consultarDiariosDoProfessor(professor);
        assertEquals(1, diarios.size());
        assertEquals(diarioP1.getCodigo(), diarios.get(0).getCodigo());
    }

    @Test
    void deveBloquearConsultaComPerfilIncorreto() {
        Usuario aluno = usuarioService.buscarPorMatricula("A001");
        assertThrows(
                AcessoNegadoException.class,
                () -> diarioService.consultarDiariosDaTurma(aluno, turma.getCodigo()));
    }

    @Test
    void alunoDeveConsultarSeusDiariosFrequenciaNotasEMediaParcial() {
        AvaliacaoDiario prova =
                avaliacaoDiarioService.cadastrarAvaliacao(
                        diarioP1.getCodigo(), "P001", "Prova", 1, 2.0, 10.0);
        avaliacaoService.lancarNota(prova.getCodigo(), "P001", "A001", 8.0);
        frequenciaService.registrarPresenca(
                diarioP1.getCodigo(), "P001", "A001", LocalDate.of(2026, 8, 1));
        frequenciaService.registrarFalta(
                diarioP1.getCodigo(), "P001", "A001", LocalDate.of(2026, 8, 2));

        Usuario aluno = usuarioService.buscarPorMatricula("A001");
        List<ConsultaDiarioAlunoDTO> consultas =
                avaliacaoService.consultarDetalhesDosDiariosDoAluno(aluno);

        assertEquals(2, consultas.size());
        ConsultaDiarioAlunoDTO teoria =
                consultas.stream()
                        .filter(c -> c.diario().getCodigo().equals(diarioP1.getCodigo()))
                        .findFirst()
                        .orElseThrow();
        assertEquals(50.0, teoria.frequenciaPercentual(), 0.001);
        assertEquals(1, teoria.notasAvaliacoes().size());
        assertEquals(8.0, teoria.notasAvaliacoes().get(0).nota(), 0.001);
        assertEquals(8.0, teoria.mediaParcial(), 0.001);

        ConsultaDiarioAlunoDTO pratica =
                consultas.stream()
                        .filter(c -> c.diario().getCodigo().equals(diarioP2.getCodigo()))
                        .findFirst()
                        .orElseThrow();
        assertTrue(!pratica.possuiFrequenciaRegistrada());
        assertEquals(0.0, pratica.mediaParcial(), 0.001);
    }

    @Test
    void alunoNaoMatriculadoNaoDeveVisualizarDiariosDaTurma() {
        Usuario outroAluno = usuarioService.buscarPorMatricula("A002");
        assertTrue(avaliacaoService.consultarDetalhesDosDiariosDoAluno(outroAluno).isEmpty());
    }
}

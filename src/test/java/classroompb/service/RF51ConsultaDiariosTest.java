package classroompb.service;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import org.example.classroompb.model.*;
import org.example.classroompb.repository.DiarioRepository;
import org.example.classroompb.repository.DisciplinaRepository;
import org.example.classroompb.repository.PeriodoLetivoRepository;
import org.example.classroompb.repository.TurmaRepository;
import org.example.classroompb.repository.UsuarioRepository;
import org.example.classroompb.service.DiarioService;
import org.example.classroompb.service.DisciplinaService;
import org.example.classroompb.service.PeriodoLetivoService;
import org.example.classroompb.service.TurmaService;
import org.example.classroompb.service.UsuarioService;
import org.junit.jupiter.api.*;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class RF51ConsultaDiariosTest {

    private DiarioService diarioService;
    private TurmaService turmaService;
    private UsuarioService usuarioService;
    private DisciplinaService disciplinaService;
    private PeriodoLetivoService periodoLetivoService;

    private String codigoTurmaProg;
    private String codigoTurmaEstrutura;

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

        usuarioService = new UsuarioService(usuarioRepo);
        disciplinaService = new DisciplinaService(disciplinaRepo);
        periodoLetivoService = new PeriodoLetivoService(periodoRepo);
        turmaService = new TurmaService(turmaRepo, usuarioService, disciplinaService);
        diarioService = new DiarioService(diarioRepo, turmaService, usuarioService);
        turmaService.setDiarioService(diarioService);

        usuarioService.cadastrar("PROFESSOR", "Prof. Carlos", "P001", "carlos@example.com", "1234");
        usuarioService.cadastrar("PROFESSOR", "Prof. Ana", "P002", "ana@example.com", "1234");

        disciplinaService.cadastrar("CC101", "Programação I", 60, 4);
        disciplinaService.cadastrar("CC102", "Estrutura de Dados", 60, 4);
        periodoLetivoService.cadastrar("2024.1");

        PeriodoLetivo periodo = periodoLetivoService.buscarPorIdentificador("2024.1");
        Turma turmaProg = turmaService.ofertarTurma("CC101", periodo, 60, "08:00-12:00", "Sala 1");
        Turma turmaEstrutura =
                turmaService.ofertarTurma("CC102", periodo, 40, "14:00-18:00", "Sala 2");
        codigoTurmaProg = turmaProg.getCodigo();
        codigoTurmaEstrutura = turmaEstrutura.getCodigo();

        // Programação I: dois diários, um por professor
        diarioService.cadastrarDiario(
                "D-PROG-A", codigoTurmaProg, "Diário Teórico", "P001", "24M12", "Sala 101", 30);
        diarioService.cadastrarDiario(
                "D-PROG-B", codigoTurmaProg, "Diário Prático", "P002", "35M12", "Lab 01", 30);

        // Estrutura de Dados: um diário do Prof. Carlos
        diarioService.cadastrarDiario(
                "D-ED-A", codigoTurmaEstrutura, "Diário Único", "P001", "24T12", "Sala 102", 60);
    }

    @Test
    @Order(1)
    @DisplayName("RF51: Coordenador consulta todos os diários cadastrados no sistema")
    void coordenadorConsultaTodosOsDiarios() {
        List<Diario> todos = diarioService.listarTodos();

        assertEquals(3, todos.size(), "O coordenador deve enxergar os 3 diários cadastrados.");
        assertTrue(todos.stream().anyMatch(d -> d.getCodigo().equals("D-PROG-A")));
        assertTrue(todos.stream().anyMatch(d -> d.getCodigo().equals("D-PROG-B")));
        assertTrue(todos.stream().anyMatch(d -> d.getCodigo().equals("D-ED-A")));
    }

    @Test
    @Order(2)
    @DisplayName("RF51: Professor consulta apenas os diários sob sua responsabilidade")
    void professorConsultaApenasSeusDiarios() {
        List<Diario> diariosCarlos = diarioService.listarDiariosPorProfessor("P001");
        List<Diario> diariosAna = diarioService.listarDiariosPorProfessor("P002");

        assertEquals(2, diariosCarlos.size(), "Prof. Carlos deve enxergar seus 2 diários.");
        assertTrue(
                diariosCarlos.stream()
                        .allMatch(d -> d.getProfessorResponsavel().getMatricula().equals("P001")));

        assertEquals(1, diariosAna.size(), "Prof. Ana deve enxergar apenas o diário dela.");
        assertEquals("D-PROG-B", diariosAna.get(0).getCodigo());
    }

    @Test
    @Order(3)
    @DisplayName("RF51: Consulta do professor não vaza diário de outro professor")
    void consultaDoProfessorNaoVazaDiarioDeOutro() {
        List<Diario> diariosAna = diarioService.listarDiariosPorProfessor("P002");

        assertTrue(
                diariosAna.stream().noneMatch(d -> d.getCodigo().equals("D-PROG-A")),
                "O diário do Prof. Carlos não pode aparecer na consulta da Prof. Ana.");
        assertTrue(diariosAna.stream().noneMatch(d -> d.getCodigo().equals("D-ED-A")));
    }

    @Test
    @Order(4)
    @DisplayName("RF51: Aluno consulta os diários da turma em que está matriculado")
    void alunoConsultaDiariosDaSuaTurma() {
        List<Diario> diariosDaTurma = diarioService.listarDiariosPorTurma(codigoTurmaProg);

        assertEquals(2, diariosDaTurma.size(), "A turma de Programação I tem 2 diários.");
        assertTrue(
                diariosDaTurma.stream().allMatch(d -> d.getCodigoTurma().equals(codigoTurmaProg)),
                "Todos os diários retornados devem pertencer à turma consultada.");
        assertTrue(
                diariosDaTurma.stream().noneMatch(d -> d.getCodigo().equals("D-ED-A")),
                "Diário de outra turma não pode aparecer na consulta do aluno.");
    }

    @Test
    @Order(5)
    @DisplayName("RF51: Consulta por código encontra o diário exato, ignorando caixa")
    void consultaPorCodigoEncontraDiarioExato() {
        Diario diario = diarioService.buscarPorCodigo("d-prog-a");

        assertNotNull(diario, "A busca por código deve ignorar maiúsculas e minúsculas.");
        assertEquals("D-PROG-A", diario.getCodigo());
        assertEquals("Diário Teórico", diario.getDescricao());
    }

    @Test
    @Order(6)
    @DisplayName("RF51: Consultas sem resultado devolvem vazio, nunca erro")
    void consultasSemResultadoDevolvemVazio() {
        assertTrue(
                diarioService.listarDiariosPorProfessor("P999").isEmpty(),
                "Professor sem diários deve receber lista vazia.");
        assertTrue(
                diarioService.listarDiariosPorTurma("TURMA-INEXISTENTE").isEmpty(),
                "Turma inexistente deve devolver lista vazia.");
        assertTrue(diarioService.listarDiariosPorProfessor(null).isEmpty());
        assertTrue(diarioService.listarDiariosPorTurma(null).isEmpty());
        assertNull(diarioService.buscarPorCodigo("D-NAO-EXISTE"));
        assertNull(diarioService.buscarPorCodigo(null));
    }
}

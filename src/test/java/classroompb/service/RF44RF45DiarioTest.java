package classroompb.service;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import org.example.classroompb.exception.ChoqueDeHorarioException;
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
class RF44RF45DiarioTest {

    private DiarioService diarioService;
    private TurmaService turmaService;
    private UsuarioService usuarioService;
    private DisciplinaService disciplinaService;
    private PeriodoLetivoService periodoLetivoService;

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

        // Prepara dados iniciais
        usuarioService.cadastrar("PROFESSOR", "Prof. Carlos", "P001", "carlos@example.com", "1234");
        usuarioService.cadastrar("PROFESSOR", "Prof. Ana", "P002", "ana@example.com", "1234");
        usuarioService.cadastrar("PROFESSOR", "Prof. Marcos", "P003", "marcos@example.com", "1234");

        disciplinaService.cadastrar("CC101", "Programação I", 60, 4);
        disciplinaService.cadastrar("CC102", "Estrutura de Dados", 60, 4);
        periodoLetivoService.cadastrar("2024.1");
    }

    @Test
    @Order(1)
    @DisplayName(
            "RF45: Deve permitir criar 3 diários diferentes para a mesma Turma (1 Turma -> N Diários)")
    void devePermitirCriarTresDiariosParaMesmaTurma() {
        PeriodoLetivo periodo = periodoLetivoService.buscarPorIdentificador("2024.1");
        Turma turma = turmaService.ofertarTurma("CC101", periodo, 60, "08:00-12:00", "Auditório 1");
        String codigoTurma = turma.getCodigo();

        Diario d1 =
                diarioService.cadastrarDiario(
                        codigoTurma, "Turma Teórica A", "P001", "08:00-10:00", "Sala 101", 30);

        Diario d2 =
                diarioService.cadastrarDiario(
                        codigoTurma, "Turma Prática B", "P002", "10:00-12:00", "Lab 01", 30);

        Diario d3 =
                diarioService.cadastrarDiario(
                        codigoTurma,
                        "Turma de Exercícios C",
                        "P003",
                        "14:00-16:00",
                        "Sala 102",
                        20);

        assertNotNull(d1);
        assertNotNull(d2);
        assertNotNull(d3);

        List<Diario> diariosDaTurma = diarioService.listarDiariosPorTurma(codigoTurma);
        assertEquals(
                3, diariosDaTurma.size(), "A turma deve possuir exatamente 3 diários cadastrados.");
        assertEquals(codigoTurma, d1.getCodigoTurma());
        assertEquals(codigoTurma, d2.getCodigoTurma());
        assertEquals(codigoTurma, d3.getCodigoTurma());
    }

    @Test
    @Order(2)
    @DisplayName(
            "RF44: Deve impedir a criação de um diário se a Turma ou o Professor informados não existirem")
    void deveImpedirCriacaoDiarioComTurmaOuProfessorInexistente() {
        PeriodoLetivo periodo = periodoLetivoService.buscarPorIdentificador("2024.1");
        Turma turma = turmaService.ofertarTurma("CC101", periodo, 30, "08:00-10:00", "Sala 1");
        String codigoTurma = turma.getCodigo();

        // Caso 1: Turma inexistente
        Exception exTurma =
                assertThrows(
                        IllegalArgumentException.class,
                        () ->
                                diarioService.cadastrarDiario(
                                        "TURMA_INEXISTENTE",
                                        "Diário A",
                                        "P001",
                                        "08:00-10:00",
                                        "Sala 1",
                                        30));
        assertTrue(exTurma.getMessage().toLowerCase().contains("turma não encontrada"));

        // Caso 2: Professor inexistente
        Exception exProf =
                assertThrows(
                        IllegalArgumentException.class,
                        () ->
                                diarioService.cadastrarDiario(
                                        codigoTurma,
                                        "Diário A",
                                        "P999_INEXISTENTE",
                                        "08:00-10:00",
                                        "Sala 1",
                                        30));
        assertTrue(exProf.getMessage().toLowerCase().contains("professor não encontrado"));
    }

    @Test
    @Order(3)
    @DisplayName(
            "RF45: Deve permitir que 1 Professor possua múltiplos diários (1 Professor -> N Diários)")
    void devePermitirUmProfessorPossuirMultiplosDiarios() {
        PeriodoLetivo periodo = periodoLetivoService.buscarPorIdentificador("2024.1");
        Turma t1 = turmaService.ofertarTurma("CC101", periodo, 30, "08:00-10:00", "Sala 1");

        Diario d1 =
                diarioService.cadastrarDiario(
                        t1.getCodigo(),
                        "Diário 1 Prof Carlos",
                        "P001",
                        "08:00-10:00",
                        "Sala 1",
                        30);
        Diario d2 =
                diarioService.cadastrarDiario(
                        t1.getCodigo(),
                        "Diário 2 Prof Carlos",
                        "P001",
                        "10:00-12:00",
                        "Sala 2",
                        30);

        List<Diario> diariosProf = diarioService.listarDiariosPorProfessor("P001");
        assertEquals(2, diariosProf.size(), "O professor P001 deve possuir 2 diários.");
        assertTrue(diariosProf.contains(d1));
        assertTrue(diariosProf.contains(d2));
    }

    @Test
    @Order(4)
    @DisplayName(
            "RF11 (Refatorado): Turma deve ser instanciada apenas com limite de vagas sem depender de professor, horário ou sala")
    void deveInstanciarTurmaApenasComLimiteDeVagas() {
        Disciplina disc = disciplinaService.buscarPorCodigo("CC101");
        PeriodoLetivo periodo = periodoLetivoService.buscarPorIdentificador("2024.1");

        Turma turma = new Turma("T-101", disc, periodo, 40);

        assertNotNull(turma);
        assertEquals("T-101", turma.getCodigo());
        assertEquals(disc, turma.getDisciplina());
        assertEquals(periodo, turma.getPeriodoLetivo());
        assertEquals(40, turma.getLimiteVagas());
        assertEquals(40, turma.getVagasDisponiveis());
    }

    @Test
    @Order(5)
    @DisplayName(
            "RF12 (Refatorado): Deve impedir choque de horário para o mesmo Professor lançando ChoqueDeHorarioException")
    void deveImpedirChoqueDeHorarioParaMesmoProfessor() {
        PeriodoLetivo periodo = periodoLetivoService.buscarPorIdentificador("2024.1");
        Turma t1 = turmaService.ofertarTurma("CC101", periodo, 30, "08:00-10:00", "Sala 1");
        Turma t2 = turmaService.ofertarTurma("CC102", periodo, 30, "08:00-10:00", "Sala 2");

        // Adiciona primeiro diário para P001 no horário "24M12"
        diarioService.cadastrarDiario(t1.getCodigo(), "Diário 1", "P001", "24M12", "Sala 1", 60);

        // Tenta adicionar segundo diário para o mesmo professor com o mesmo horário "24M12" (mesmo
        // em turma diferente)
        ChoqueDeHorarioException ex =
                assertThrows(
                        ChoqueDeHorarioException.class,
                        () ->
                                diarioService.cadastrarDiario(
                                        t2.getCodigo(),
                                        "Diário 2 Conflito",
                                        "P001",
                                        "24M12",
                                        "Sala 2",
                                        60));

        assertTrue(ex.getMessage().contains("conflito de horário"));
    }

    @Test
    @Order(6)
    @DisplayName(
            "RF12 (Refatorado): Deve permitir cadastrar dois diários em horários distintos para o mesmo Professor")
    void devePermitirHorariosDistintosParaMesmoProfessor() {
        PeriodoLetivo periodo = periodoLetivoService.buscarPorIdentificador("2024.1");
        Turma t1 = turmaService.ofertarTurma("CC101", periodo, 30, "08:00-10:00", "Sala 1");
        Turma t2 = turmaService.ofertarTurma("CC102", periodo, 30, "10:00-12:00", "Sala 2");

        Diario d1 =
                diarioService.cadastrarDiario(
                        t1.getCodigo(), "Diário Manhã", "P001", "24M12", "Sala 1", 60);
        Diario d2 =
                diarioService.cadastrarDiario(
                        t2.getCodigo(), "Diário Tarde", "P001", "35T12", "Sala 2", 60);

        assertNotNull(d1);
        assertNotNull(d2);
        List<Diario> diarios = diarioService.listarDiariosPorProfessor("P001");
        assertEquals(2, diarios.size());
    }
}

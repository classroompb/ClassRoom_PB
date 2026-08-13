package classroompb.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.example.classroompb.exception.AcessoNegadoException;
import org.example.classroompb.model.Diario;
import org.example.classroompb.model.Disciplina;
import org.example.classroompb.model.PeriodoLetivo;
import org.example.classroompb.model.RegistroFrequencia;
import org.example.classroompb.model.Turma;
import org.example.classroompb.model.Usuario;
import org.example.classroompb.repository.DiarioRepository;
import org.example.classroompb.repository.DisciplinaRepository;
import org.example.classroompb.repository.FrequenciaRepository;
import org.example.classroompb.repository.PeriodoLetivoRepository;
import org.example.classroompb.repository.TurmaRepository;
import org.example.classroompb.repository.UsuarioRepository;
import org.example.classroompb.service.DiarioService;
import org.example.classroompb.service.DisciplinaService;
import org.example.classroompb.service.FrequenciaService;
import org.example.classroompb.service.PeriodoLetivoService;
import org.example.classroompb.service.TurmaService;
import org.example.classroompb.service.UsuarioService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** RF27/RF46: frequência é registrada por aula do diário pelo professor responsável. */
class RF27RF46FrequenciaDiarioTest {

    private FrequenciaService frequenciaService;
    private Diario diario;
    private final LocalDate dataAula = LocalDate.of(2026, 8, 10);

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
        UsuarioService usuarioService = new UsuarioService(new UsuarioRepositorioFake());
        DisciplinaService disciplinaService =
                new DisciplinaService(new DisciplinaRepositorioFake());
        PeriodoLetivoService periodoService =
                new PeriodoLetivoService(new PeriodoLetivoRepositorioFake());
        TurmaService turmaService =
                new TurmaService(new TurmaRepositorioFake(), usuarioService, disciplinaService);
        DiarioService diarioService =
                new DiarioService(new DiarioRepositorioFake(), turmaService, usuarioService);
        frequenciaService =
                new FrequenciaService(
                        new FrequenciaRepositorioFake(),
                        usuarioService,
                        turmaService,
                        diarioService);

        usuarioService.cadastrar("PROFESSOR", "Prof. Ana", "P001", "ana@example.com", "1234");
        usuarioService.cadastrar("PROFESSOR", "Prof. Bruno", "P002", "bruno@example.com", "1234");
        usuarioService.cadastrar("ALUNO", "Aluno 1", "A001", "aluno1@example.com", "1234");

        disciplinaService.cadastrar("CC101", "Programacao I", 60, 4);
        periodoService.cadastrar("2026.1");
        PeriodoLetivo periodo = periodoService.buscarPorIdentificador("2026.1");

        Turma turma =
                turmaService.ofertarTurma("CC101", "P001", periodo, 30, "08:00-10:00", "Sala A1");
        turmaService.solicitarMatricula(turma.getCodigo(), "A001");

        diario =
                diarioService.cadastrarDiario(
                        turma.getCodigo(),
                        "Diário de Programação",
                        "P001",
                        "08:00-10:00",
                        "Sala A1",
                        60);
    }

    @Test
    void professorResponsavelDeveRegistrarFrequenciaNoProprioDiario() {
        RegistroFrequencia registro =
                frequenciaService.registrarPresenca(diario.getCodigo(), "P001", "A001", dataAula);

        assertTrue(registro.isPresente());
        assertEquals(diario.getCodigo(), registro.getCodigoDiario());
        assertEquals(1, frequenciaService.contarPresencas(diario.getCodigo(), "A001"));
    }

    @Test
    void professorDeOutroDiarioNaoPodeRegistrarFrequencia() {
        assertThrows(
                AcessoNegadoException.class,
                () ->
                        frequenciaService.registrarFalta(
                                diario.getCodigo(), "P002", "A001", dataAula));
    }

    @Test
    void matriculaDoProfessorNaoPodeSerOmitida() {
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        frequenciaService.registrarPresenca(
                                diario.getCodigo(), " ", "A001", dataAula));
    }
}

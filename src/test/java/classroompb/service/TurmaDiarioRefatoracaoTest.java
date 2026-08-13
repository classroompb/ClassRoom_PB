package classroompb.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.example.classroompb.exception.AcessoNegadoException;
import org.example.classroompb.exception.ChoqueDeHorarioException;
import org.example.classroompb.model.Avaliacao;
import org.example.classroompb.model.AvaliacaoDiario;
import org.example.classroompb.model.Diario;
import org.example.classroompb.model.Disciplina;
import org.example.classroompb.model.ItemHistoricoAcademico;
import org.example.classroompb.model.PeriodoLetivo;
import org.example.classroompb.model.Professor;
import org.example.classroompb.model.RegistroFrequencia;
import org.example.classroompb.model.SituacaoDiario;
import org.example.classroompb.model.SituacaoFinal;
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
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Suíte de testes de QA para validação da refatoração arquitetural Turma (Oferta) vs Diário
 * (Execução).
 *
 * <p>Cobre os requisitos refatorados:
 *
 * <ul>
 *   <li><b>RF11:</b> Turma possui limite de vagas; Professor, horário e sala migrados para Diário.
 *   <li><b>RF12:</b> Bloqueio de choque de horários de diários para o mesmo professor.
 *   <li><b>RF27:</b> Presença/falta registrada por aula vinculada exclusivamente ao Diário.
 *   <li><b>RF31:</b> Lançamento de notas por avaliação vinculada ao Diário.
 *   <li><b>RF35:</b> Edição de notas restrita a diários abertos/ativos.
 *   <li><b>RF37:</b> Consolidação de histórico acadêmico por Turma (1 registro consolidado mesmo
 *       com N diários).
 * </ul>
 */
@DisplayName("Suíte de QA - Refatoração Arquitetural Turma vs Diário")
class TurmaDiarioRefatoracaoTest {

    // Repositórios em memória (fakes) para isolamento dos testes unitários/integração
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

    private UsuarioService usuarioService;
    private DisciplinaService disciplinaService;
    private PeriodoLetivoService periodoLetivoService;
    private TurmaService turmaService;
    private DiarioService diarioService;
    private FrequenciaService frequenciaService;
    private AvaliacaoDiarioService avaliacaoDiarioService;
    private AvaliacaoService avaliacaoService;

    @BeforeEach
    void setUp() {
        UsuarioRepoFake usuarioRepo = new UsuarioRepoFake();
        DisciplinaRepoFake disciplinaRepo = new DisciplinaRepoFake();
        PeriodoRepoFake periodoRepo = new PeriodoRepoFake();
        TurmaRepoFake turmaRepo = new TurmaRepoFake();
        DiarioRepoFake diarioRepo = new DiarioRepoFake();
        FrequenciaRepoFake frequenciaRepo = new FrequenciaRepoFake();
        AvaliacaoDiarioRepoFake avaliacaoDiarioRepo = new AvaliacaoDiarioRepoFake();
        AvaliacaoRepoFake avaliacaoRepo = new AvaliacaoRepoFake();

        usuarioService = new UsuarioService(usuarioRepo);
        disciplinaService = new DisciplinaService(disciplinaRepo);
        periodoLetivoService = new PeriodoLetivoService(periodoRepo);
        turmaService = new TurmaService(turmaRepo, usuarioService, disciplinaService);
        diarioService = new DiarioService(diarioRepo, turmaService, usuarioService);
        turmaService.setDiarioService(diarioService);

        frequenciaService =
                new FrequenciaService(frequenciaRepo, usuarioService, turmaService, diarioService);
        avaliacaoDiarioService = new AvaliacaoDiarioService(avaliacaoDiarioRepo, diarioService);
        avaliacaoService =
                new AvaliacaoService(
                        avaliacaoRepo,
                        turmaService,
                        diarioService,
                        avaliacaoDiarioService,
                        frequenciaService);

        diarioService.configurarFechamento(
                frequenciaService, avaliacaoDiarioService, avaliacaoService);

        // Massa de dados base
        usuarioService.cadastrar(
                "PROFESSOR", "Prof. Alan Turing", "P001", "alan@classroom.com", "1234");
        usuarioService.cadastrar(
                "PROFESSOR", "Prof. Ada Lovelace", "P002", "ada@classroom.com", "1234");
        usuarioService.cadastrar("ALUNO", "Grace Hopper", "A001", "grace@classroom.com", "1234");
        usuarioService.cadastrar("ALUNO", "Linus Torvalds", "A002", "linus@classroom.com", "1234");

        disciplinaService.cadastrar("CC101", "Algoritmos e Estruturas de Dados", 60, 4);
        disciplinaService.cadastrar("CC102", "Arquitetura de Computadores", 60, 4);

        periodoLetivoService.cadastrar("2026.1");
    }

    // =========================================================================
    // 1. Testes Estruturais (RF11)
    // =========================================================================
    @Nested
    @DisplayName("1. Testes Estruturais (RF11) - Separação Turma vs Diário")
    class TestesEstruturaisRF11 {

        @Test
        @DisplayName(
                "Deve instanciar Turma validando limite de vagas sem exigir vínculo de Professor")
        void deveInstanciarTurmaComLimiteDeVagasSemExigirProfessor() {
            // Given (Arrange)
            Disciplina disciplina = disciplinaService.buscarPorCodigo("CC101");
            PeriodoLetivo periodo = periodoLetivoService.buscarPorIdentificador("2026.1");
            int limiteVagas = 40;

            // When (Act)
            Turma turma = new Turma("CC101-2026.1-01", disciplina, periodo, limiteVagas);

            // Then (Assert)
            assertNotNull(turma, "A turma ofertada deve ser instanciada com sucesso");
            assertEquals("CC101-2026.1-01", turma.getCodigo());
            assertEquals(disciplina, turma.getDisciplina());
            assertEquals(periodo, turma.getPeriodoLetivo());
            assertEquals(
                    40, turma.getLimiteVagas(), "Turma deve comportar o limite de vagas definido");
            assertEquals(
                    40,
                    turma.getVagasDisponiveis(),
                    "Inicialmente todas as vagas devem estar disponíveis");
            assertTrue(turma.temVagasDisponiveis());
            assertEquals(0, turma.getTotalMatriculados());
            assertFalse(turma.isFechada(), "Turma recém-criada deve estar aberta");

            // Valida que a turma gerencia matrículas independentemente de professor
            turma.matricularAluno("A001");
            assertEquals(39, turma.getVagasDisponiveis());
            assertEquals(1, turma.getTotalMatriculados());
            assertTrue(turma.alunoJaMatriculado("A001"));
        }

        @Test
        @DisplayName("Deve instanciar Diário comprovando que recebe Professor, Horário e Sala")
        void deveInstanciarDiarioComProfessorHorarioESala() {
            // Given (Arrange)
            Disciplina disciplina = disciplinaService.buscarPorCodigo("CC101");
            PeriodoLetivo periodo = periodoLetivoService.buscarPorIdentificador("2026.1");
            Turma turma = new Turma("CC101-2026.1-01", disciplina, periodo, 35);
            Professor professor = (Professor) usuarioService.buscarPorMatricula("P001");

            // When (Act)
            Diario diario =
                    new Diario(
                            "DIA-001",
                            turma,
                            "Aulas Teóricas",
                            professor,
                            "35T12",
                            "Laboratório 101",
                            60,
                            SituacaoDiario.ATIVO);

            // Then (Assert)
            assertNotNull(diario);
            assertEquals("DIA-001", diario.getCodigo());
            assertEquals(
                    turma, diario.getTurmaAssociada(), "Diário deve manter referência à Turma");
            assertEquals("CC101-2026.1-01", diario.getCodigoTurma());
            assertEquals(
                    professor,
                    diario.getProfessorResponsavel(),
                    "Professor foi migrado para o Diário");
            assertEquals("P001", diario.getMatriculaProfessor());
            assertEquals("35T12", diario.getHorario(), "Horário foi migrado para o Diário");
            assertEquals("Laboratório 101", diario.getSala(), "Sala foi migrada para o Diário");
            assertEquals(60, diario.getCargaHoraria());
            assertEquals(SituacaoDiario.ATIVO, diario.getSituacao());
            assertFalse(diario.isEncerrado());
            assertFalse(diario.isAulasConcluidas());
        }
    }

    // =========================================================================
    // 2. Testes de Regra de Negócio e Conflitos (RF12)
    // =========================================================================
    @Nested
    @DisplayName("2. Regra de Negócio e Conflitos (RF12) - Choque de Horário de Diários")
    class TestesChoqueHorarioRF12 {

        @Test
        @DisplayName(
                "Deve impedir cadastro de segundo Diário para o mesmo Professor no mesmo horário (ChoqueDeHorarioException)")
        void deveImpedirChoqueDeHorarioParaMesmoProfessor() {
            // Given (Arrange)
            PeriodoLetivo periodo = periodoLetivoService.buscarPorIdentificador("2026.1");
            Turma turma1 = turmaService.ofertarTurma("CC101", periodo, 30);
            Turma turma2 = turmaService.ofertarTurma("CC102", periodo, 30);

            // Cadastra primeiro diário para P001 no horário "35T12"
            Diario diario1 =
                    diarioService.cadastrarDiario(
                            "DIA-P1-01",
                            turma1.getCodigo(),
                            "Diário CC101",
                            "P001",
                            "35T12",
                            "Sala 101",
                            60);
            assertNotNull(diario1);

            // When & Then (Act & Assert)
            // Tenta cadastrar segundo diário para o mesmo professor (P001) com o mesmo horário
            // ("35T12")
            ChoqueDeHorarioException exception =
                    assertThrows(
                            ChoqueDeHorarioException.class,
                            () ->
                                    diarioService.cadastrarDiario(
                                            "DIA-P1-02",
                                            turma2.getCodigo(),
                                            "Diário CC102",
                                            "P001",
                                            "35T12",
                                            "Sala 102",
                                            60),
                            "Deve lançar ChoqueDeHorarioException quando o professor já tiver diário no mesmo horário");

            assertTrue(
                    exception.getMessage().contains("conflito de horário")
                            || exception.getMessage().contains("RF12"),
                    "Mensagem de exceção deve indicar choque de horário (RF12)");
        }

        @Test
        @DisplayName(
                "Caminho feliz: deve permitir cadastro de Diários para o mesmo Professor em horários distintos")
        void devePermitirCadastroDeDiariosEmHorariosDiferentesParaMesmoProfessor() {
            // Given (Arrange)
            PeriodoLetivo periodo = periodoLetivoService.buscarPorIdentificador("2026.1");
            Turma turma1 = turmaService.ofertarTurma("CC101", periodo, 30);
            Turma turma2 = turmaService.ofertarTurma("CC102", periodo, 30);

            // When (Act)
            Diario diario1 =
                    diarioService.cadastrarDiario(
                            "DIA-P1-01",
                            turma1.getCodigo(),
                            "Diário CC101",
                            "P001",
                            "35T12",
                            "Sala 101",
                            60);

            Diario diario2 =
                    diarioService.cadastrarDiario(
                            "DIA-P1-02",
                            turma2.getCodigo(),
                            "Diário CC102",
                            "P001",
                            "24M12",
                            "Sala 102",
                            60);

            // Then (Assert)
            assertNotNull(diario1);
            assertNotNull(diario2);
            assertEquals("35T12", diario1.getHorario());
            assertEquals("24M12", diario2.getHorario());
            assertEquals(2, diarioService.listarDiariosPorProfessor("P001").size());
        }

        @Test
        @DisplayName("Deve permitir Diários no mesmo horário para Professores diferentes")
        void devePermitirMesmoHorarioParaProfessoresDiferentes() {
            // Given (Arrange)
            PeriodoLetivo periodo = periodoLetivoService.buscarPorIdentificador("2026.1");
            Turma turma1 = turmaService.ofertarTurma("CC101", periodo, 30);
            Turma turma2 = turmaService.ofertarTurma("CC102", periodo, 30);

            // When (Act) & Then (Assert)
            assertDoesNotThrow(
                    () -> {
                        diarioService.cadastrarDiario(
                                "DIA-P1",
                                turma1.getCodigo(),
                                "Diário Prof 1",
                                "P001",
                                "35T12",
                                "Sala 101",
                                60);
                        diarioService.cadastrarDiario(
                                "DIA-P2",
                                turma2.getCodigo(),
                                "Diário Prof 2",
                                "P002",
                                "35T12",
                                "Sala 102",
                                60);
                    });

            assertEquals(1, diarioService.listarDiariosPorProfessor("P001").size());
            assertEquals(1, diarioService.listarDiariosPorProfessor("P002").size());
        }
    }

    // =========================================================================
    // 3. Testes de Vínculo de Execução (RF27 e RF31)
    // =========================================================================
    @Nested
    @DisplayName("3. Vínculo de Execução (RF27 e RF31) - Frequência e Notas no Diário")
    class TestesVinculoExecucaoRF27RF31 {

        private Turma turma;
        private Diario diario;
        private final LocalDate dataAula = LocalDate.of(2026, 8, 15);

        @BeforeEach
        void prepararCenario() {
            PeriodoLetivo periodo = periodoLetivoService.buscarPorIdentificador("2026.1");
            turma = turmaService.ofertarTurma("CC101", periodo, 30);
            turmaService.solicitarMatricula(turma.getCodigo(), "A001");
            turmaService.solicitarMatricula(turma.getCodigo(), "A002");

            diario =
                    diarioService.cadastrarDiario(
                            "DIA-EXE-01",
                            turma.getCodigo(),
                            "Diário Principal",
                            "P001",
                            "35T12",
                            "Sala 101",
                            60);
        }

        @Test
        @DisplayName(
                "RF27: Deve registrar presença e falta validando e persistindo com o ID do Diário")
        void deveRegistrarFrequenciaVinculadaAoDiario() {
            // Given (Arrange)
            String codigoDiario = diario.getCodigo();
            String matriculaProfessor = "P001";
            String aluno1 = "A001";
            String aluno2 = "A002";

            // When (Act)
            RegistroFrequencia presenca =
                    frequenciaService.registrarPresenca(
                            codigoDiario, matriculaProfessor, aluno1, dataAula);
            RegistroFrequencia falta =
                    frequenciaService.registrarFalta(
                            codigoDiario, matriculaProfessor, aluno2, dataAula);

            // Then (Assert)
            assertNotNull(presenca);
            assertTrue(presenca.isPresente());
            assertEquals(
                    codigoDiario,
                    presenca.getCodigoDiario(),
                    "O registro de frequência deve conter o código do Diário");
            assertEquals(aluno1, presenca.getMatriculaAluno());

            assertNotNull(falta);
            assertTrue(falta.isFalta());
            assertEquals(
                    codigoDiario,
                    falta.getCodigoDiario(),
                    "O registro de falta deve conter o código do Diário");
            assertEquals(aluno2, falta.getMatriculaAluno());

            // Verifica consultas no repositório por diário
            List<RegistroFrequencia> registrosDoDiario =
                    frequenciaService.listarPorDiario(codigoDiario);
            assertEquals(2, registrosDoDiario.size());
            assertEquals(1, frequenciaService.contarPresencas(codigoDiario, aluno1));
            assertEquals(1, frequenciaService.contarFaltas(codigoDiario, aluno2));
        }

        @Test
        @DisplayName(
                "RF27: Deve rejeitar registro de frequência com código de Diário inexistente ou código de Turma")
        void deveRejeitarFrequenciaQuandoCodigoDiarioInvalido() {
            // When & Then (Act & Assert)
            // Passando o código da Turma em vez do Diário
            assertThrows(
                    IllegalArgumentException.class,
                    () ->
                            frequenciaService.registrarPresenca(
                                    turma.getCodigo(), "P001", "A001", dataAula),
                    "Não deve aceitar código de turma onde se espera o código do diário");

            // Passando ID aleatório
            assertThrows(
                    IllegalArgumentException.class,
                    () ->
                            frequenciaService.registrarPresenca(
                                    "DIARIO-INEXISTENTE", "P001", "A001", dataAula));
        }

        @Test
        @DisplayName(
                "RF27: Deve rejeitar registro de frequência por professor não vinculado ao Diário")
        void deveRejeitarFrequenciaPorProfessorNaoResponsavel() {
            // When & Then (Act & Assert) - P002 tentando lançar em diário do P001
            assertThrows(
                    AcessoNegadoException.class,
                    () ->
                            frequenciaService.registrarPresenca(
                                    diario.getCodigo(), "P002", "A001", dataAula),
                    "Apenas o professor responsável pelo diário pode registrar frequência");
        }

        @Test
        @DisplayName(
                "RF31: Deve lançar nota na avaliação do Diário e salvar corretamente na entidade Avaliacao da Turma")
        void deveLancarNotaEmAvaliacaoDoDiarioESalvarNaTurma() {
            // Given (Arrange)
            AvaliacaoDiario avaliacao =
                    avaliacaoDiarioService.cadastrarAvaliacao(
                            diario.getCodigo(), "P001", "Prova Bimestral 1", 1, 1.0, 10.0);

            // When (Act)
            avaliacaoService.lancarNota(avaliacao.getCodigo(), "P001", "A001", 9.0);

            // Then (Assert)
            assertEquals(
                    diario.getCodigo(),
                    avaliacao.getCodigoDiario(),
                    "Avaliação deve estar associada ao Diário");
            assertTrue(avaliacaoService.possuiNota(avaliacao.getCodigo(), "A001"));

            Avaliacao boletimTurma = avaliacaoService.buscarAvaliacao(turma.getCodigo(), "A001");
            assertNotNull(boletimTurma, "Boletim do aluno deve existir na turma associada");
            assertEquals(1, boletimTurma.getNotas().size());
            assertEquals(9.0, boletimTurma.getNotas().get(0), 0.001);
            assertEquals(
                    9.0, boletimTurma.getNotasPorAvaliacao().get(avaliacao.getCodigo()), 0.001);
        }

        @Test
        @DisplayName(
                "RF31: Deve rejeitar lançamento de nota por professor de outro diário ou avaliação inexistente")
        void deveRejeitarLancamentoNotaInvalido() {
            // Given (Arrange)
            AvaliacaoDiario avaliacao =
                    avaliacaoDiarioService.cadastrarAvaliacao(
                            diario.getCodigo(), "P001", "Trabalho 1", 1, 1.0, 10.0);

            // When & Then (Act & Assert)
            // Professor não responsável
            assertThrows(
                    AcessoNegadoException.class,
                    () -> avaliacaoService.lancarNota(avaliacao.getCodigo(), "P002", "A001", 8.0));

            // Avaliação inexistente
            assertThrows(
                    IllegalArgumentException.class,
                    () -> avaliacaoService.lancarNota("AVAL-FAKE", "P001", "A001", 8.0));
        }
    }

    // =========================================================================
    // 4. Testes de Estado/Ciclo de Vida (RF35)
    // =========================================================================
    @Nested
    @DisplayName("4. Estado e Ciclo de Vida (RF35) - Edição de Notas e Fechamento do Diário")
    class TestesCicloDeVidaEdicaoNotasRF35 {

        private Turma turma;
        private Diario diario;
        private AvaliacaoDiario prova;

        @BeforeEach
        void prepararCenario() {
            PeriodoLetivo periodo = periodoLetivoService.buscarPorIdentificador("2026.1");
            turma = turmaService.ofertarTurma("CC101", periodo, 30);
            turmaService.solicitarMatricula(turma.getCodigo(), "A001");

            diario =
                    diarioService.cadastrarDiario(
                            "DIA-EST-01",
                            turma.getCodigo(),
                            "Diário Teórico",
                            "P001",
                            "35T12",
                            "Sala 101",
                            60);

            prova =
                    avaliacaoDiarioService.cadastrarAvaliacao(
                            diario.getCodigo(), "P001", "Prova Unificada", 1, 1.0, 10.0);

            // Lança a nota inicial antes da edição
            avaliacaoService.lancarNota(prova.getCodigo(), "P001", "A001", 7.0);
        }

        @Test
        @DisplayName(
                "editarNota_diarioAberto_sucesso: Permite editar nota enquanto o Diário estiver ativo/aberto")
        void editarNota_diarioAberto_sucesso() {
            // Given (Arrange)
            assertEquals(
                    SituacaoDiario.ATIVO,
                    diario.getSituacao(),
                    "O diário deve estar com status ATIVO");
            double notaInicial =
                    avaliacaoService.buscarAvaliacao(turma.getCodigo(), "A001").getNotas().get(0);
            assertEquals(7.0, notaInicial, 0.001);

            // When (Act)
            avaliacaoService.alterarNota(prova.getCodigo(), "P001", "A001", 9.5);

            // Then (Assert)
            Avaliacao boletim = avaliacaoService.buscarAvaliacao(turma.getCodigo(), "A001");
            assertEquals(1, boletim.getNotas().size());
            assertEquals(
                    9.5, boletim.getNotas().get(0), 0.001, "A nota deve ser atualizada para 9.5");
            assertEquals(9.5, avaliacaoService.calcularMedia(turma.getCodigo(), "A001"), 0.001);
        }

        @Test
        @DisplayName(
                "editarNota_diarioFechado_deveLancarExcecao: Rejeita alteração de nota após fechamento do Diário")
        void editarNota_diarioFechado_deveLancarExcecao() {
            // Given (Arrange) - Conclui aulas, frequência e fecha o diário
            LocalDate data = LocalDate.of(2026, 8, 20);
            frequenciaService.registrarPresenca(diario.getCodigo(), "P001", "A001", data);
            diarioService.marcarAulasComoConcluidas(diario.getCodigo(), "P001");

            // Fecha o diário (transição para ENCERRADO)
            Diario diarioFechado = diarioService.fecharDiario(diario.getCodigo(), "P001");
            assertEquals(SituacaoDiario.ENCERRADO, diarioFechado.getSituacao());
            assertTrue(diarioFechado.isEncerrado());

            // When & Then (Act & Assert)
            IllegalStateException exception =
                    assertThrows(
                            IllegalStateException.class,
                            () ->
                                    avaliacaoService.alterarNota(
                                            prova.getCodigo(), "P001", "A001", 10.0),
                            "Deve impedir alteração de nota quando o diário está fechado/encerrado");

            assertTrue(
                    exception.getMessage().contains("fechado para edição de notas")
                            || exception.getMessage().contains("não está ativo"),
                    "Mensagem deve esclarecer que o diário não aceita edições");

            // Garante que a nota antiga permanece inalterada
            Avaliacao boletim = avaliacaoService.buscarAvaliacao(turma.getCodigo(), "A001");
            assertEquals(
                    7.0,
                    boletim.getNotas().get(0),
                    0.001,
                    "A nota original não pode ter sido modificada");
        }
    }

    // =========================================================================
    // 5. Teste de Consolidação (RF37 - Integração Completa)
    // =========================================================================
    @Nested
    @DisplayName(
            "5. Consolidação (RF37 - Integração) - 1 Turma com Múltiplos Diários gera 1 Registro Consolidado")
    class TestesConsolidacaoHistoricoRF37Integracao {

        @Test
        @DisplayName(
                "Deve gerar apenas 1 registro consolidado no Histórico para a Turma com múltiplos Diários vinculados")
        void deveConsolidarHistoricoAcademicoDeTurmaComMultiplosDiarios() {
            // Given (Arrange)
            // 1. Instancia uma Turma (Oferta de disciplina no período)
            PeriodoLetivo periodo = periodoLetivoService.buscarPorIdentificador("2026.1");
            Turma turma = turmaService.ofertarTurma("CC101", periodo, 30);
            turmaService.solicitarMatricula(turma.getCodigo(), "A001");

            // 2. Cria 2 Diários vinculados à mesma Turma (ex: Professores e partes da disciplina
            // diferentes)
            Diario diarioTeoria =
                    diarioService.cadastrarDiario(
                            "DIA-TEO-01",
                            turma.getCodigo(),
                            "Diário Teórico - Prof. Alan",
                            "P001",
                            "24M12",
                            "Sala Teórica 1",
                            30);

            Diario diarioPratica =
                    diarioService.cadastrarDiario(
                            "DIA-PRA-01",
                            turma.getCodigo(),
                            "Diário Prático - Profa. Ada",
                            "P002",
                            "35M12",
                            "Laboratório 2",
                            30);

            assertEquals(
                    2,
                    diarioService.listarDiariosPorTurma(turma.getCodigo()).size(),
                    "A turma deve possuir exatamente 2 diários vinculados");

            // 3. Cadastra avaliações e lança notas em ambos os diários
            // Diário Teórico: Avaliação Teórica peso 1.0 -> Aluno tira 8.0
            AvaliacaoDiario avTeorica =
                    avaliacaoDiarioService.cadastrarAvaliacao(
                            diarioTeoria.getCodigo(), "P001", "Prova Teórica", 1, 1.0, 10.0);
            avaliacaoService.lancarNota(avTeorica.getCodigo(), "P001", "A001", 8.0);

            // Diário Prático: Avaliação Prática peso 1.0 -> Aluno tira 6.0
            AvaliacaoDiario avPratica =
                    avaliacaoDiarioService.cadastrarAvaliacao(
                            diarioPratica.getCodigo(), "P002", "Projeto Prático", 1, 1.0, 10.0);
            avaliacaoService.lancarNota(avPratica.getCodigo(), "P002", "A001", 6.0);

            // 4. Registra frequências em ambos os diários (100% de presença em ambos)
            LocalDate data1 = LocalDate.of(2026, 8, 10);
            LocalDate data2 = LocalDate.of(2026, 8, 12);
            frequenciaService.registrarPresenca(diarioTeoria.getCodigo(), "P001", "A001", data1);
            frequenciaService.registrarPresenca(diarioPratica.getCodigo(), "P002", "A001", data2);

            // 5. Conclui as aulas e fecha ambos os diários
            diarioService.marcarAulasComoConcluidas(diarioTeoria.getCodigo(), "P001");
            diarioService.fecharDiario(diarioTeoria.getCodigo(), "P001");

            diarioService.marcarAulasComoConcluidas(diarioPratica.getCodigo(), "P002");
            diarioService.fecharDiario(diarioPratica.getCodigo(), "P002");

            assertEquals(SituacaoDiario.ENCERRADO, diarioTeoria.getSituacao());
            assertEquals(SituacaoDiario.ENCERRADO, diarioPratica.getSituacao());

            // 6. Fecha a Turma para consolidação final no histórico (RF36/RF37)
            avaliacaoService.fecharTurma(turma.getCodigo());
            assertTrue(turma.isFechada(), "Turma deve estar fechada");

            // When (Act)
            // Consulta o Histórico Acadêmico do aluno
            List<ItemHistoricoAcademico> historico =
                    avaliacaoService.consultarHistoricoAcademico("A001");

            // Then (Assert)
            // Asserção fundamental: Exatamente 1 registro consolidado para a Turma, e NÃO 2
            // registros separados por diário!
            assertEquals(
                    1,
                    historico.size(),
                    "O histórico acadêmico deve conter apenas 1 registro consolidado da Turma, mesmo com 2 Diários vinculados (RF37)");

            ItemHistoricoAcademico itemConsolidado = historico.get(0);
            assertEquals("2026.1", itemConsolidado.periodoLetivo());
            assertEquals("CC101", itemConsolidado.codigoDisciplina());
            assertEquals("Algoritmos e Estruturas de Dados", itemConsolidado.nomeDisciplina());
            assertEquals(turma.getCodigo(), itemConsolidado.codigoTurma());

            // Média ponderada calculada a partir de todas as avaliações dos diários da turma:
            // (8.0 * 1.0 + 6.0 * 1.0) / (1.0 + 1.0) = 14.0 / 2.0 = 7.0
            assertEquals(
                    7.0,
                    itemConsolidado.notaFinal(),
                    0.001,
                    "A nota final consolidada deve ser a média ponderada das notas de todos os diários da turma");

            // Frequência agregada de todos os diários: 2 presenças em 2 aulas = 100.0%
            assertEquals(
                    100.0,
                    itemConsolidado.frequenciaFinal(),
                    0.001,
                    "A frequência consolidada deve agregar os registros de presença de todos os diários");

            assertEquals(
                    SituacaoFinal.APROVADO,
                    itemConsolidado.situacao(),
                    "Aluno com média 7.0 e frequência 100% deve estar APROVADO");
        }
    }
}

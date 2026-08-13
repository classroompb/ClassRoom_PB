package org.example.classroompb.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.example.classroompb.exception.AcessoNegadoException;
import org.example.classroompb.model.Aluno;
import org.example.classroompb.model.Diario;
import org.example.classroompb.model.RegistroFrequencia;
import org.example.classroompb.model.SituacaoDiario;
import org.example.classroompb.model.Turma;
import org.example.classroompb.model.Usuario;
import org.example.classroompb.repository.FrequenciaRepository;

public class FrequenciaService {

    private final FrequenciaRepository repository;
    private final UsuarioService usuarioService;
    private final TurmaService turmaService;
    private final DiarioService diarioService;
    private List<RegistroFrequencia> registros;

    public FrequenciaService(
            FrequenciaRepository repository,
            UsuarioService usuarioService,
            TurmaService turmaService,
            DiarioService diarioService) {

        this.repository = repository;
        this.usuarioService = usuarioService;
        this.turmaService = turmaService;
        this.diarioService = diarioService;
        this.registros = repository.carregarTodos();
    }

    public RegistroFrequencia registrarFrequencia(
            String codigoDiario,
            String matriculaProfessor,
            String matriculaAluno,
            LocalDate data,
            boolean presente) {

        if (codigoDiario == null || codigoDiario.isBlank()) {
            throw new IllegalArgumentException("Código do diário não pode ser vazio.");
        }
        if (matriculaAluno == null || matriculaAluno.isBlank()) {
            throw new IllegalArgumentException("Matrícula do aluno não pode ser vazia.");
        }
        if (data == null) {
            throw new IllegalArgumentException("Data da aula não pode ser nula.");
        }

        Diario diario = diarioService.buscarPorCodigo(codigoDiario);
        if (diario == null) {
            throw new IllegalArgumentException("Diário não encontrado: " + codigoDiario);
        }
        exigirProfessorResponsavel(diario, matriculaProfessor);
        exigirDiarioEditavel(diario);

        Turma turma = diario.getTurmaAssociada();

        Usuario usuario = usuarioService.buscarPorMatricula(matriculaAluno);
        if (!(usuario instanceof Aluno)) {
            throw new IllegalArgumentException("Aluno não encontrado: " + matriculaAluno);
        }

        if (!turma.alunoJaMatriculado(matriculaAluno)) {
            throw new IllegalArgumentException(
                    "Aluno não está matriculado na turma "
                            + turma.getCodigo()
                            + ": "
                            + matriculaAluno);
        }

        if (jaRegistrado(codigoDiario, matriculaAluno, data)) {
            throw new IllegalArgumentException(
                    "Já existe registro de frequência para o aluno "
                            + matriculaAluno
                            + " na data "
                            + data
                            + ".");
        }

        RegistroFrequencia registro =
                new RegistroFrequencia(diario.getCodigo(), matriculaAluno, data, presente);

        registros.add(registro);
        repository.salvarTodos(registros);

        return registro;
    }

    public RegistroFrequencia registrarPresenca(
            String codigoDiario, String matriculaProfessor, String matriculaAluno, LocalDate data) {
        return registrarFrequencia(codigoDiario, matriculaProfessor, matriculaAluno, data, true);
    }

    public RegistroFrequencia registrarFalta(
            String codigoDiario, String matriculaProfessor, String matriculaAluno, LocalDate data) {
        return registrarFrequencia(codigoDiario, matriculaProfessor, matriculaAluno, data, false);
    }

    /** RN21/RN22: diário encerrado ou cancelado não aceita novos registros de frequência. */
    private void exigirDiarioEditavel(Diario diario) {
        if (diario.getSituacao() != SituacaoDiario.ATIVO) {
            throw new IllegalStateException(
                    "Diário " + diario.getCodigo() + " está fechado para edição de frequência.");
        }
    }

    /** Datas distintas que representam as aulas já registradas no diário. */
    public Set<LocalDate> listarDatasDeAula(String codigoDiario) {
        return listarPorDiario(codigoDiario).stream()
                .map(RegistroFrequencia::getData)
                .collect(Collectors.toSet());
    }

    /**
     * RF49: toda aula registrada deve possuir presença ou falta para cada aluno matriculado. Também
     * exige pelo menos uma aula registrada.
     */
    public boolean frequenciaCompletaNoDiario(String codigoDiario) {
        Diario diario = diarioService.buscarPorCodigo(codigoDiario);
        if (diario == null || diario.getTurmaAssociada() == null) {
            return false;
        }
        Set<LocalDate> datas = listarDatasDeAula(codigoDiario);
        if (datas.isEmpty()) {
            return false;
        }
        for (String matricula : diario.getTurmaAssociada().getAlunoMatriculados()) {
            for (LocalDate data : datas) {
                if (!jaRegistrado(codigoDiario, matricula, data)) {
                    return false;
                }
            }
        }
        return true;
    }

    private void exigirProfessorResponsavel(Diario diario, String matriculaProfessor) {
        if (matriculaProfessor == null || matriculaProfessor.isBlank()) {
            throw new IllegalArgumentException("Matrícula do professor não pode ser vazia.");
        }
        if (diario.getProfessorResponsavel() == null
                || !diario.getProfessorResponsavel()
                        .getMatricula()
                        .equalsIgnoreCase(matriculaProfessor)) {
            throw new AcessoNegadoException(
                    "Apenas o professor responsável pelo diário pode registrar frequência.");
        }
    }

    public boolean jaRegistrado(String codigoDiario, String matriculaAluno, LocalDate data) {
        return registros.stream()
                .anyMatch(
                        r ->
                                r.getCodigoDiario().equalsIgnoreCase(codigoDiario)
                                        && r.getMatriculaAluno().equalsIgnoreCase(matriculaAluno)
                                        && r.getData().equals(data));
    }

    public List<RegistroFrequencia> listarPorDiario(String codigoDiario) {
        return registros.stream()
                .filter(r -> r.getCodigoDiario().equalsIgnoreCase(codigoDiario))
                .collect(Collectors.toList());
    }

    public List<RegistroFrequencia> listarPorAluno(String codigoDiario, String matriculaAluno) {
        return registros.stream()
                .filter(r -> r.getCodigoDiario().equalsIgnoreCase(codigoDiario))
                .filter(r -> r.getMatriculaAluno().equalsIgnoreCase(matriculaAluno))
                .collect(Collectors.toList());
    }

    public long contarFaltas(String codigoDiario, String matriculaAluno) {
        return listarPorAluno(codigoDiario, matriculaAluno).stream()
                .filter(RegistroFrequencia::isFalta)
                .count();
    }

    public long contarPresencas(String codigoDiario, String matriculaAluno) {
        return listarPorAluno(codigoDiario, matriculaAluno).stream()
                .filter(RegistroFrequencia::isPresente)
                .count();
    }

    public boolean temRegistros(String codigoDiario, String matriculaAluno) {
        return !listarPorAluno(codigoDiario, matriculaAluno).isEmpty();
    }

    public double calcularPercentualFrequencia(String codigoDiario, String matriculaAluno) {

        List<RegistroFrequencia> doAluno = listarPorAluno(codigoDiario, matriculaAluno);

        if (doAluno.isEmpty()) {
            throw new IllegalArgumentException(
                    "Não há registros de frequência para o aluno "
                            + matriculaAluno
                            + " no diário "
                            + codigoDiario
                            + ".");
        }

        long presencas = doAluno.stream().filter(RegistroFrequencia::isPresente).count();

        return (presencas * 100.0) / doAluno.size();
    }

    /**
     * RF46: reúne os registros de frequência do aluno em todos os diários de uma turma.
     *
     * <p>Uma turma pode ter N diários (1 Turma → N Diários), então "a frequência do aluno na turma"
     * é a soma dos registros de cada diário dela. Este método é privado de propósito: quem está
     * fora do {@code FrequenciaService} (ex.: {@code AvaliacaoService}) não precisa saber que turma
     * e diário são coisas diferentes — só usa {@link #temRegistrosNaTurma(String, String)} e {@link
     * #calcularPercentualDaTurma(String, String)}, que escondem esse detalhe.
     */
    private List<RegistroFrequencia> listarPorTurma(String codigoTurma, String matriculaAluno) {
        List<Diario> diarios = diarioService.listarDiariosPorTurma(codigoTurma);
        List<RegistroFrequencia> registrosDaTurma = new ArrayList<>();
        for (Diario diario : diarios) {
            registrosDaTurma.addAll(listarPorAluno(diario.getCodigo(), matriculaAluno));
        }
        return registrosDaTurma;
    }

    /**
     * RF46: indica se o aluno tem pelo menos um registro de frequência em algum diário da turma. É
     * o que o {@code AvaliacaoService} usa para decidir se deriva a frequência dos registros de
     * aula ou se usa o percentual informado manualmente (RF32/RF33).
     */
    public boolean temRegistrosNaTurma(String codigoTurma, String matriculaAluno) {
        return !listarPorTurma(codigoTurma, matriculaAluno).isEmpty();
    }

    /**
     * RF46: percentual de presença do aluno (0 a 100), agregando os registros de todos os diários
     * da turma. É o número que alimenta a RN08 e a RN12 no cálculo da situação final (RF33).
     *
     * @throws IllegalArgumentException se não houver nenhum registro do aluno em nenhum diário da
     *     turma. Checar antes com {@link #temRegistrosNaTurma(String, String)}.
     */
    public double calcularPercentualDaTurma(String codigoTurma, String matriculaAluno) {
        List<RegistroFrequencia> registrosDaTurma = listarPorTurma(codigoTurma, matriculaAluno);

        if (registrosDaTurma.isEmpty()) {
            throw new IllegalArgumentException(
                    "Não há registros de frequência para o aluno "
                            + matriculaAluno
                            + " na turma "
                            + codigoTurma
                            + ".");
        }

        long presencas = registrosDaTurma.stream().filter(RegistroFrequencia::isPresente).count();

        return (presencas * 100.0) / registrosDaTurma.size();
    }
}

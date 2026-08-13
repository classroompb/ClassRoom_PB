package org.example.classroompb.service;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.example.classroompb.exception.AcessoNegadoException;
import org.example.classroompb.exception.ChoqueDeHorarioException;
import org.example.classroompb.model.Diario;
import org.example.classroompb.model.Professor;
import org.example.classroompb.model.SituacaoDiario;
import org.example.classroompb.model.Turma;
import org.example.classroompb.model.Usuario;
import org.example.classroompb.repository.DiarioRepository;

public class DiarioService {

    private final DiarioRepository repository;
    private final TurmaService turmaService;
    private final UsuarioService usuarioService;
    private List<Diario> diarios;
    private FrequenciaService frequenciaService;
    private AvaliacaoDiarioService avaliacaoDiarioService;
    private AvaliacaoService avaliacaoService;

    public DiarioService(
            DiarioRepository repository, TurmaService turmaService, UsuarioService usuarioService) {
        this.repository = repository;
        this.turmaService = turmaService;
        this.usuarioService = usuarioService;
        this.diarios = repository.carregarTodos();
    }

    /**
     * RF44: Cadastro de Diários (Coordenador cadastra diários para uma turma). Validates if Turma
     * and Professor exist before creating the Diario.
     */
    public Diario cadastrarDiario(
            String codigoTurma,
            String descricao,
            String matriculaProfessor,
            String horario,
            String sala,
            int cargaHoraria) {
        return cadastrarDiario(
                null, codigoTurma, descricao, matriculaProfessor, horario, sala, cargaHoraria);
    }

    /**
     * RF44 / RF45: Cadastro de Diário com código explícito ou auto-gerado. RF12: Valida choque de
     * horário do professor.
     */
    public Diario cadastrarDiario(
            String codigoDiario,
            String codigoTurma,
            String descricao,
            String matriculaProfessor,
            String horario,
            String sala,
            int cargaHoraria) {

        if (codigoTurma == null || codigoTurma.isBlank()) {
            throw new IllegalArgumentException("Código da turma não pode ser vazio.");
        }
        Turma turma = turmaService.buscarPorCodigo(codigoTurma);
        if (turma == null) {
            throw new IllegalArgumentException("Turma não encontrada: " + codigoTurma);
        }

        if (matriculaProfessor == null || matriculaProfessor.isBlank()) {
            throw new IllegalArgumentException("Matrícula do professor não pode ser vazia.");
        }
        Usuario usuario = usuarioService.buscarPorMatricula(matriculaProfessor);
        if (!(usuario instanceof Professor)) {
            throw new IllegalArgumentException("Professor não encontrado: " + matriculaProfessor);
        }
        Professor professor = (Professor) usuario;

        if (horario == null || horario.isBlank()) {
            throw new IllegalArgumentException("Horário não pode ser vazio.");
        }
        if (sala == null || sala.isBlank()) {
            throw new IllegalArgumentException("Sala não pode ser vazia.");
        }
        if (cargaHoraria <= 0) {
            throw new IllegalArgumentException("Carga horária deve ser maior que zero.");
        }

        // RF12: Valida choque de horário para o mesmo professor (lança ChoqueDeHorarioException se
        // houver conflito)
        validarHorarioProfessor(professor, horario);

        String idFinal =
                (codigoDiario != null && !codigoDiario.isBlank())
                        ? codigoDiario
                        : UUID.randomUUID().toString();

        Diario diario =
                new Diario(
                        idFinal,
                        turma,
                        descricao,
                        professor,
                        horario,
                        sala,
                        cargaHoraria,
                        SituacaoDiario.ATIVO);

        diarios.add(diario);
        repository.salvarTodos(diarios);
        return diario;
    }

    /** RF12 (Refatorado): Valida se o professor já possui diário ativo com horário conflitante. */
    private void validarHorarioProfessor(Professor professor, String horarioNovo) {
        List<Diario> diariosProfessor = listarDiariosPorProfessor(professor.getMatricula());
        for (Diario d : diariosProfessor) {
            if (d.getSituacao() == SituacaoDiario.ATIVO
                    && horarioConflita(d.getHorario(), horarioNovo)) {
                throw new ChoqueDeHorarioException(
                        "Professor possui conflito de horário no diário "
                                + d.getCodigo()
                                + " ("
                                + d.getHorario()
                                + "). (RF12)");
            }
        }
    }

    /**
     * RF12: Lógica de verificação de choque de horários. Suporta tanto formato de faixa de tempo
     * (HH:mm-HH:mm) quanto código CLI (ex: "24M12").
     */
    public boolean horarioConflita(String horario1, String horario2) {
        if (horario1 == null || horario2 == null) {
            return false;
        }
        String h1 = horario1.trim();
        String h2 = horario2.trim();

        if (h1.equalsIgnoreCase(h2)) {
            return true;
        }

        if (h1.contains("-") && h2.contains("-")) {
            try {
                LocalTime inicio1 = LocalTime.parse(h1.split("-")[0].trim());
                LocalTime fim1 = LocalTime.parse(h1.split("-")[1].trim());
                LocalTime inicio2 = LocalTime.parse(h2.split("-")[0].trim());
                LocalTime fim2 = LocalTime.parse(h2.split("-")[1].trim());

                return !(fim1.compareTo(inicio2) <= 0 || fim2.compareTo(inicio1) <= 0);
            } catch (Exception ignored) {
            }
        }

        return checarConflitoCLI(h1, h2);
    }

    private boolean checarConflitoCLI(String h1, String h2) {
        Pattern pattern = Pattern.compile("^([1-7]+)([MTNmtn])([1-6]+)$");
        Matcher m1 = pattern.matcher(h1);
        Matcher m2 = pattern.matcher(h2);

        if (m1.matches() && m2.matches()) {
            String dias1 = m1.group(1);
            String turno1 = m1.group(2).toUpperCase();
            String slots1 = m1.group(3);

            String dias2 = m2.group(1);
            String turno2 = m2.group(2).toUpperCase();
            String slots2 = m2.group(3);

            if (!turno1.equals(turno2)) {
                return false;
            }

            boolean mesmoDia = false;
            for (char c : dias1.toCharArray()) {
                if (dias2.indexOf(c) != -1) {
                    mesmoDia = true;
                    break;
                }
            }

            boolean mesmoSlot = false;
            for (char c : slots1.toCharArray()) {
                if (slots2.indexOf(c) != -1) {
                    mesmoSlot = true;
                    break;
                }
            }

            return mesmoDia && mesmoSlot;
        }

        return false;
    }

    /** RF45: Retorna todos os diários associados a uma determinada turma (1 Turma -> N Diários). */
    public List<Diario> listarDiariosPorTurma(String codigoTurma) {
        if (codigoTurma == null) {
            return new ArrayList<>();
        }
        return diarios.stream()
                .filter(
                        d ->
                                d.getTurmaAssociada() != null
                                        && d.getTurmaAssociada()
                                                .getCodigo()
                                                .equalsIgnoreCase(codigoTurma))
                .collect(Collectors.toList());
    }

    /**
     * RF45: Retorna todos os diários associados a um determinado professor (1 Professor -> N
     * Diários).
     */
    public List<Diario> listarDiariosPorProfessor(String matriculaProfessor) {
        if (matriculaProfessor == null) {
            return new ArrayList<>();
        }
        return diarios.stream()
                .filter(
                        d ->
                                d.getProfessorResponsavel() != null
                                        && d.getProfessorResponsavel()
                                                .getMatricula()
                                                .equalsIgnoreCase(matriculaProfessor))
                .collect(Collectors.toList());
    }

    /** RF51: coordenador consulta todos os diários pertencentes a uma turma. */
    public List<Diario> consultarDiariosDaTurma(Usuario usuarioLogado, String codigoTurma) {
        exigirPerfil(usuarioLogado, org.example.classroompb.model.TipoUsuario.COORDENADOR);
        if (turmaService.buscarPorCodigo(codigoTurma) == null) {
            throw new IllegalArgumentException("Turma não encontrada: " + codigoTurma);
        }
        return listarDiariosPorTurma(codigoTurma);
    }

    /** RF51: professor visualiza exclusivamente os diários sob sua responsabilidade. */
    public List<Diario> consultarDiariosDoProfessor(Usuario usuarioLogado) {
        exigirPerfil(usuarioLogado, org.example.classroompb.model.TipoUsuario.PROFESSOR);
        return listarDiariosPorProfessor(usuarioLogado.getMatricula());
    }

    /** RF51: aluno visualiza os diários das turmas em que está matriculado. */
    public List<Diario> consultarDiariosDoAluno(Usuario usuarioLogado) {
        exigirPerfil(usuarioLogado, org.example.classroompb.model.TipoUsuario.ALUNO);
        return diarios.stream()
                .filter(d -> d.getTurmaAssociada() != null)
                .filter(d -> d.getTurmaAssociada().alunoJaMatriculado(usuarioLogado.getMatricula()))
                .collect(Collectors.toList());
    }

    private void exigirPerfil(
            Usuario usuarioLogado, org.example.classroompb.model.TipoUsuario perfilEsperado) {
        if (usuarioLogado == null || usuarioLogado.getTipo() != perfilEsperado) {
            throw new AcessoNegadoException("Usuário sem permissão para realizar esta consulta.");
        }
    }

    /** Configura as dependências usadas exclusivamente pelo fechamento do diário (RF49). */
    public void configurarFechamento(
            FrequenciaService frequenciaService,
            AvaliacaoDiarioService avaliacaoDiarioService,
            AvaliacaoService avaliacaoService) {
        this.frequenciaService = frequenciaService;
        this.avaliacaoDiarioService = avaliacaoDiarioService;
        this.avaliacaoService = avaliacaoService;
    }

    /** RF11: alterações de professor, horário, sala e carga horária pertencem ao diário. */
    public Diario alterarDiario(
            String codigoDiario,
            String matriculaProfessorResponsavel,
            String novaMatriculaProfessor,
            String novoHorario,
            String novaSala,
            Integer novaCargaHoraria) {
        Diario diario = exigirDiario(codigoDiario);
        exigirProfessorResponsavel(diario, matriculaProfessorResponsavel);
        exigirAtivo(diario);

        if (novaMatriculaProfessor != null && !novaMatriculaProfessor.isBlank()) {
            Usuario usuario = usuarioService.buscarPorMatricula(novaMatriculaProfessor);
            if (!(usuario instanceof Professor professor)) {
                throw new IllegalArgumentException(
                        "Professor não encontrado: " + novaMatriculaProfessor);
            }
            validarHorarioProfessor(
                    professor,
                    novoHorario != null && !novoHorario.isBlank()
                            ? novoHorario
                            : diario.getHorario());
            diario.setProfessorResponsavel(professor);
        }
        if (novoHorario != null && !novoHorario.isBlank()) {
            diario.setHorario(novoHorario);
        }
        if (novaSala != null && !novaSala.isBlank()) {
            diario.setSala(novaSala);
        }
        if (novaCargaHoraria != null) {
            if (novaCargaHoraria <= 0) {
                throw new IllegalArgumentException("Carga horária deve ser maior que zero.");
            }
            diario.setCargaHoraria(novaCargaHoraria);
        }
        repository.salvarTodos(diarios);
        return diario;
    }

    /** RF49: professor declara que todas as aulas previstas para o diário foram concluídas. */
    public void marcarAulasComoConcluidas(String codigoDiario, String matriculaProfessor) {
        Diario diario = exigirDiario(codigoDiario);
        exigirProfessorResponsavel(diario, matriculaProfessor);
        exigirAtivo(diario);
        diario.setAulasConcluidas(true);
        repository.salvarTodos(diarios);
    }

    /**
     * RF49: encerra o diário somente quando aulas, frequência, avaliações e notas estiverem
     * completas. Após a transição para ENCERRADO, os serviços de frequência, avaliações e notas
     * bloqueiam novas edições (RN21/RN22/RN23).
     */
    public Diario fecharDiario(String codigoDiario, String matriculaProfessor) {
        Diario diario = exigirDiario(codigoDiario);
        exigirProfessorResponsavel(diario, matriculaProfessor);
        exigirAtivo(diario);
        exigirServicosDeFechamentoConfigurados();

        if (!diario.isAulasConcluidas()) {
            throw new IllegalStateException(
                    "Não é possível fechar: as aulas não foram concluídas.");
        }
        if (!frequenciaService.frequenciaCompletaNoDiario(codigoDiario)) {
            throw new IllegalStateException(
                    "Não é possível fechar: a frequência está incompleta ou não há aulas registradas.");
        }
        if (!avaliacaoDiarioService.possuiAvaliacoes(codigoDiario)) {
            throw new IllegalStateException(
                    "Não é possível fechar: o diário não possui avaliações cadastradas.");
        }
        if (!avaliacaoService.notasCompletasNoDiario(codigoDiario)) {
            throw new IllegalStateException(
                    "Não é possível fechar: existem avaliações sem nota para algum aluno.");
        }

        diario.setSituacao(SituacaoDiario.ENCERRADO);
        repository.salvarTodos(diarios);
        return diario;
    }

    /** RN15: uma turma não pode ser finalizada sem possuir pelo menos um diário. */
    public void exigirAoMenosUmDiarioNaTurma(String codigoTurma) {
        if (listarDiariosPorTurma(codigoTurma).isEmpty()) {
            throw new IllegalStateException(
                    "A turma " + codigoTurma + " deve possuir pelo menos um diário. (RN15)");
        }
    }

    private Diario exigirDiario(String codigoDiario) {
        Diario diario = buscarPorCodigo(codigoDiario);
        if (diario == null) {
            throw new IllegalArgumentException("Diário não encontrado: " + codigoDiario);
        }
        return diario;
    }

    private void exigirAtivo(Diario diario) {
        if (diario.getSituacao() != SituacaoDiario.ATIVO) {
            throw new IllegalStateException(
                    "Diário " + diario.getCodigo() + " não está ativo para edição.");
        }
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
                    "Apenas o professor responsável pode alterar ou fechar o diário.");
        }
    }

    private void exigirServicosDeFechamentoConfigurados() {
        if (frequenciaService == null
                || avaliacaoDiarioService == null
                || avaliacaoService == null) {
            throw new IllegalStateException(
                    "Serviços acadêmicos não configurados para o fechamento do diário.");
        }
    }

    public Diario buscarPorCodigo(String codigo) {
        if (codigo == null) {
            return null;
        }
        return diarios.stream()
                .filter(d -> d.getCodigo().equalsIgnoreCase(codigo))
                .findFirst()
                .orElse(null);
    }

    public List<Diario> listarTodos() {
        return new ArrayList<>(diarios);
    }
}

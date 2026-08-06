package org.example.classroompb.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import org.example.classroompb.dto.AlunoMatriculadoDTO;
import org.example.classroompb.dto.OcupacaoVagasDTO;
import org.example.classroompb.exception.AcessoNegadoException;
import org.example.classroompb.model.*;
import org.example.classroompb.repository.DiarioRepository;
import org.example.classroompb.repository.TurmaRepository;

public class TurmaService {

    private final TurmaRepository repository;
    private List<Turma> turmas;
    private final UsuarioService usuarioService;
    private final DisciplinaService disciplinaService;
    private DiarioService diarioService;

    public TurmaService(
            TurmaRepository repository,
            UsuarioService usuarioService,
            DisciplinaService disciplinaService) {
        this.repository = repository;
        this.usuarioService = usuarioService;
        this.disciplinaService = disciplinaService;
        this.turmas = repository.carregarTodos();
    }

    public TurmaService(
            TurmaRepository repository,
            UsuarioService usuarioService,
            DisciplinaService disciplinaService,
            DiarioService diarioService) {
        this(repository, usuarioService, disciplinaService);
        this.diarioService = diarioService;
    }

    public void setDiarioService(DiarioService diarioService) {
        this.diarioService = diarioService;
    }

    private DiarioService getDiarioService() {
        if (diarioService == null) {
            diarioService =
                    new DiarioService(
                            new DiarioRepository() {
                                private final List<Diario> inMemory = new ArrayList<>();

                                @Override
                                public List<Diario> carregarTodos() {
                                    return new ArrayList<>(inMemory);
                                }

                                @Override
                                public void salvarTodos(List<Diario> diarios) {
                                    inMemory.clear();
                                    inMemory.addAll(diarios);
                                }
                            },
                            this,
                            usuarioService);
        }
        return diarioService;
    }

    private String getHorarioDaTurma(Turma turma) {
        if (turma == null) {
            return null;
        }
        DiarioService ds = getDiarioService();
        List<Diario> diarios = ds.listarDiariosPorTurma(turma.getCodigo());
        if (!diarios.isEmpty()) {
            return diarios.get(0).getHorario();
        }
        return null;
    }

    /**
     * RF10 (Refatorado - RF11): O coordenador deve poder ofertar turmas para uma disciplina em um
     * período letivo. A Turma agora representa a oferta da disciplina e mantém apenas o limite de
     * vagas (além da disciplina e período).
     */
    public Turma ofertarTurma(
            String codigoDisciplina, PeriodoLetivo periodoLetivo, int limiteVagas) {

        validarCamposOferta(codigoDisciplina, periodoLetivo, limiteVagas);

        Disciplina disciplina = disciplinaService.buscarPorCodigo(codigoDisciplina);
        if (disciplina == null) {
            throw new IllegalArgumentException("Disciplina não encontrada: " + codigoDisciplina);
        }

        String codigoTurma = gerarCodigoTurma(codigoDisciplina, periodoLetivo);

        Turma turma = new Turma(codigoTurma, disciplina, periodoLetivo, limiteVagas);
        turmas.add(turma);
        repository.salvarTodos(turmas);

        return turma;
    }

    /** Método sobrecarregado para manter compatibilidade com chamadas intermediárias. */
    public Turma ofertarTurma(
            String codigoDisciplina,
            PeriodoLetivo periodoLetivo,
            int limiteVagas,
            String horario,
            String sala) {
        if (horario == null || horario.isBlank()) {
            throw new IllegalArgumentException("Horário não pode ser vazio.");
        }
        if (sala == null || sala.isBlank()) {
            throw new IllegalArgumentException("Sala não pode ser vazia.");
        }
        return ofertarTurma(codigoDisciplina, periodoLetivo, limiteVagas);
    }

    /**
     * Método sobrecarregado para manter a retrocompatibilidade com o RF10/RF11/RF12/RF13 legado. //
     * TODO: Refatorar chamadas antigas para utilizar ofertarTurma sem professor e cadastrar o
     * professor via DiarioService (RF44/RF45).
     */
    public Turma ofertarTurma(
            String codigoDisciplina,
            String matriculaProfessor,
            PeriodoLetivo periodoLetivo,
            int limiteVagas,
            String horario,
            String sala) {

        if (matriculaProfessor == null || matriculaProfessor.isBlank()) {
            throw new IllegalArgumentException("Matrícula do professor não pode ser vazia.");
        }

        if (horario == null || horario.isBlank()) {
            throw new IllegalArgumentException("Horário não pode ser vazio.");
        }

        if (sala == null || sala.isBlank()) {
            throw new IllegalArgumentException("Sala não pode ser vazia.");
        }

        Usuario usuarioTemp = usuarioService.buscarPorMatricula(matriculaProfessor);
        if (!(usuarioTemp instanceof Professor)) {
            throw new IllegalArgumentException("Professor não encontrado: " + matriculaProfessor);
        }

        Turma turma = ofertarTurma(codigoDisciplina, periodoLetivo, limiteVagas);

        DiarioService ds = getDiarioService();
        int carga =
                (turma.getDisciplina() != null && turma.getDisciplina().getCargaHoraria() > 0)
                        ? turma.getDisciplina().getCargaHoraria()
                        : 60;

        ds.cadastrarDiario(
                turma.getCodigo(),
                "Diário de " + turma.getDisciplina().getNome(),
                matriculaProfessor,
                horario,
                sala,
                carga);

        return turma;
    }

    /**
     * RN03: Uma turma não pode ultrapassar o número máximo de vagas RN01: Um aluno não pode se
     * matricular duas vezes na mesma turma
     */
    public void matricularAluno(String codigoTurma, String matriculaAluno) {
        Turma turma = buscarPorCodigo(codigoTurma);
        if (turma == null) {
            throw new IllegalArgumentException("Turma não encontrada: " + codigoTurma);
        }

        // Valida aluno existe
        Usuario usuario = usuarioService.buscarPorMatricula(matriculaAluno);
        if (!(usuario instanceof Aluno)) {
            throw new IllegalArgumentException("Aluno não encontrado: " + matriculaAluno);
        }

        // RN01: Verifica se aluno já está matriculado
        if (turma.alunoJaMatriculado(matriculaAluno)) {
            throw new IllegalArgumentException("Aluno já está matriculado nesta turma. (RN01)");
        }

        // RN02: Verifica conflitos de horários com os diários do aluno
        String horarioTurma = getHorarioDaTurma(turma);
        if (horarioTurma != null) {
            validarConflitosHorario(matriculaAluno, horarioTurma);
        }

        // RN04 + RN05: Valida pré-requisitos
        validarPreRequisitos(matriculaAluno, turma.getDisciplina());

        // RN03: Valida limite de vagas
        if (!turma.temVagasDisponiveis()) {
            throw new IllegalArgumentException("Turma sem vagas disponíveis. (RN03)");
        }

        turma.matricularAluno(matriculaAluno);
        repository.salvarTodos(turmas);
    }

    /**
     * RN01: Cancela matrícula de aluno em turma RF22: O aluno deve poder cancelar matrícula dentro
     * do período permitido
     */
    public void cancelarMatricula(String codigoTurma, String matriculaAluno) {
        Turma turma = buscarPorCodigo(codigoTurma);
        if (turma == null) {
            throw new IllegalArgumentException("Turma não encontrada: " + codigoTurma);
        }

        // RF22: Validar se cancelamento está dentro do período permitido
        PeriodoLetivo periodo = turma.getPeriodoLetivo();
        if (periodo != null && !periodo.permiteCancelamento()) {
            throw new IllegalArgumentException(
                    "Cancelamento de matrícula não é permitido fora do prazo. (RF22)");
        }

        turma.cancelarMatricula(matriculaAluno);

        // RF24: Ao liberar uma vaga, o sistema chama automaticamente o próximo
        // aluno da lista de espera (respeitando a ordem de solicitação - RF25).
        promoverDaListaDeEspera(turma);

        repository.salvarTodos(turmas);
    }

    private List<String> promoverDaListaDeEspera(Turma turma) {
        List<String> promovidos = new ArrayList<>();
        while (turma.temVagasDisponiveis() && turma.getTotalEmEspera() > 0) {
            String promovido = turma.promoverDaEspera();
            if (promovido == null) {
                break;
            }
            promovidos.add(promovido);
        }
        return promovidos;
    }

    public List<String> chamarProximosDaListaDeEspera(String codigoTurma) {
        Turma turma = buscarPorCodigo(codigoTurma);
        if (turma == null) {
            throw new IllegalArgumentException("Turma não encontrada: " + codigoTurma);
        }
        List<String> promovidos = promoverDaListaDeEspera(turma);
        if (!promovidos.isEmpty()) {
            repository.salvarTodos(turmas);
        }
        return promovidos;
    }

    public List<String> listarListaDeEspera(String codigoTurma) {
        Turma turma = buscarPorCodigo(codigoTurma);
        if (turma == null) {
            throw new IllegalArgumentException("Turma não encontrada: " + codigoTurma);
        }
        return turma.getAlunosEmEspera();
    }

    public List<ItemListaEspera> visualizarListaDeEspera(String codigoTurma) {
        Turma turma = buscarPorCodigo(codigoTurma);
        if (turma == null) {
            throw new IllegalArgumentException("Turma não encontrada: " + codigoTurma);
        }

        List<ItemListaEspera> itens = new ArrayList<>();
        List<String> fila = turma.getAlunosEmEspera();
        for (int i = 0; i < fila.size(); i++) {
            String matricula = fila.get(i);
            Usuario usuario = usuarioService.buscarPorMatricula(matricula);
            String nome = (usuario != null) ? usuario.getNome() : "(aluno não encontrado)";
            itens.add(new ItemListaEspera(i + 1, matricula, nome));
        }
        return itens;
    }

    public List<Turma> listarTurmasComListaDeEspera() {
        return turmas.stream().filter(t -> t.getTotalEmEspera() > 0).collect(Collectors.toList());
    }

    private void validarConflitosHorario(String matriculaAluno, String horarioNova) {
        if (horarioNova == null || horarioNova.isBlank()) return;
        List<Turma> turmasDoAluno =
                turmas.stream()
                        .filter(t -> t.alunoJaMatriculado(matriculaAluno))
                        .collect(Collectors.toList());

        for (Turma turmaExistente : turmasDoAluno) {
            String horarioExistente = getHorarioDaTurma(turmaExistente);
            if (horarioExistente != null && horarioConflita(horarioExistente, horarioNova)) {
                throw new IllegalArgumentException(
                        "Aluno possui conflito de horário com turma "
                                + turmaExistente.getCodigo()
                                + " ("
                                + horarioExistente
                                + "). (RN02)");
            }
        }
    }

    private void validarPreRequisitos(String matriculaAluno, Disciplina disciplina) {
        List<String> preRequisitos = disciplina.getPreRequisitos();

        if (preRequisitos == null || preRequisitos.isEmpty()) {
            return;
        }

        throw new IllegalArgumentException(
                "Aluno não cumpriu os pré-requisitos da disciplina: "
                        + disciplina.getNome()
                        + ". Pré-requisitos: "
                        + preRequisitos
                        + ". (RN05)");
    }

    public void validarNota(double nota) {
        if (nota < 0 || nota > 10) {
            throw new IllegalArgumentException("Nota deve estar entre 0 e 10. (RN07)");
        }
    }

    public boolean verificarAprovacaoFrequencia(int frequenciaMinutos, int aulas_Totais) {
        double percentual = (frequenciaMinutos * 100.0) / aulas_Totais;
        return percentual >= 75.0;
    }

    public String calcularSituacaoAluno(double media, double frequenciaPercentual) {
        if (frequenciaPercentual < 75.0) {
            return "REPROVADO_POR_FALTA";
        }
        if (media >= 7.0) {
            return "APROVADO";
        }
        if (media >= 4.0 && media < 7.0) {
            return "RECUPERACAO";
        }
        return "REPROVADO_POR_NOTA";
    }

    private void validarCamposOferta(
            String codigoDisciplina, PeriodoLetivo periodoLetivo, int limiteVagas) {
        if (codigoDisciplina == null || codigoDisciplina.isBlank()) {
            throw new IllegalArgumentException("Código da disciplina não pode ser vazio.");
        }
        if (periodoLetivo == null) {
            throw new IllegalArgumentException("Período letivo não pode ser nulo.");
        }
        if (limiteVagas <= 0) {
            throw new IllegalArgumentException("Limite de vagas deve ser maior que zero.");
        }
    }

    private String gerarCodigoTurma(String codigoDisciplina, PeriodoLetivo periodoLetivo) {
        long contagem =
                turmas.stream()
                        .filter(
                                t ->
                                        t.getDisciplina().getCodigo().equals(codigoDisciplina)
                                                && t.getPeriodoLetivo()
                                                        .getIdentificador()
                                                        .equals(periodoLetivo.getIdentificador()))
                        .count();

        return codigoDisciplina
                + "-"
                + periodoLetivo.getIdentificador()
                + "-"
                + String.format("%02d", contagem + 1);
    }

    private boolean horarioConflita(String horario1, String horario2) {
        return getDiarioService().horarioConflita(horario1, horario2);
    }

    public Turma buscarPorCodigo(String codigo) {
        return turmas.stream()
                .filter(t -> t.getCodigo().equalsIgnoreCase(codigo))
                .findFirst()
                .orElse(null);
    }

    public List<Turma> listarTurmasPorDisciplina(String codigoDisciplina) {
        return turmas.stream()
                .filter(t -> t.getDisciplina().getCodigo().equals(codigoDisciplina))
                .collect(Collectors.toList());
    }

    public List<Turma> listarTurmasPorPeriodo(PeriodoLetivo periodoLetivo) {
        return turmas.stream()
                .filter(
                        t ->
                                t.getPeriodoLetivo()
                                        .getIdentificador()
                                        .equals(periodoLetivo.getIdentificador()))
                .collect(Collectors.toList());
    }

    /**
     * // TODO: Refatorar este método para utilizar
     * DiarioService.listarDiariosPorProfessor(matriculaProfessor).
     */
    public List<Turma> listarTurmasPorProfessor(String matriculaProfessor) {
        DiarioService ds = getDiarioService();
        return ds.listarDiariosPorProfessor(matriculaProfessor).stream()
                .map(Diario::getTurmaAssociada)
                .filter(t -> t != null)
                .distinct()
                .collect(Collectors.toList());
    }

    public List<Turma> listarTodasAsTurmas() {
        return new ArrayList<>(turmas);
    }

    public List<Turma> consultarTurmasDisponiveis() {
        return turmas.stream().filter(Turma::temVagasDisponiveis).collect(Collectors.toList());
    }

    public List<Turma> consultarTurmasDisponiveisPorPeriodo(String identificadorPeriodo) {
        if (identificadorPeriodo == null || identificadorPeriodo.isBlank()) {
            throw new IllegalArgumentException("Periodo letivo deve ser informado.");
        }

        return turmas.stream()
                .filter(Turma::temVagasDisponiveis)
                .filter(
                        t ->
                                t.getPeriodoLetivo()
                                        .getIdentificador()
                                        .equalsIgnoreCase(identificadorPeriodo))
                .collect(Collectors.toList());
    }

    public void solicitarMatricula(String codigoTurma, String matriculaAluno) {
        Turma turma = buscarPorCodigo(codigoTurma);
        if (turma == null) {
            throw new IllegalArgumentException("Turma não encontrada: " + codigoTurma);
        }

        Usuario usuario = usuarioService.buscarPorMatricula(matriculaAluno);
        if (!(usuario instanceof Aluno)) {
            throw new IllegalArgumentException("Aluno não encontrado: " + matriculaAluno);
        }

        if (turma.alunoJaMatriculado(matriculaAluno)) {
            throw new IllegalArgumentException("Aluno já está matriculado nesta turma. (RN01)");
        }

        String horarioTurma = getHorarioDaTurma(turma);
        if (horarioTurma != null) {
            validarConflitosHorario(matriculaAluno, horarioTurma);
        }
        validarPreRequisitos(matriculaAluno, turma.getDisciplina());

        if (turma.temVagasDisponiveis()) {
            turma.matricularAluno(matriculaAluno);
        } else {
            turma.adicionarAlunoEmEspera(matriculaAluno);
        }

        repository.salvarTodos(turmas);
    }

    public boolean verificarVagasDisponiveis(String codigoTurma) {
        Turma turma = buscarPorCodigo(codigoTurma);
        if (turma == null) {
            throw new IllegalArgumentException("Turma nao encontrada: " + codigoTurma);
        }
        return turma.temVagasDisponiveis();
    }

    public int consultarQuantidadeVagasDisponiveis(String codigoTurma) {
        Turma turma = buscarPorCodigo(codigoTurma);
        if (turma == null) {
            throw new IllegalArgumentException("Turma nao encontrada: " + codigoTurma);
        }
        return turma.getVagasDisponiveis();
    }

    public int obterPosicaoEmEspera(String codigoTurma, String matriculaAluno) {
        Turma turma = buscarPorCodigo(codigoTurma);
        if (turma == null) {
            throw new IllegalArgumentException("Turma não encontrada: " + codigoTurma);
        }
        return turma.obterPosicaoEmEspera(matriculaAluno);
    }

    public int consultarQuantidadeEmEspera(String codigoTurma) {
        Turma turma = buscarPorCodigo(codigoTurma);
        if (turma == null) {
            throw new IllegalArgumentException("Turma não encontrada: " + codigoTurma);
        }
        return turma.getTotalEmEspera();
    }

    public void removerDaEspera(String codigoTurma, String matriculaAluno) {
        Turma turma = buscarPorCodigo(codigoTurma);
        if (turma == null) {
            throw new IllegalArgumentException("Turma não encontrada: " + codigoTurma);
        }
        turma.removerDaEspera(matriculaAluno);
        repository.salvarTodos(turmas);
    }

    public Turma obterTurma(String codigoTurma) {
        Turma turma = buscarPorCodigo(codigoTurma);
        if (turma == null) {
            throw new IllegalArgumentException("Turma não encontrada: " + codigoTurma);
        }
        return turma;
    }

    public Turma alterarTurma(
            String codigoTurma,
            String novaMatriculaProfessor,
            Integer novoLimiteVagas,
            String novoHorario,
            String novaSala) {

        Turma turma = buscarPorCodigo(codigoTurma);
        if (turma == null) {
            throw new IllegalArgumentException("Turma não encontrada: " + codigoTurma);
        }

        if (turma.getPeriodoLetivo().getStatus() != StatusPeriodoLetivo.INATIVO) {
            throw new IllegalStateException(
                    "Não é possível alterar turma após o início das aulas.");
        }

        if (novaMatriculaProfessor != null && !novaMatriculaProfessor.isBlank()) {
            // TODO: Refatorar alteração de professor de turma para
            // DiarioService.alterarProfessorDoDiario(...)
            Usuario u = usuarioService.buscarPorMatricula(novaMatriculaProfessor);
            if (!(u instanceof Professor)) {
                throw new IllegalArgumentException(
                        "Professor não encontrado: " + novaMatriculaProfessor);
            }
            DiarioService ds = getDiarioService();
            List<Diario> diarios = ds.listarDiariosPorTurma(codigoTurma);
            for (Diario d : diarios) {
                String horTarget = getHorarioDaTurma(turma);
                ds.listarDiariosPorProfessor(novaMatriculaProfessor)
                        .forEach(
                                dp -> {
                                    if (!dp.getCodigoTurma().equals(codigoTurma)
                                            && dp.getSituacao() == SituacaoDiario.ATIVO
                                            && horTarget != null
                                            && horarioConflita(dp.getHorario(), horTarget)) {
                                        throw new IllegalArgumentException(
                                                "Professor possui conflito de horário com turma "
                                                        + dp.getCodigoTurma()
                                                        + ". (RN06)");
                                    }
                                });
                d.setProfessorResponsavel((Professor) u);
            }
        }

        if (novoLimiteVagas != null && novoLimiteVagas > 0) {
            turma.ajustarLimiteVagas(novoLimiteVagas);
            promoverDaListaDeEspera(turma);
        }

        if (novoHorario != null && !novoHorario.isBlank()) {
            DiarioService ds = getDiarioService();
            for (Diario d : ds.listarDiariosPorTurma(codigoTurma)) {
                d.setHorario(novoHorario);
            }
        }

        if (novaSala != null && !novaSala.isBlank()) {
            DiarioService ds = getDiarioService();
            for (Diario d : ds.listarDiariosPorTurma(codigoTurma)) {
                d.setSala(novaSala);
            }
        }

        repository.salvarTodos(turmas);
        return turma;
    }

    public void cancelarTurma(String codigoTurma) {

        Turma turma = buscarPorCodigo(codigoTurma);
        if (turma == null) {
            throw new IllegalArgumentException("Turma não encontrada: " + codigoTurma);
        }

        if (turma.getPeriodoLetivo().getStatus() != StatusPeriodoLetivo.INATIVO) {
            throw new IllegalStateException(
                    "Não é possível cancelar turma após o início das aulas.");
        }

        turmas.remove(turma);
        repository.salvarTodos(turmas);
    }

    public void salvarTodas() {
        repository.salvarTodos(turmas);
    }

    public List<AlunoMatriculadoDTO> obterAlunosMatriculadosPorTurma(
            String codigoTurma, Usuario usuarioLogado) {
        if (usuarioLogado == null || usuarioLogado.getTipo() != TipoUsuario.COORDENADOR) {
            throw new AcessoNegadoException(
                    "Acesso negado: apenas coordenadores podem gerar este relatório.");
        }

        if (codigoTurma == null || codigoTurma.trim().isEmpty()) {
            throw new IllegalArgumentException("Código da turma não pode ser vazio.");
        }

        Turma turma = buscarPorCodigo(codigoTurma);
        if (turma == null) {
            throw new IllegalArgumentException("Turma não encontrada: " + codigoTurma);
        }

        List<String> matriculas = turma.getAlunoMatriculados();
        List<AlunoMatriculadoDTO> alunosDTO = new ArrayList<>();

        for (String matricula : matriculas) {
            Usuario aluno = usuarioService.buscarPorMatricula(matricula);
            String nome = (aluno != null) ? aluno.getNome() : "Desconhecido";
            alunosDTO.add(new AlunoMatriculadoDTO(matricula, nome));
        }

        return alunosDTO;
    }

    public List<OcupacaoVagasDTO> relatorioOcupacaoVagas(Usuario usuarioLogado) {
        if (usuarioLogado == null || usuarioLogado.getTipo() != TipoUsuario.COORDENADOR) {
            throw new AcessoNegadoException(
                    "Acesso negado: apenas coordenadores podem gerar este relatório.");
        }

        DiarioService ds = getDiarioService();
        return turmas.stream()
                .map(
                        t -> {
                            String nomeProf = "N/A";
                            List<Diario> diarios = ds.listarDiariosPorTurma(t.getCodigo());
                            if (!diarios.isEmpty()
                                    && diarios.get(0).getProfessorResponsavel() != null) {
                                nomeProf = diarios.get(0).getProfessorResponsavel().getNome();
                            }
                            return new OcupacaoVagasDTO(
                                    t.getCodigo(),
                                    t.getDisciplina().getNome(),
                                    nomeProf,
                                    t.getPeriodoLetivo().getIdentificador(),
                                    t.getLimiteVagas(),
                                    t.getTotalMatriculados(),
                                    t.getVagasDisponiveis(),
                                    t.getTotalEmEspera());
                        })
                .sorted(
                        Comparator.comparing(OcupacaoVagasDTO::periodoLetivo)
                                .thenComparing(OcupacaoVagasDTO::nomeDisciplina))
                .collect(Collectors.toList());
    }
}

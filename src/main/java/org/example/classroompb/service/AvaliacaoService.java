package org.example.classroompb.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.example.classroompb.dto.ConsultaDiarioAlunoDTO;
import org.example.classroompb.dto.NotaAvaliacaoDTO;
import org.example.classroompb.dto.ReprovacaoDisciplinaDTO;
import org.example.classroompb.exception.AcessoNegadoException;
import org.example.classroompb.model.Aluno;
import org.example.classroompb.model.Avaliacao;
import org.example.classroompb.model.AvaliacaoDiario;
import org.example.classroompb.model.Diario;
import org.example.classroompb.model.Disciplina;
import org.example.classroompb.model.HistoricoAlunoCurso;
import org.example.classroompb.model.ItemHistoricoAcademico;
import org.example.classroompb.model.ItemRelatorioTurma;
import org.example.classroompb.model.SituacaoDiario;
import org.example.classroompb.model.SituacaoFinal;
import org.example.classroompb.model.StatusPeriodoLetivo;
import org.example.classroompb.model.TipoUsuario;
import org.example.classroompb.model.Turma;
import org.example.classroompb.model.Usuario;
import org.example.classroompb.repository.AvaliacaoRepository;

/**
 * Avaliação da Release 3: lançamento de notas (RF31/RF48), média (RF32) e situação final (RF33).
 *
 * <p>RF48: as notas deixaram de ser lançadas soltas por turma para serem lançadas por avaliação
 * dentro do diário — cada nota se refere a uma {@link AvaliacaoDiario} específica (RF47),
 * identificada pelo seu código. Este serviço resolve avaliação -&gt; diário -&gt; turma para saber
 * em qual boletim ({@link Avaliacao}, ainda indexado por turma) gravar a nota, e usa o peso e a
 * nota máxima de cada {@link AvaliacaoDiario} para calcular a média ponderada do aluno (RF32), em
 * vez da média aritmética simples usada antes da migração.
 *
 * <p>A frequência (RF27/RF46) continua operando sobre a turma via {@code FrequenciaService} —
 * propositalmente não foi misturada nesta mudança, que trata só do lançamento de notas.
 */
public class AvaliacaoService {

    // RN08 - frequência mínima para aprovação
    public static final double FREQUENCIA_MINIMA = 75.0;
    // RN09 - média mínima para aprovação direta
    public static final double MEDIA_APROVACAO = 7.0;
    // RN10 - média mínima para recuperação (abaixo disso reprova por nota, RN11)
    public static final double MEDIA_RECUPERACAO = 4.0;
    // Escala para a qual toda nota é normalizada antes de entrar na média ponderada (RF48),
    // já que cada avaliação pode ter uma nota máxima diferente de 10.
    private static final double ESCALA_MEDIA = 10.0;

    private final AvaliacaoRepository repository;
    private final TurmaService turmaService;
    private final DiarioService diarioService;
    private final AvaliacaoDiarioService avaliacaoDiarioService;
    private final FrequenciaService frequenciaService;
    private List<Avaliacao> avaliacoes;

    /**
     * Construtor sem frequência por registros. A frequência usada na situação final é a que for
     * informada via {@link #registrarFrequencia(String, String, double)}.
     */
    public AvaliacaoService(
            AvaliacaoRepository repository,
            TurmaService turmaService,
            DiarioService diarioService,
            AvaliacaoDiarioService avaliacaoDiarioService) {
        this(repository, turmaService, diarioService, avaliacaoDiarioService, null);
    }

    /**
     * Construtor integrado ao RF27/RF46. Quando o aluno tem registros de presença/falta lançados em
     * algum diário da turma, a frequência da situação final passa a ser derivada desses registros
     * em vez do percentual digitado à mão.
     *
     * <p>Note que este serviço não sabe (nem precisa saber) que uma turma tem vários diários — quem
     * resolve "turma → diários → registros" é o próprio {@link FrequenciaService}, através de
     * {@link FrequenciaService#temRegistrosNaTurma(String, String)} e {@link
     * FrequenciaService#calcularPercentualDaTurma(String, String)}. É assim que o CLI monta o
     * serviço.
     */
    public AvaliacaoService(
            AvaliacaoRepository repository,
            TurmaService turmaService,
            DiarioService diarioService,
            AvaliacaoDiarioService avaliacaoDiarioService,
            FrequenciaService frequenciaService) {
        this.repository = repository;
        this.turmaService = turmaService;
        this.diarioService = diarioService;
        this.avaliacaoDiarioService = avaliacaoDiarioService;
        this.frequenciaService = frequenciaService;
        this.avaliacoes = repository.carregarTodos();
    }

    /**
     * RF48 (substitui o antigo RF31 por turma): o professor lança a nota de um aluno em uma
     * avaliação específica de um diário (cadastrada via RF47). A turma e o aluno matriculado são
     * resolvidos a partir da própria avaliação (avaliação → diário → turma), e a nota é validada
     * contra a nota máxima definida naquela avaliação (RN07), não mais um teto fixo de 10.
     */
    public void lancarNota(
            String codigoAvaliacao, String matriculaProfessor, String matriculaAluno, double nota) {
        AvaliacaoDiario avaliacaoDiario = exigirAvaliacaoDiario(codigoAvaliacao);
        Diario diario = exigirDiarioDaAvaliacao(avaliacaoDiario);
        exigirProfessorResponsavel(diario, matriculaProfessor);
        exigirDiarioEditavel(diario);
        Turma turma = diario.getTurmaAssociada();

        Avaliacao boletim = obterOuCriarAvaliacao(turma.getCodigo(), matriculaAluno);
        boletim.lancarNotaAvaliacao(codigoAvaliacao, nota, avaliacaoDiario.getNotaMaxima());
        repository.salvarTodos(avaliacoes);
    }

    /**
     * RF34/RF48: o professor edita a nota já lançada de um aluno em uma avaliação específica de um
     * diário, enquanto a turma/período letivo permitirem.
     */
    public void alterarNota(
            String codigoAvaliacao,
            String matriculaProfessor,
            String matriculaAluno,
            double novaNota) {
        AvaliacaoDiario avaliacaoDiario = exigirAvaliacaoDiario(codigoAvaliacao);
        Diario diario = exigirDiarioDaAvaliacao(avaliacaoDiario);
        exigirProfessorResponsavel(diario, matriculaProfessor);
        exigirDiarioEditavel(diario);
        Turma turma = diario.getTurmaAssociada();

        if (turma.isFechada()) {
            throw new IllegalStateException("Não é possível alterar notas de uma turma fechada.");
        }
        if (turma.getPeriodoLetivo().getStatus() == StatusPeriodoLetivo.ENCERRADO) {
            throw new IllegalStateException("Não é possível alterar notas de uma turma encerrada.");
        }
        if (!turma.alunoJaMatriculado(matriculaAluno)) {
            throw new IllegalArgumentException(
                    "Aluno "
                            + matriculaAluno
                            + " não está matriculado na turma "
                            + turma.getCodigo()
                            + ".");
        }

        Avaliacao boletim = exigirAvaliacao(turma.getCodigo(), matriculaAluno);
        boletim.alterarNotaAvaliacao(codigoAvaliacao, novaNota, avaliacaoDiario.getNotaMaxima());
        repository.salvarTodos(avaliacoes);
    }

    /**
     * RF48: lista as avaliações cadastradas em um diário junto com a nota do aluno em cada uma (ou
     * {@code null} quando ainda não lançada). Usado pelo CLI para exibir as opções de
     * lançamento/alteração e o acompanhamento do aluno.
     */
    public List<NotaAvaliacaoDTO> listarNotasDoAlunoNoDiario(
            String codigoDiario, String matriculaAluno) {
        Diario diario = diarioService.buscarPorCodigo(codigoDiario);
        if (diario == null) {
            throw new IllegalArgumentException("Diário não encontrado: " + codigoDiario);
        }

        Map<String, Double> notasLancadas =
                notasLancadasDoAluno(diario.getCodigoTurma(), matriculaAluno);

        return avaliacaoDiarioService.listarPorDiario(codigoDiario).stream()
                .map(
                        av ->
                                new NotaAvaliacaoDTO(
                                        av.getCodigo(),
                                        av.getDescricao(),
                                        av.getEtapa(),
                                        av.getPeso(),
                                        av.getNotaMaxima(),
                                        notasLancadas.get(av.getCodigo())))
                .collect(Collectors.toList());
    }

    /**
     * RF48: mesma ideia de {@link #listarNotasDoAlunoNoDiario}, mas somando todos os diários da
     * turma.
     */
    public List<NotaAvaliacaoDTO> listarNotasDoAlunoNaTurma(
            String codigoTurma, String matriculaAluno) {
        List<NotaAvaliacaoDTO> resultado = new ArrayList<>();
        for (Diario diario : diarioService.listarDiariosPorTurma(codigoTurma)) {
            resultado.addAll(listarNotasDoAlunoNoDiario(diario.getCodigo(), matriculaAluno));
        }
        return resultado;
    }

    /**
     * RF51: consulta acadêmica detalhada do aluno por diário. O aluno só recebe diários das turmas
     * em que está matriculado. A frequência é calculada exclusivamente a partir dos registros
     * daquele diário; quando ainda não há chamada, o valor é nulo. A média parcial considera
     * somente as avaliações do diário que já possuem nota lançada.
     */
    public List<ConsultaDiarioAlunoDTO> consultarDetalhesDosDiariosDoAluno(Usuario usuarioLogado) {
        if (usuarioLogado == null || usuarioLogado.getTipo() != TipoUsuario.ALUNO) {
            throw new AcessoNegadoException(
                    "Apenas o aluno pode consultar seus detalhes acadêmicos por diário.");
        }

        List<ConsultaDiarioAlunoDTO> resultado = new ArrayList<>();
        for (Diario diario : diarioService.consultarDiariosDoAluno(usuarioLogado)) {
            String matriculaAluno = usuarioLogado.getMatricula();
            List<NotaAvaliacaoDTO> notas =
                    listarNotasDoAlunoNoDiario(diario.getCodigo(), matriculaAluno);
            Double frequencia = null;
            if (frequenciaService != null
                    && frequenciaService.temRegistros(diario.getCodigo(), matriculaAluno)) {
                frequencia =
                        frequenciaService.calcularPercentualFrequencia(
                                diario.getCodigo(), matriculaAluno);
            }
            resultado.add(
                    new ConsultaDiarioAlunoDTO(
                            diario, frequencia, notas, calcularMediaParcialDoDiario(notas)));
        }
        return resultado;
    }

    private double calcularMediaParcialDoDiario(List<NotaAvaliacaoDTO> notas) {
        double somaPonderada = 0.0;
        double somaPesos = 0.0;
        for (NotaAvaliacaoDTO item : notas) {
            if (!item.lancada() || item.notaMaxima() <= 0) {
                continue;
            }
            double notaNormalizada = (item.nota() / item.notaMaxima()) * ESCALA_MEDIA;
            somaPonderada += notaNormalizada * item.peso();
            somaPesos += item.peso();
        }
        return somaPesos == 0.0 ? 0.0 : somaPonderada / somaPesos;
    }

    private Map<String, Double> notasLancadasDoAluno(String codigoTurma, String matriculaAluno) {
        Avaliacao boletim = buscarAvaliacao(codigoTurma, matriculaAluno);
        return boletim != null ? boletim.getNotasPorAvaliacao() : Map.of();
    }

    private AvaliacaoDiario exigirAvaliacaoDiario(String codigoAvaliacao) {
        if (codigoAvaliacao == null || codigoAvaliacao.isBlank()) {
            throw new IllegalArgumentException("Código da avaliação não pode ser vazio.");
        }
        AvaliacaoDiario avaliacaoDiario = avaliacaoDiarioService.buscarPorCodigo(codigoAvaliacao);
        if (avaliacaoDiario == null) {
            throw new IllegalArgumentException("Avaliação não encontrada: " + codigoAvaliacao);
        }
        return avaliacaoDiario;
    }

    private Diario exigirDiarioDaAvaliacao(AvaliacaoDiario avaliacaoDiario) {
        Diario diario = diarioService.buscarPorCodigo(avaliacaoDiario.getCodigoDiario());
        if (diario == null || diario.getTurmaAssociada() == null) {
            throw new IllegalArgumentException(
                    "Diário da avaliação " + avaliacaoDiario.getCodigo() + " não encontrado.");
        }
        return diario;
    }

    private Turma exigirTurmaDaAvaliacao(AvaliacaoDiario avaliacaoDiario) {
        return exigirDiarioDaAvaliacao(avaliacaoDiario).getTurmaAssociada();
    }

    /** RN23: diário encerrado ou cancelado não aceita lançamento nem alteração de notas. */
    private void exigirDiarioEditavel(Diario diario) {
        if (diario.getSituacao() != SituacaoDiario.ATIVO) {
            throw new IllegalStateException(
                    "Diário " + diario.getCodigo() + " está fechado para edição de notas.");
        }
    }

    /** RF49: verifica se o aluno já possui nota na avaliação informada. */
    public boolean possuiNota(String codigoAvaliacao, String matriculaAluno) {
        AvaliacaoDiario definicao = exigirAvaliacaoDiario(codigoAvaliacao);
        Diario diario = exigirDiarioDaAvaliacao(definicao);
        Avaliacao boletim = buscarAvaliacao(diario.getCodigoTurma(), matriculaAluno);
        return boletim != null && boletim.getNotasPorAvaliacao().containsKey(codigoAvaliacao);
    }

    /** RF49: todas as avaliações do diário possuem nota para todos os alunos matriculados. */
    public boolean notasCompletasNoDiario(String codigoDiario) {
        Diario diario = diarioService.buscarPorCodigo(codigoDiario);
        if (diario == null || diario.getTurmaAssociada() == null) {
            return false;
        }
        List<AvaliacaoDiario> definicoes = avaliacaoDiarioService.listarPorDiario(codigoDiario);
        if (definicoes.isEmpty()) {
            return false;
        }
        for (String matricula : diario.getTurmaAssociada().getAlunoMatriculados()) {
            for (AvaliacaoDiario definicao : definicoes) {
                if (!possuiNota(definicao.getCodigo(), matricula)) {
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
                    "Apenas o professor responsável pelo diário pode lançar ou alterar notas.");
        }
    }

    /**
     * Registra a frequência (0..100) do aluno na turma informando o percentual direto.
     *
     * <p>Usar só quando não há registros de aula (RF27/RF46) em nenhum diário da turma. Se houver,
     * o {@link #definirSituacaoFinal(String, String)} recalcula a frequência a partir deles e
     * sobrescreve o valor gravado aqui, porque os registros são a fonte de verdade.
     */
    public void registrarFrequencia(String codigoTurma, String matriculaAluno, double percentual) {
        Avaliacao avaliacao = obterOuCriarAvaliacao(codigoTurma, matriculaAluno);
        avaliacao.setFrequencia(percentual);
        repository.salvarTodos(avaliacoes);
    }

    /**
     * RF46: frequência que vale para a situação final.
     *
     * <p>Delega inteiramente ao {@link FrequenciaService}: se o aluno tem registros de aula em
     * algum diário da turma, o percentual vem de lá (agregado por ele, não por este serviço). Se
     * não tem — ou se não há {@code FrequenciaService} configurado —, vale o percentual informado
     * manualmente em {@link Avaliacao#getFrequencia()}. Este serviço não conhece {@code Diario}, só
     * "turma" e "aluno".
     */
    private double frequenciaVigente(Avaliacao avaliacao) {
        String codigoTurma = avaliacao.getCodigoTurma();
        String matriculaAluno = avaliacao.getMatriculaAluno();

        if (frequenciaService != null
                && frequenciaService.temRegistrosNaTurma(codigoTurma, matriculaAluno)) {
            return frequenciaService.calcularPercentualDaTurma(codigoTurma, matriculaAluno);
        }
        return avaliacao.getFrequencia();
    }

    // RF32 - Média final do aluno, agora ponderada pelos pesos das avaliações lançadas (RF48)
    public double calcularMedia(String codigoTurma, String matriculaAluno) {
        return calcularMediaPonderada(exigirAvaliacao(codigoTurma, matriculaAluno));
    }

    /**
     * RF32/RF48: média ponderada das notas lançadas. Cada nota é normalizada para a escala 0-10
     * (nota / notaMaxima * 10) e pesada pelo peso definido na respectiva {@link AvaliacaoDiario}.
     * Avaliações cuja definição não é mais encontrada (ex.: removida depois de lançada a nota) são
     * ignoradas na conta, para não travar o cálculo.
     */
    private double calcularMediaPonderada(Avaliacao boletim) {
        Map<String, Double> notas = boletim.getNotasPorAvaliacao();
        double somaPonderada = 0.0;
        double somaPesos = 0.0;
        for (Map.Entry<String, Double> entry : notas.entrySet()) {
            AvaliacaoDiario definicao = avaliacaoDiarioService.buscarPorCodigo(entry.getKey());
            if (definicao == null || definicao.getNotaMaxima() <= 0) {
                continue;
            }
            double notaNormalizada = (entry.getValue() / definicao.getNotaMaxima()) * ESCALA_MEDIA;
            somaPonderada += notaNormalizada * definicao.getPeso();
            somaPesos += definicao.getPeso();
        }
        return somaPesos == 0.0 ? 0.0 : somaPonderada / somaPesos;
    }

    // RF33 - Define a situação final a partir da média e da frequência (RN08-RN12)
    public SituacaoFinal definirSituacaoFinal(String codigoTurma, String matriculaAluno) {
        Avaliacao avaliacao = exigirAvaliacao(codigoTurma, matriculaAluno);
        if (avaliacao.getNotas().isEmpty()) {
            throw new IllegalArgumentException(
                    "Não há notas lançadas para definir a situação final do aluno "
                            + matriculaAluno
                            + ".");
        }
        // RF27/RF46: se o professor lançou presença/falta em algum diário da turma, a frequência
        // real prevalece sobre o percentual informado à mão.
        double frequencia = frequenciaVigente(avaliacao);
        // NOTA: isto grava um "retrato" da frequência no momento do cálculo — na prática o campo
        // avaliacao.frequencia virou um cache. Se o professor lançar mais aulas depois (ex.:
        // frequência sobe de 75% pra 82%), este valor gravado fica desatualizado até a situação
        // final ser recalculada de novo. Não quebra nada hoje porque frequenciaVigente() sempre
        // recalcula a partir dos registros de aula antes de qualquer decisão (RN08/RN12) — o
        // campo avaliacao.frequencia nunca é lido "cru" pra decidir situação, só serve de
        // fallback quando não há registros de aula. Mas vale ter isso em mente se algum
        // relatório futuro passar a ler avaliacao.getFrequencia() diretamente sem recalcular.
        avaliacao.setFrequencia(frequencia);

        SituacaoFinal situacao = calcularSituacao(calcularMediaPonderada(avaliacao), frequencia);
        avaliacao.setSituacao(situacao);
        repository.salvarTodos(avaliacoes);
        return situacao;
    }

    // Regra pura da situação (RN08-RN12); RN12: reprovação por falta prevalece sobre a nota
    public SituacaoFinal calcularSituacao(double media, double frequenciaPercentual) {
        if (frequenciaPercentual < FREQUENCIA_MINIMA) {
            return SituacaoFinal.REPROVADO_POR_FALTA;
        }
        if (media >= MEDIA_APROVACAO) {
            return SituacaoFinal.APROVADO;
        }
        if (media >= MEDIA_RECUPERACAO) {
            return SituacaoFinal.RECUPERACAO;
        }
        return SituacaoFinal.REPROVADO_POR_NOTA;
    }

    public Avaliacao buscarAvaliacao(String codigoTurma, String matriculaAluno) {
        return avaliacoes.stream()
                .filter(
                        a ->
                                a.getCodigoTurma().equalsIgnoreCase(codigoTurma)
                                        && a.getMatriculaAluno().equalsIgnoreCase(matriculaAluno))
                .findFirst()
                .orElse(null);
    }

    public List<Avaliacao> listarPorTurma(String codigoTurma) {
        return avaliacoes.stream()
                .filter(a -> a.getCodigoTurma().equalsIgnoreCase(codigoTurma))
                .collect(Collectors.toList());
    }

    private Avaliacao exigirAvaliacao(String codigoTurma, String matriculaAluno) {
        Avaliacao avaliacao = buscarAvaliacao(codigoTurma, matriculaAluno);
        if (avaliacao == null) {
            throw new IllegalArgumentException(
                    "Não há avaliação lançada para o aluno "
                            + matriculaAluno
                            + " na turma "
                            + codigoTurma
                            + ".");
        }
        return avaliacao;
    }

    private Avaliacao obterOuCriarAvaliacao(String codigoTurma, String matriculaAluno) {
        Turma turma = turmaService.buscarPorCodigo(codigoTurma);
        if (turma == null) {
            throw new IllegalArgumentException("Turma não encontrada: " + codigoTurma);
        }
        if (turma.isFechada()) {
            throw new IllegalStateException("Não é possível lançar notas em uma turma fechada.");
        }
        if (!turma.alunoJaMatriculado(matriculaAluno)) {
            throw new IllegalArgumentException(
                    "Aluno "
                            + matriculaAluno
                            + " não está matriculado na turma "
                            + codigoTurma
                            + ".");
        }
        Avaliacao avaliacao = buscarAvaliacao(codigoTurma, matriculaAluno);
        if (avaliacao == null) {
            avaliacao = new Avaliacao(matriculaAluno, codigoTurma);
            avaliacoes.add(avaliacao);
        }
        return avaliacao;
    }

    // RF36 - Professor fecha as notas de uma turma
    public void fecharTurma(String codigoTurma) {
        Turma turma = turmaService.buscarPorCodigo(codigoTurma);
        if (turma == null) {
            throw new IllegalArgumentException("Turma não encontrada: " + codigoTurma);
        }
        if (turma.isFechada()) {
            throw new IllegalStateException("A turma já está fechada.");
        }
        diarioService.exigirAoMenosUmDiarioNaTurma(codigoTurma);

        List<String> matriculas = turma.getAlunoMatriculados();
        for (String matricula : matriculas) {
            Avaliacao avaliacao = buscarAvaliacao(codigoTurma, matricula);
            if (avaliacao == null || avaliacao.getNotas().isEmpty()) {
                throw new IllegalStateException(
                        "Não é possível fechar a turma: o aluno "
                                + matricula
                                + " não possui notas lançadas.");
            }
        }

        turma.fechar();
        for (String matricula : matriculas) {
            Avaliacao avaliacao = buscarAvaliacao(codigoTurma, matricula);
            if (avaliacao != null) {
                // Consolida a situação final no fechamento (RF33). Mesma ressalva de cache do
                // definirSituacaoFinal(): o valor gravado aqui é um retrato do momento do
                // fechamento, mas como a turma fica fechada a partir daqui, não há mais aulas
                // futuras que o tornariam desatualizado.
                double frequencia = frequenciaVigente(avaliacao);
                avaliacao.setFrequencia(frequencia);
                avaliacao.setSituacao(
                        calcularSituacao(calcularMediaPonderada(avaliacao), frequencia));
                avaliacao.fechar();
            }
        }

        repository.salvarTodos(avaliacoes);
        turmaService.salvarTodas();
    }

    /**
     * RF37/RF50 - Consulta o histórico acadêmico consolidado do aluno.
     *
     * <p>Somente turmas fechadas fazem parte do histórico. Cada item contém apenas o resultado
     * final da turma: nota final, frequência final e situação. As notas de cada avaliação, as aulas
     * e os registros individuais de frequência continuam armazenados no contexto do diário e não
     * são expostos pelo histórico.
     */
    public List<ItemHistoricoAcademico> consultarHistoricoAcademico(String matriculaAluno) {
        if (matriculaAluno == null || matriculaAluno.isBlank()) {
            throw new IllegalArgumentException("Matrícula do aluno não pode ser vazia.");
        }

        return avaliacoes.stream()
                .filter(a -> a.getMatriculaAluno().equalsIgnoreCase(matriculaAluno))
                .map(this::montarItemHistorico)
                .filter(item -> item != null)
                .sorted(
                        Comparator.comparing(ItemHistoricoAcademico::periodoLetivo)
                                .thenComparing(ItemHistoricoAcademico::nomeDisciplina))
                .collect(Collectors.toList());
    }

    private ItemHistoricoAcademico montarItemHistorico(Avaliacao avaliacao) {
        Turma turma = turmaService.buscarPorCodigo(avaliacao.getCodigoTurma());
        if (turma == null || !turma.isFechada() || !avaliacao.isFechada()) {
            return null;
        }

        return new ItemHistoricoAcademico(
                turma.getPeriodoLetivo().getIdentificador(),
                turma.getDisciplina().getCodigo(),
                turma.getDisciplina().getNome(),
                turma.getCodigo(),
                calcularMediaPonderada(avaliacao),
                avaliacao.getFrequencia(),
                avaliacao.getSituacao());
    }

    /**
     * RF39 - O coordenador deve poder consultar o histórico dos alunos do curso.
     *
     * <p>Não recebe o código do curso diretamente: quem resolve "quais alunos pertencem a este
     * curso" é a {@code UsuarioService} (via {@code listarAlunosPorCurso}), mantendo esta classe
     * sem uma dependência nova. Aqui só reaproveitamos o {@link
     * #consultarHistoricoAcademico(String)} do RF37 para cada aluno da lista, agrupando o resultado
     * em {@link HistoricoAlunoCurso}. Alunos sem nenhum item de histórico ainda aparecem no
     * resultado, com a lista de itens vazia.
     */
    public List<HistoricoAlunoCurso> consultarHistoricoPorCurso(List<Aluno> alunosDoCurso) {
        if (alunosDoCurso == null) {
            throw new IllegalArgumentException("Lista de alunos do curso não pode ser nula.");
        }

        return alunosDoCurso.stream()
                .map(
                        aluno ->
                                new HistoricoAlunoCurso(
                                        aluno.getMatricula(),
                                        aluno.getNome(),
                                        consultarHistoricoAcademico(aluno.getMatricula())))
                .collect(Collectors.toList());
    }

    public List<ItemRelatorioTurma> emitirRelatorioTurma(String codigoTurma) {
        if (codigoTurma == null || codigoTurma.isBlank()) {
            throw new IllegalArgumentException("Código da turma não pode ser vazio.");
        }

        return avaliacoes.stream()
                .filter(a -> a.getCodigoTurma().equalsIgnoreCase(codigoTurma))
                .map(this::montarItemRelatorio)
                .filter(item -> item != null)
                .collect(Collectors.toList());
    }

    private ItemRelatorioTurma montarItemRelatorio(Avaliacao avaliacao) {
        double frequencia = frequenciaVigente(avaliacao);
        return new ItemRelatorioTurma(
                avaliacao.getMatriculaAluno(),
                avaliacao.getNotas(),
                calcularMediaPonderada(avaliacao),
                frequencia,
                avaliacao.getSituacao());
    }

    /**
     * RF42 - O coordenador deve gerar relatório de reprovação por disciplina.
     *
     * <p>Agrupa as avaliações já finalizadas por disciplina (a disciplina vem da turma) e separa
     * quem reprovou por nota (RN11) de quem reprovou por falta (RN12). Avaliações ainda
     * EM_ANDAMENTO não entram na conta, pois não têm veredito. A taxa de reprovação é o percentual
     * de reprovados sobre o total de avaliados da disciplina. O resultado vem ordenado por nome da
     * disciplina.
     */
    public List<ReprovacaoDisciplinaDTO> relatorioReprovacaoPorDisciplina(Usuario usuarioLogado) {
        if (usuarioLogado == null || usuarioLogado.getTipo() != TipoUsuario.COORDENADOR) {
            throw new AcessoNegadoException(
                    "Acesso negado: apenas coordenadores podem gerar este relatório.");
        }

        Map<String, Disciplina> disciplinaPorCodigo = new LinkedHashMap<>();
        Map<String, int[]> contadores = new HashMap<>();
        // int[]{avaliados, reprovadosPorNota, reprovadosPorFalta}

        for (Avaliacao avaliacao : avaliacoes) {
            SituacaoFinal situacao = avaliacao.getSituacao();
            if (situacao == null || situacao == SituacaoFinal.EM_ANDAMENTO) {
                continue; // sem veredito ainda, não conta
            }
            Turma turma = turmaService.buscarPorCodigo(avaliacao.getCodigoTurma());
            if (turma == null) {
                continue; // turma removida; não há disciplina para agrupar
            }

            Disciplina disciplina = turma.getDisciplina();
            String codigo = disciplina.getCodigo();
            disciplinaPorCodigo.putIfAbsent(codigo, disciplina);
            int[] c = contadores.computeIfAbsent(codigo, k -> new int[3]);
            c[0]++;
            if (situacao == SituacaoFinal.REPROVADO_POR_NOTA) {
                c[1]++;
            } else if (situacao == SituacaoFinal.REPROVADO_POR_FALTA) {
                c[2]++;
            }
        }

        List<ReprovacaoDisciplinaDTO> relatorio = new ArrayList<>();
        for (Map.Entry<String, Disciplina> entry : disciplinaPorCodigo.entrySet()) {
            int[] c = contadores.get(entry.getKey());
            int avaliados = c[0];
            int reprovadosPorNota = c[1];
            int reprovadosPorFalta = c[2];
            int totalReprovados = reprovadosPorNota + reprovadosPorFalta;
            double taxa = avaliados == 0 ? 0.0 : (totalReprovados * 100.0) / avaliados;
            relatorio.add(
                    new ReprovacaoDisciplinaDTO(
                            entry.getKey(),
                            entry.getValue().getNome(),
                            avaliados,
                            reprovadosPorNota,
                            reprovadosPorFalta,
                            totalReprovados,
                            taxa));
        }
        relatorio.sort(Comparator.comparing(ReprovacaoDisciplinaDTO::nomeDisciplina));
        return relatorio;
    }
}

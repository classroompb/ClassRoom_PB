package org.example.classroompb.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import org.example.classroompb.exception.AcessoNegadoException;
import org.example.classroompb.model.AvaliacaoDiario;
import org.example.classroompb.model.Diario;
import org.example.classroompb.model.SituacaoDiario;
import org.example.classroompb.repository.AvaliacaoDiarioRepository;

/**
 * RF47: o professor cadastra avaliações diretamente no diário.
 *
 * <p>Cada avaliação tem descrição, etapa, peso e nota máxima. Só o professor responsável pelo
 * diário pode cadastrar, alterar ou remover, e nada disso é permitido depois que o diário é
 * encerrado (RF49).
 */
public class AvaliacaoDiarioService {

    private final AvaliacaoDiarioRepository repository;
    private final DiarioService diarioService;
    private List<AvaliacaoDiario> avaliacoes;

    public AvaliacaoDiarioService(
            AvaliacaoDiarioRepository repository, DiarioService diarioService) {
        this.repository = repository;
        this.diarioService = diarioService;
        this.avaliacoes = repository.carregarTodos();
    }

    /** RF47: cadastra uma avaliação no diário. */
    public AvaliacaoDiario cadastrarAvaliacao(
            String codigoDiario,
            String matriculaProfessor,
            String descricao,
            int etapa,
            double peso,
            double notaMaxima) {

        Diario diario = exigirDiarioEditavel(codigoDiario);
        exigirProfessorResponsavel(diario, matriculaProfessor);

        if (descricao == null || descricao.isBlank()) {
            throw new IllegalArgumentException("Descrição da avaliação não pode ser vazia.");
        }
        if (etapa <= 0) {
            throw new IllegalArgumentException("Etapa deve ser maior que zero.");
        }
        if (peso <= 0) {
            throw new IllegalArgumentException("Peso deve ser maior que zero.");
        }
        if (notaMaxima <= 0) {
            throw new IllegalArgumentException("Nota máxima deve ser maior que zero.");
        }

        boolean descricaoRepetida =
                listarPorDiario(codigoDiario).stream()
                        .anyMatch(
                                a ->
                                        a.getEtapa() == etapa
                                                && a.getDescricao()
                                                        .equalsIgnoreCase(descricao.trim()));
        if (descricaoRepetida) {
            throw new IllegalArgumentException(
                    "Já existe uma avaliação com essa descrição na etapa "
                            + etapa
                            + " deste diário.");
        }

        AvaliacaoDiario avaliacao =
                new AvaliacaoDiario(codigoDiario, descricao.trim(), etapa, peso, notaMaxima);

        avaliacoes.add(avaliacao);
        repository.salvarTodos(avaliacoes);
        return avaliacao;
    }

    /** RF47: altera uma avaliação já cadastrada, enquanto o diário estiver aberto. */
    public AvaliacaoDiario alterarAvaliacao(
            String codigoAvaliacao,
            String matriculaProfessor,
            String descricao,
            int etapa,
            double peso,
            double notaMaxima) {

        AvaliacaoDiario avaliacao = exigirAvaliacao(codigoAvaliacao);
        Diario diario = exigirDiarioEditavel(avaliacao.getCodigoDiario());
        exigirProfessorResponsavel(diario, matriculaProfessor);

        if (descricao == null || descricao.isBlank()) {
            throw new IllegalArgumentException("Descrição da avaliação não pode ser vazia.");
        }
        if (etapa <= 0) {
            throw new IllegalArgumentException("Etapa deve ser maior que zero.");
        }
        if (peso <= 0) {
            throw new IllegalArgumentException("Peso deve ser maior que zero.");
        }
        if (notaMaxima <= 0) {
            throw new IllegalArgumentException("Nota máxima deve ser maior que zero.");
        }

        avaliacao.setDescricao(descricao.trim());
        avaliacao.setEtapa(etapa);
        avaliacao.setPeso(peso);
        avaliacao.setNotaMaxima(notaMaxima);

        repository.salvarTodos(avaliacoes);
        return avaliacao;
    }

    /** RF47: remove uma avaliação do diário, enquanto o diário estiver aberto. */
    public void removerAvaliacao(String codigoAvaliacao, String matriculaProfessor) {
        AvaliacaoDiario avaliacao = exigirAvaliacao(codigoAvaliacao);
        Diario diario = exigirDiarioEditavel(avaliacao.getCodigoDiario());
        exigirProfessorResponsavel(diario, matriculaProfessor);

        avaliacoes.remove(avaliacao);
        repository.salvarTodos(avaliacoes);
    }

    /** Lista as avaliações de um diário, ordenadas por etapa e depois por descrição. */
    public List<AvaliacaoDiario> listarPorDiario(String codigoDiario) {
        if (codigoDiario == null) {
            return new ArrayList<>();
        }
        return avaliacoes.stream()
                .filter(a -> codigoDiario.equalsIgnoreCase(a.getCodigoDiario()))
                .sorted(
                        Comparator.comparingInt(AvaliacaoDiario::getEtapa)
                                .thenComparing(AvaliacaoDiario::getDescricao))
                .collect(Collectors.toList());
    }

    /** Lista as avaliações de uma etapa específica do diário. */
    public List<AvaliacaoDiario> listarPorEtapa(String codigoDiario, int etapa) {
        return listarPorDiario(codigoDiario).stream()
                .filter(a -> a.getEtapa() == etapa)
                .collect(Collectors.toList());
    }

    public AvaliacaoDiario buscarPorCodigo(String codigoAvaliacao) {
        if (codigoAvaliacao == null) {
            return null;
        }
        return avaliacoes.stream()
                .filter(a -> a.getCodigo().equalsIgnoreCase(codigoAvaliacao))
                .findFirst()
                .orElse(null);
    }

    /**
     * Soma dos pesos das avaliações do diário. O RF48 usa isso para calcular a média ponderada, e o
     * RF49 para conferir se o diário está pronto para fechar.
     */
    public double somaDosPesos(String codigoDiario) {
        return listarPorDiario(codigoDiario).stream().mapToDouble(AvaliacaoDiario::getPeso).sum();
    }

    /** Diz se o diário já tem pelo menos uma avaliação cadastrada. Usado pelo RF49. */
    public boolean possuiAvaliacoes(String codigoDiario) {
        return !listarPorDiario(codigoDiario).isEmpty();
    }

    /**
     * RF48: Lançamento de notas por avaliação dentro do diário.
     *
     * <p>Aplica cláusulas de guarda (Fail-Fast):
     * a) Nota entre 0.0 e 10.0;
     * b) Diário deve estar ativo (não encerrado/fechado);
     * c) Aluno deve pertencer à turma vinculada ao diário (quando houver alunos matriculados).
     */
    public AvaliacaoDiario lancarNota(
            String codigoDiario, String matriculaAluno, int etapaAvaliacao, double nota) {

        // a) Valide se a nota está entre 0.0 e 10.0
        if (nota < 0.0 || nota > 10.0) {
            throw new IllegalArgumentException("Nota deve estar entre 0.0 e 10.0.");
        }

        if (codigoDiario == null || codigoDiario.isBlank()) {
            throw new IllegalArgumentException("Código do diário não pode ser vazio.");
        }

        if (matriculaAluno == null || matriculaAluno.isBlank()) {
            throw new IllegalArgumentException("Matrícula do aluno não pode ser vazia.");
        }

        if (etapaAvaliacao <= 0) {
            throw new IllegalArgumentException("Etapa deve ser maior que zero.");
        }

        // b) Valide se o Diário já está fechado (não deve ser possível lançar nota em diário encerrado)
        Diario diario = diarioService.buscarPorCodigo(codigoDiario);
        if (diario == null) {
            throw new IllegalArgumentException("Diário não encontrado: " + codigoDiario);
        }
        if (diario.getSituacao() == SituacaoDiario.ENCERRADO || diario.getSituacao() != SituacaoDiario.ATIVO) {
            throw new IllegalArgumentException(
                    "Diário " + codigoDiario + " está fechado/encerrado. Não é possível lançar nota.");
        }

        // c) Valide se o aluno pertence à Turma vinculada a este Diário
        if (diario.getTurmaAssociada() != null && !diario.getTurmaAssociada().getAlunoMatriculados().isEmpty()) {
            if (!diario.getTurmaAssociada().alunoJaMatriculado(matriculaAluno)) {
                throw new IllegalArgumentException(
                        "Aluno com matrícula " + matriculaAluno + " não pertence à turma vinculada a este diário.");
            }
        }

        List<AvaliacaoDiario> avaliacoesEtapa = listarPorEtapa(codigoDiario, etapaAvaliacao);
        AvaliacaoDiario avaliacao;
        if (avaliacoesEtapa.isEmpty()) {
            avaliacao = new AvaliacaoDiario(codigoDiario, "Avaliação Etapa " + etapaAvaliacao, etapaAvaliacao, 1.0, 10.0);
            avaliacoes.add(avaliacao);
        } else {
            avaliacao = avaliacoesEtapa.get(0);
        }

        if (!avaliacao.notaValida(nota)) {
            throw new IllegalArgumentException(
                    "Nota " + nota + " excede a nota máxima de " + avaliacao.getNotaMaxima() + " da avaliação.");
        }

        avaliacao.lancarNota(matriculaAluno, nota);
        repository.salvarTodos(avaliacoes);
        return avaliacao;
    }

    /**
     * RF35: altera uma nota já lançada para um aluno, enquanto o diário estiver aberto.
     *
     * <p>Antes (RF34/RF35 originais): o professor alterava notas enquanto a turma não estivesse
     * fechada. Depois (Release 4): a trava passa a ser o diário, não mais a turma. Reaproveita as
     * mesmas cláusulas de guarda do RF47/RF48 — {@link #exigirDiarioEditavel(String)} e {@link
     * #exigirProfessorResponsavel(Diario, String)} — porque "editável" significa a mesma coisa em
     * todo o diário: {@link SituacaoDiario#ATIVO}.
     */
    public AvaliacaoDiario alterarNota(
            String codigoDiario,
            String matriculaProfessor,
            String matriculaAluno,
            int etapaAvaliacao,
            double novaNota) {

        if (novaNota < 0.0 || novaNota > 10.0) {
            throw new IllegalArgumentException("Nota deve estar entre 0.0 e 10.0.");
        }
        if (matriculaAluno == null || matriculaAluno.isBlank()) {
            throw new IllegalArgumentException("Matrícula do aluno não pode ser vazia.");
        }
        if (etapaAvaliacao <= 0) {
            throw new IllegalArgumentException("Etapa deve ser maior que zero.");
        }

        Diario diario = exigirDiarioEditavel(codigoDiario);
        exigirProfessorResponsavel(diario, matriculaProfessor);

        List<AvaliacaoDiario> avaliacoesEtapa = listarPorEtapa(codigoDiario, etapaAvaliacao);
        if (avaliacoesEtapa.isEmpty()) {
            throw new IllegalArgumentException(
                    "Não há avaliação lançada na etapa " + etapaAvaliacao + " deste diário.");
        }
        AvaliacaoDiario avaliacao = avaliacoesEtapa.get(0);

        if (avaliacao.getNotaAluno(matriculaAluno) == null) {
            throw new IllegalArgumentException(
                    "Não há nota lançada para o aluno "
                            + matriculaAluno
                            + " nesta avaliação. Use o lançamento de nota (RF48) primeiro.");
        }
        if (!avaliacao.notaValida(novaNota)) {
            throw new IllegalArgumentException(
                    "Nota "
                            + novaNota
                            + " excede a nota máxima de "
                            + avaliacao.getNotaMaxima()
                            + " da avaliação.");
        }

        avaliacao.lancarNota(matriculaAluno, novaNota);
        repository.salvarTodos(avaliacoes);
        return avaliacao;
    }

    /** RF48: Busca a nota lançada para um aluno em uma determinada etapa de um diário. */
    public Double buscarNota(String codigoDiario, String matriculaAluno, int etapaAvaliacao) {
        List<AvaliacaoDiario> avaliacoesEtapa = listarPorEtapa(codigoDiario, etapaAvaliacao);
        if (avaliacoesEtapa.isEmpty()) {
            return null;
        }
        return avaliacoesEtapa.get(0).getNotaAluno(matriculaAluno);
    }

    private AvaliacaoDiario exigirAvaliacao(String codigoAvaliacao) {
        AvaliacaoDiario avaliacao = buscarPorCodigo(codigoAvaliacao);
        if (avaliacao == null) {
            throw new IllegalArgumentException("Avaliação não encontrada: " + codigoAvaliacao);
        }
        return avaliacao;
    }

    private Diario exigirDiarioEditavel(String codigoDiario) {
        if (codigoDiario == null || codigoDiario.isBlank()) {
            throw new IllegalArgumentException("Código do diário não pode ser vazio.");
        }
        Diario diario = diarioService.buscarPorCodigo(codigoDiario);
        if (diario == null) {
            throw new IllegalArgumentException("Diário não encontrado: " + codigoDiario);
        }
        if (diario.getSituacao() != SituacaoDiario.ATIVO) {
            throw new IllegalArgumentException(
                    "Diário "
                            + diario.getCodigo()
                            + " não está ativo. Não é possível alterar as avaliações.");
        }
        return diario;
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
                    "Apenas o professor responsável pelo diário pode gerenciar as avaliações.");
        }
    }
}

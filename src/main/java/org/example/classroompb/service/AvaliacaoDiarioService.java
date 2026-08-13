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

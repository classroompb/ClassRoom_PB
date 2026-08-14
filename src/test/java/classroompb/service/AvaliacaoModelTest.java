package classroompb.service;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import org.example.classroompb.model.Avaliacao;
import org.example.classroompb.model.SituacaoFinal;
import org.junit.jupiter.api.Test;

class AvaliacaoModelTest {

    @Test
    void deveInicializarBoletimComValoresPadrao() {
        Avaliacao avaliacao = new Avaliacao("A001", "T001");

        assertEquals("A001", avaliacao.getMatriculaAluno());
        assertEquals("T001", avaliacao.getCodigoTurma());
        assertEquals(List.of(), avaliacao.getNotas());
        assertEquals(Map.of(), avaliacao.getNotasPorAvaliacao());
        assertEquals(0.0, avaliacao.getFrequencia());
        assertEquals(SituacaoFinal.EM_ANDAMENTO, avaliacao.getSituacao());
        assertFalse(avaliacao.isFechada());
        assertEquals(0.0, avaliacao.calcularMedia());
    }

    @Test
    void deveLancarAlterarECalcularMediaDasNotas() {
        Avaliacao avaliacao = new Avaliacao("A001", "T001");

        avaliacao.lancarNotaAvaliacao("AV1", 8.0, 10.0);
        avaliacao.lancarNotaAvaliacao("AV2", 6.0, 10.0);

        assertTrue(avaliacao.possuiNotaPara("AV1"));
        assertFalse(avaliacao.possuiNotaPara("AV3"));
        assertEquals(List.of(8.0, 6.0), avaliacao.getNotas());
        assertEquals(7.0, avaliacao.calcularMedia());

        avaliacao.alterarNotaAvaliacao("AV2", 10.0, 10.0);
        assertEquals(9.0, avaliacao.calcularMedia());
        assertEquals(10.0, avaliacao.getNotasPorAvaliacao().get("AV2").doubleValue());
    }

    @Test
    void deveRetornarCopiasDefensivasDasNotas() {
        Avaliacao avaliacao = new Avaliacao("A001", "T001");
        avaliacao.lancarNotaAvaliacao("AV1", 8.0, 10.0);

        List<Double> notas = avaliacao.getNotas();
        Map<String, Double> mapa = avaliacao.getNotasPorAvaliacao();
        notas.clear();
        mapa.clear();

        assertEquals(List.of(8.0), avaliacao.getNotas());
        assertEquals(Map.of("AV1", 8.0), avaliacao.getNotasPorAvaliacao());
    }

    @Test
    void deveValidarFrequenciaESituacao() {
        Avaliacao avaliacao = new Avaliacao("A001", "T001");

        avaliacao.setFrequencia(75.0);
        avaliacao.setSituacao(SituacaoFinal.APROVADO);

        assertEquals(75.0, avaliacao.getFrequencia());
        assertEquals(SituacaoFinal.APROVADO, avaliacao.getSituacao());
        assertThrows(IllegalArgumentException.class, () -> avaliacao.setFrequencia(-0.1));
        assertThrows(IllegalArgumentException.class, () -> avaliacao.setFrequencia(100.1));
    }

    @Test
    void deveRejeitarCodigoNotaEDuplicidadeInvalidos() {
        Avaliacao avaliacao = new Avaliacao("A001", "T001");

        assertThrows(
                IllegalArgumentException.class,
                () -> avaliacao.lancarNotaAvaliacao(null, 5.0, 10.0));
        assertThrows(
                IllegalArgumentException.class,
                () -> avaliacao.lancarNotaAvaliacao("   ", 5.0, 10.0));
        assertThrows(
                IllegalArgumentException.class,
                () -> avaliacao.lancarNotaAvaliacao("AV1", -1.0, 10.0));
        assertThrows(
                IllegalArgumentException.class,
                () -> avaliacao.lancarNotaAvaliacao("AV1", 11.0, 10.0));

        avaliacao.lancarNotaAvaliacao("AV1", 7.0, 10.0);
        assertThrows(
                IllegalArgumentException.class,
                () -> avaliacao.lancarNotaAvaliacao("AV1", 8.0, 10.0));
    }

    @Test
    void deveRejeitarAlteracaoSemNotaOuForaDoIntervalo() {
        Avaliacao avaliacao = new Avaliacao("A001", "T001");

        assertThrows(
                IllegalArgumentException.class,
                () -> avaliacao.alterarNotaAvaliacao("AV1", 5.0, 10.0));

        avaliacao.lancarNotaAvaliacao("AV1", 5.0, 10.0);
        assertThrows(
                IllegalArgumentException.class,
                () -> avaliacao.alterarNotaAvaliacao("AV1", -1.0, 10.0));
        assertThrows(
                IllegalArgumentException.class,
                () -> avaliacao.alterarNotaAvaliacao("AV1", 11.0, 10.0));
    }

    @Test
    void deveBloquearLancamentoEAlteracaoQuandoFechada() {
        Avaliacao avaliacao = new Avaliacao("A001", "T001");
        avaliacao.lancarNotaAvaliacao("AV1", 5.0, 10.0);
        avaliacao.fechar();

        assertTrue(avaliacao.isFechada());
        assertThrows(
                IllegalArgumentException.class,
                () -> avaliacao.lancarNotaAvaliacao("AV2", 7.0, 10.0));
        assertThrows(
                IllegalArgumentException.class,
                () -> avaliacao.alterarNotaAvaliacao("AV1", 7.0, 10.0));
    }

    @Test
    void deveRepresentarAvaliacaoComoTexto() {
        Avaliacao avaliacao = new Avaliacao("A001", "T001");
        avaliacao.lancarNotaAvaliacao("AV1", 8.0, 10.0);
        avaliacao.setFrequencia(90.0);

        String texto = avaliacao.toString();
        assertTrue(texto.contains("A001"));
        assertTrue(texto.contains("T001"));
        assertTrue(texto.contains("AV1=8.0"));
        assertTrue(texto.contains("90.0%"));
    }
}

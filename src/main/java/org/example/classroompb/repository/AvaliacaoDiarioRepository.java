package org.example.classroompb.repository;

import java.io.*;
import java.util.ArrayList;
import java.util.List;
import org.example.classroompb.model.AvaliacaoDiario;

/** RF47: persistência das avaliações cadastradas nos diários. */
public class AvaliacaoDiarioRepository {

    private static final String ARQUIVO = "dados/avaliacoes_diario.dat";

    public AvaliacaoDiarioRepository() {
        new File("dados").mkdirs();
    }

    @SuppressWarnings("unchecked")
    public List<AvaliacaoDiario> carregarTodos() {
        File arquivo = new File(ARQUIVO);
        if (!arquivo.exists()) return new ArrayList<>();

        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(arquivo))) {
            return (List<AvaliacaoDiario>) ois.readObject();
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("Erro ao carregar avaliações do diário: " + e.getMessage());
            return new ArrayList<>();
        }
    }

    public void salvarTodos(List<AvaliacaoDiario> avaliacoes) {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(ARQUIVO))) {
            oos.writeObject(avaliacoes);
        } catch (IOException e) {
            System.err.println("Erro ao salvar avaliações do diário: " + e.getMessage());
        }
    }
}

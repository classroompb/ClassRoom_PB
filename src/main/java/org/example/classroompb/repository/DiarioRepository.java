package org.example.classroompb.repository;

import java.io.*;
import java.util.ArrayList;
import java.util.List;
import org.example.classroompb.model.Diario;

public class DiarioRepository {

    private static final String ARQUIVO = "dados/diarios.dat";

    public DiarioRepository() {
        new File("dados").mkdirs();
    }

    @SuppressWarnings("unchecked")
    public List<Diario> carregarTodos() {
        File arquivo = new File(ARQUIVO);
        if (!arquivo.exists()) return new ArrayList<>();

        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(arquivo))) {
            return (List<Diario>) ois.readObject();
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("Erro ao carregar diários: " + e.getMessage());
            return new ArrayList<>();
        }
    }

    public void salvarTodos(List<Diario> diarios) {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(ARQUIVO))) {
            oos.writeObject(diarios);
        } catch (IOException e) {
            System.err.println("Erro ao salvar diários: " + e.getMessage());
        }
    }
}

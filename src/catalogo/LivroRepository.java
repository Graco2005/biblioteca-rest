package catalogo;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import model.Livro;

// CAMADA DE DADOS do microsserviço. Só este repositório guarda o catálogo.
// Os métodos sincronizados mantêm os IDs e os dados consistentes entre requisições.
final class LivroRepository {
    private final Map<Integer, Livro> livros = new LinkedHashMap<>();
    private int proximoId = 1;

    synchronized Livro inserir(String nome) {
        Livro livro = new Livro(proximoId++, nome);
        livros.put(livro.getId(), livro);
        return livro;
    }

    synchronized List<Livro> listar() {
        return new ArrayList<>(livros.values());
    }

    synchronized Livro buscar(int id) {
        Livro livro = livros.get(id);
        if (livro == null) {
            throw new java.util.NoSuchElementException("Livro não encontrado.");
        }
        return livro;
    }

    synchronized Livro atualizar(int id, String nome) {
        buscar(id);
        Livro atualizado = new Livro(id, nome);
        livros.put(id, atualizado);
        return atualizado;
    }

    synchronized void excluir(int id) {
        buscar(id);
        livros.remove(id);
    }
}

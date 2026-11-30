package catalogo;

import java.util.List;
import model.Livro;

// CAMADA DE NEGÓCIO. A regra de nome obrigatório saiu do controller Swing.
// Quem usa diretamente a API recebe a mesma validação de quem usa a tela.
final class LivroService {
    private final LivroRepository repository;

    LivroService(LivroRepository repository) {
        this.repository = repository;
    }

    Livro criar(String nome) {
        validarNome(nome);
        return repository.inserir(nome);
    }

    List<Livro> listar() {
        return repository.listar();
    }

    Livro buscar(int id) {
        return repository.buscar(id);
    }

    Livro atualizar(int id, String nome) {
        validarNome(nome);
        return repository.atualizar(id, nome);
    }

    void excluir(int id) {
        repository.excluir(id);
    }

    private void validarNome(String nome) {
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("Nome obrigatório.");
        }
    }
}

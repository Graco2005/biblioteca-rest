package api;

// Contrato JSON de entrada da API: o cliente envia {"nome":"Dom Casmurro"}.
// O ID é gerado no servidor para que todos os clientes usem a mesma sequência.
public record DadosLivro(String nome) {}

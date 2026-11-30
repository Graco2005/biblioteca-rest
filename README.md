# Biblioteca · Terceiro trabalho

A aplicação mantém os cadastros de livros, usuários e empréstimos. O catálogo de livros roda em um microsserviço Java com API REST própria e a interface foi adaptada para **HTML + CSS + JS** na pasta `web/`.

## Executar no Linux

1. Use um JDK 17 ou superior (`java -version`).
2. Em um terminal, execute `./1-iniciar-servico.sh` e mantenha-o aberto.
3. Acesse http://127.0.0.1:8081/ no navegador (ou execute `./2-abrir-biblioteca.sh`).
4. Na aba **Livros**, cadastre **Dom Casmurro** e acesse http://127.0.0.1:8081/livros para ver o mesmo registro em JSON.

Para recompilar após editar o código Java, feche o serviço e execute `./recompilar.sh`.

## Publicar a interface na Vercel

Como a pasta `web/` contém apenas arquivos estáticos (`index.html`, `styles.css`, `app.js`), você pode publicá-la na Vercel configurando o **Root Directory** como `web`. No campo **API do Catálogo** no topo da página, informe a URL onde o microsserviço Java (`catalogo.jar`) estiver hospedado.

## Executar no Windows

1. Extraia toda a pasta do ZIP. Use um JDK 17 ou superior.
2. Abra `1-iniciar-servico.cmd` e mantenha a janela aberta.
3. Abra `2-abrir-biblioteca.cmd`. Na aba Livros, clique em **Novo** e cadastre **Dom Casmurro**.
4. Abra http://127.0.0.1:8081/livros no navegador para ver o mesmo registro em JSON. Edite o livro na tela e atualize o navegador. Exclua o livro e atualize novamente.

O ZIP inclui os dois JARs e a biblioteca Gson para leitura e escrita de JSON. O servidor HTTP e o cliente HTTP fazem parte do JDK. Para recompilar após editar o código, feche os dois programas, execute `recompilar.cmd` e abra-os novamente.

No IntelliJ, abra a pasta que contém este README e escolha um Project SDK 17 ou superior. Execute primeiro `catalogo.CatalogoApplication` e depois `view.Main`. Também é possível iniciar com dois terminais na raiz do projeto:

```shell
java -jar dist/catalogo.jar
```

```shell
java -jar dist/biblioteca.jar
```

## Onde apontar no código

| Conceito | Arquivo e método | O que explicar |
|---|---|---|
| MVC · View | `view/Main.java` e `view/PainelCadastro.java`, ação do botão Novo | A janela monta as abas. O painel lê o nome e chama o controller associado à aba. |
| MVC · Model | `model/Livro.java` | O objeto representa um livro por ID e nome. |
| MVC · Controller e cliente REST | `controller/LivroController.java`, método criar | A ação da tela vira um POST com o nome em JSON. |
| Microsserviço | `catalogo/CatalogoApplication.java`, método main | O catálogo inicia e encerra independentemente da janela. Feche e reabra só a tela para ver que o livro continua no catálogo. |
| Entrada HTTP | `catalogo/LivroRestController.java`, método colecao | Recebe o POST, chama o serviço e devolve HTTP 201 com o livro criado. |
| Regra de negócio | `catalogo/LivroService.java`, métodos criar e validarNome | Uma tentativa com nome em branco recebe HTTP 400, inclusive quando vem de outro cliente. |
| Dados | `catalogo/LivroRepository.java`, método inserir | O repositório gera o ID e armazena o livro. A tela atualiza sua tabela consultando GET /livros. |

## Operações do catálogo

| Método | Caminho | Corpo enviado | Resposta de sucesso |
|---|---|---|---|
| GET | /livros | — | 200 com a lista |
| GET | /livros/1 | — | 200 com o livro |
| POST | /livros | {"nome":"Dom Casmurro"} | 201 com o livro e seu ID |
| PUT | /livros/1 | {"nome":"O Alienista"} | 200 com o livro atualizado |
| DELETE | /livros/1 | — | 204 sem corpo |

Os caminhos com ID usam 1 como exemplo. Um ID inexistente retorna 404. Os dados ficam em memória. Reiniciar o serviço esvazia o catálogo. Reiniciar a janela esvazia os cadastros locais de usuários e empréstimos. Se abrir a janela antes do serviço, inicie o serviço e clique em **Recarregar** na aba Livros. O deploy em nuvem é o item opcional 2.3 e fica fora desta versão.

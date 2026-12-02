Link FIGMA: https://www.figma.com/design/jqUrYkdFt5TVIenFe3lpYx/Biblioteca---Estrutura-de-Dados?node-id=0-1&t=9JEc6fEG0aScm89k-1

## API para o frontend

Ao executar `bibliotecaLeMais.Program`, a demonstração web abre no navegador e a API HTTP local fica disponível em `http://127.0.0.1:8080/api`. A porta pode ser alterada com a propriedade de sistema `biblioteca.api.port`. As rotas aceitam JSON ou `application/x-www-form-urlencoded` e permitem requisições CORS do frontend.

| Método | Rota | Campos |
| --- | --- | --- |
| `GET` | `/health` | — |
| `POST` | `/usuarios` | `nome`, `email`, `senha` (cria aluno) |
| `POST` | `/auth/login` | `email`, `senha` |
| `GET` | `/livros` | — |
| `POST` | `/livros` | `titulo`, `autor` |
| `GET` | `/exemplares` | — |
| `POST` | `/livros/{livroId}/exemplares` | `codigo` |
| `POST` | `/emprestimos` | `exemplarId`, `alunoId` |
| `POST` | `/emprestimos/{exemplarId}/devolucao` | — |
| `POST` | `/emprestimos/{exemplarId}/renovacao` | `alunoId` |
| `GET` | `/emprestimos/atrasos` | — |
| `POST` | `/reservas` | `exemplarId`, `alunoId` |
| `GET` | `/reservas?alunoId={id}` | — |
| `DELETE` | `/reservas/{reservaId}?alunoId={id}` | — |

Os limites são compartilhados: cada aluno pode manter no máximo três empréstimos e reservas ativos no total. Cada empréstimo pode ser renovado uma vez.

## Demonstração do frontend

O exemplo HTML/CSS/JavaScript está em `src/bibliotecaLeMais/view/test/`. Ele consome a API para cadastrar e autenticar alunos, cadastrar livros e exemplares, consultar o catálogo, emprestar, renovar, devolver, reservar, consultar/cancelar reservas e consultar atrasos.

No IntelliJ, basta executar a classe `bibliotecaLeMais.Program`; a página de teste será aberta no navegador. Se preferir iniciar manualmente no Windows, abra o PowerShell na pasta do projeto:

```powershell
New-Item -ItemType Directory -Force .build
javac -cp "lib\h2-2.5.252.jar" -sourcepath src -d .build src\bibliotecaLeMais\Program.java
java -cp ".build;lib\h2-2.5.252.jar" bibliotecaLeMais.Program
```

Mantenha o processo aberto enquanto usa a demonstração em `http://127.0.0.1:8080/`. A página, CSS, JavaScript e API são servidos pelo próprio `Program`, sem precisar iniciar outro servidor. Use `--api-only` para iniciar a API sem abrir o navegador, ou `--desktop` para usar o login pelo console.

O banco local usado é `banco_dados`; o campo na página permite alterar a URL base da API. Para encerrar, pare o processo pelo IDE ou use `Ctrl+C` no terminal.

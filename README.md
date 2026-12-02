Link Figma: https://www.figma.com/design/jqUrYkdFt5TVIenFe3lpYx/Biblioteca---Estrutura-de-Dados?node-id=0-1&t=9JEc6fEG0aScm89k-1

### Como executar

Requisitos: JDK 17 (ou superior) e o arquivo `lib\h2-2.5.252.jar` já incluído no projeto.

**Pelo IntelliJ:** abra o projeto, configure o JDK, confirme que a raiz do projeto é o *Working directory* da configuração e execute `bibliotecaLeMais.Program`. A aplicação inicia o servidor, imprime os endereços no console e abre o navegador; mantenha o processo ativo.

**Pelo PowerShell**, a partir da raiz do projeto:

```powershell
New-Item -ItemType Directory -Force .build | Out-Null
javac -cp "lib\h2-2.5.252.jar" -sourcepath src -d .build src\bibliotecaLeMais\Program.java
java -cp ".build;lib\h2-2.5.252.jar" bibliotecaLeMais.Program
```

Depois de compilar uma vez, os próximos inícios podem usar apenas o comando `java`. `Program` imprime e serve estas URLs:

- Frontend: `http://127.0.0.1:8080/`
- API: `http://127.0.0.1:8080/api`
- Verificação: `http://127.0.0.1:8080/api/health`

Se a porta 8080 estiver ocupada, passe outra ao iniciar, por exemplo `java -Dbiblioteca.api.port=8081 -cp ".build;lib\h2-2.5.252.jar" bibliotecaLeMais.Program`. Para impedir a abertura automática do navegador, use `-Dbiblioteca.abrir.navegador=false`. O diretório do frontend pode ser configurado com `-Dbiblioteca.frontend.dir="caminho\para\view\frontend"`. Para encerrar, use `Ctrl+C` no terminal ou pare a execução na IDE.

O banco H2 é local, usa a URL `jdbc:h2:./banco_dados` e é criado/migrado na primeira conexão; rode a aplicação com a raiz do projeto como diretório de trabalho para usar `banco_dados.mv.db` que já está no repositório. O cadastro comum cria contas de aluno. A chave de demonstração de bibliotecário já está em `biblioteca.properties`; escolha Bibliotecário no formulário e informe `LeMaisBibliotecario2026`. Para trocá-la, edite esse arquivo uma única vez. A chave do arquivo é apenas para uso local/apresentação; para sobrescrevê-la sem editar o arquivo, também é possível configurar `-Dbiblioteca.chave.bibliotecario=sua-chave` como opção de JVM.

### Rotas HTTP

As rotas abaixo são relativas a `http://127.0.0.1:8080/api`. A API aceita JSON e `application/x-www-form-urlencoded`; o servidor também entrega os arquivos estáticos do frontend na mesma origem.

| Método | Rota | Campos / finalidade |
| --- | --- | --- |
| `GET` | `/health` | Estado do servidor |
| `POST` | `/usuarios` | `nome`, `email`, `senha`; cria aluno |
| `POST` | `/usuarios/bibliotecario` | `nome`, `email`, `senha`, `chave`, `telefone` opcional; exige `biblioteca.chave.bibliotecario` configurada no servidor |
| `PUT` | `/usuarios/{usuarioId}` | `nome`, `telefone`; atualiza os dados do perfil |
| `POST` | `/auth/login` | `email`, `senha`; retorna o usuário ou `401` |
| `GET` | `/livros?busca={termo}` | Busca por título/autor; sem termo lista todos |
| `POST` | `/livros` | `titulo`, `autor` |
| `GET` | `/exemplares` | Lista exemplares, status e livro relacionado |
| `POST` | `/livros/{livroId}/exemplares` | `codigo` |
| `GET` | `/emprestimos` | Empréstimos ativos; aceita `?alunoId={id}` para filtrar |
| `POST` | `/emprestimos` | `exemplarId`, `alunoId`; registra empréstimo |
| `POST` | `/emprestimos/{exemplarId}/devolucao` | Confirma devolução e calcula multa |
| `POST` | `/emprestimos/{exemplarId}/renovacao` | `alunoId`; renova dentro das regras |
| `GET` | `/emprestimos/atrasos` | Lista empréstimos vencidos |
| `POST` | `/reservas` | `exemplarId`, `alunoId`; exige exemplar disponível |
| `GET` | `/reservas?alunoId={id}` | Lista reservas do aluno |
| `DELETE` | `/reservas/{reservaId}?alunoId={id}` | Cancela a reserva do próprio aluno |

### Funcionalidades para apresentação

**Backend:** `ApiRouter` encaminha requisições HTTP para `AuthService`, `LivroService`, `EmprestimoService` e `ReservaService`; `ApiJson` converte modelos e erros para JSON. Os DAOs executam consultas parametrizadas no H2. `ConexaoH2` cria as tabelas `usuarios`, `livros`, `exemplares`, `emprestimos` e `reservas`, além dos índices para consultas de empréstimos/reservas ativos. A consulta de empréstimos ativos usa junções entre empréstimo, exemplar, livro e usuário; a de atrasos filtra empréstimos ainda abertos cuja data limite já passou.

`EmprestimoService` valida perfil de aluno e disponibilidade, aplica limite combinado de três livros entre empréstimos e reservas, define prazo inicial de sete dias, permite uma renovação por mais sete dias (se ainda estiver no prazo) e calcula multa de R$ 2,00 por dia de atraso na devolução. A devolução atualiza o empréstimo e o status do exemplar em transação; exemplar reservado volta ao status disponível quando a reserva é cancelada. `ReservaService` impede duplicidade e garante que apenas o titular cancele sua reserva.

**Frontend:** `js/api.js` centraliza `fetch`, JSON e mensagens HTTP; `js/integration.js` conecta as telas aos endpoints. Login/cadastro integram autenticação; catálogo/busca consomem livros e exemplares; aluguel, reserva, renovação, devolução e cancelamento executam as rotas correspondentes; perfil edita nome/telefone e consulta empréstimos; botão Sair encerra a sessão local; painel mostra empréstimos ativos/atrasados e cadastra livros/exemplares.

### Limites da API atual

- O modelo de livro fornece apenas título e autor e a API atual retorna somente livros. Os filtros visuais de gênero, idade, tipo, ano e outras categorias não têm metadados/rotas correspondentes; a busca funcional é por título e autor.
- A API armazena nome e telefone; CPF não faz parte do modelo persistido.
- Favoritos e identidade da sessão ficam no `localStorage` do navegador (a API não fornece rotas para favoritos nem token de autenticação); o logout remove a identidade local, e a lista de empréstimos e reservas é consultada no H2.
- O painel é encaminhado pelo perfil recebido no login e protegido na navegação do frontend; a API ainda não autentica/autorizada cada rota com token. A configuração atual é adequada para execução local, não para exposição pública.

Para a arquitetura, a modelagem das tabelas, os métodos principais, as consultas e os fluxos detalhados, consulte `DESENVOLVEDORES.md`.

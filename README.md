Link Figma: https://www.figma.com/design/jqUrYkdFt5TVIenFe3lpYx/Biblioteca---Estrutura-de-Dados?node-id=0-1&t=9JEc6fEG0aScm89k-1

### Como executar

Requisito: JDK 17 ou superior instalado e disponível no `PATH` (`java` e `javac`). O driver H2 já está incluído em `lib`; não é necessário configurar dependências ou classpath na IDE.

- **Windows:** na raiz do projeto, clique duas vezes em `iniciar.bat` ou execute `.\iniciar.bat` no PowerShell.
- **macOS/Linux:** na raiz do projeto, execute `sh iniciar.sh`.
- **IntelliJ IDEA:** abra a pasta raiz do projeto e selecione a configuração compartilhada **Biblioteca Lê+** na lista de Run. Ela compila o módulo e executa `bibliotecaLeMais.Program` com a raiz como diretório de trabalho e o H2 no classpath. O `iniciar.bat` continua sendo a opção para iniciar sem usar a IDE.
- **Outra IDE:** execute o script correspondente no terminal integrado; não é necessário configurar classpath manualmente.

Os scripts compilam o código automaticamente para `.build` e iniciam a aplicação usando o H2 local. Eles também definem a raiz do projeto como diretório de trabalho, de modo que a aplicação encontre `biblioteca.properties`, `banco_dados.mv.db` e os arquivos do frontend independentemente de onde o script foi chamado. Para verificar apenas a compilação, sem iniciar o servidor, passe `--build-only` (`.\iniciar.bat --build-only` ou `sh iniciar.sh --build-only`). Argumentos adicionais são encaminhados ao `Program`, por exemplo `--api-only` para não abrir o navegador.

Depois de iniciar, `Program` imprime e serve estas URLs:

- Frontend: `http://127.0.0.1:8080/`
- API: `http://127.0.0.1:8080/api`
- Verificação: `http://127.0.0.1:8080/api/health`

Se a porta 8080 estiver ocupada, configure `biblioteca.api.port=8081` em `biblioteca.properties` e reinicie. Para impedir a abertura automática do navegador, configure `biblioteca.abrir.navegador=false` no mesmo arquivo ou passe `--api-only` ao script. Para encerrar, use `Ctrl+C` no terminal.

O banco H2 é local, usa a URL `jdbc:h2:./banco_dados` e é criado/migrado na primeira conexão; rode a aplicação com a raiz do projeto como diretório de trabalho para usar `banco_dados.mv.db` que já está no repositório. O cadastro comum cria contas de aluno. A chave de demonstração de bibliotecário já está em `biblioteca.properties`; escolha Bibliotecário no formulário e informe `LeMaisBibliotecario2026`. Para trocá-la, edite esse arquivo uma única vez. A chave do arquivo é apenas para uso local/apresentação; para sobrescrevê-la sem editar o arquivo, também é possível configurar `-Dbiblioteca.chave.bibliotecario=sua-chave` como opção de JVM.

Por padrão, na primeira inicialização de cada banco, `Program` inclui dados demonstrativos uma única vez: 10 livros, 25 exemplares em quantidades variadas, dois alunos, um bibliotecário, reserva ativa, empréstimos no prazo, um empréstimo vencido e uma devolução com multa. A rotina é transacional e usa um marcador para não duplicar os dados nas próximas inicializações. Para desativar antes da primeira execução, altere `biblioteca.dados.demo=true` para `false` em `biblioteca.properties`.

Contas de demonstração (use os campos de login):

| Perfil | E-mail | Senha |
| --- | --- | --- |
| Aluno (com empréstimo vencendo em 2 dias) | `aluno.demo@biblioteca.local` | `AlunoDemo2026!` |
| Aluno (com reserva e empréstimo renovado) | `aluno2.demo@biblioteca.local` | `AlunoDemo2026!` |
| Bibliotecário | `bibliotecario.demo@biblioteca.local` | `BiblioDemo2026!` |

As páginas internas têm a seta **← Voltar**, que retorna à tela visitada anteriormente. A opção **Renovar** só aparece quando faltam até dois dias para o vencimento (incluindo o próprio dia do vencimento); empréstimos atrasados ou já renovados não podem ser renovados. O backend aplica a mesma janela, mesmo se a rota for chamada diretamente.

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
| `POST` | `/livros/{livroId}/exemplares` | `quantidade` (de 1 a 100); cadastra as cópias em lote e retorna os exemplares com IDs gerados |
| `GET` | `/emprestimos` | Empréstimos ativos; aceita `?alunoId={id}` para filtrar |
| `POST` | `/emprestimos` | `exemplarId`, `alunoId`; registra empréstimo |
| `POST` | `/emprestimos/{exemplarId}/devolucao` | Confirma devolução e calcula multa |
| `POST` | `/emprestimos/{exemplarId}/renovacao` | `alunoId`; renova uma vez, somente nos dois dias anteriores ao vencimento |
| `GET` | `/emprestimos/atrasos` | Lista empréstimos vencidos |
| `POST` | `/reservas` | `exemplarId`, `alunoId`; exige exemplar disponível |
| `GET` | `/reservas?alunoId={id}` | Lista reservas do aluno |
| `DELETE` | `/reservas/{reservaId}?alunoId={id}` | Cancela a reserva do próprio aluno |

### Funcionalidades para apresentação

**Backend:** `ApiRouter` encaminha requisições HTTP para `AuthService`, `LivroService`, `EmprestimoService` e `ReservaService`; `ApiJson` converte modelos e erros para JSON. Os DAOs executam consultas parametrizadas no H2. `ConexaoH2` cria as tabelas `usuarios`, `livros`, `exemplares`, `emprestimos` e `reservas`, além dos índices para consultas de empréstimos/reservas ativos. A consulta de empréstimos ativos usa junções entre empréstimo, exemplar, livro e usuário; a de atrasos filtra empréstimos ainda abertos cuja data limite já passou.

`EmprestimoService` valida perfil de aluno e disponibilidade, aplica limite combinado de três livros entre empréstimos e reservas, define prazo inicial de sete dias, permite uma renovação por mais sete dias apenas nos dois dias anteriores ao vencimento e calcula multa de R$ 2,00 por dia de atraso na devolução. A devolução atualiza o empréstimo e o status do exemplar em transação; exemplar reservado volta ao status disponível quando a reserva é cancelada. `ReservaService` impede duplicidade e garante que apenas o titular cancele sua reserva.

**Frontend:** `js/api.js` centraliza `fetch`, JSON e mensagens HTTP; `js/integration.js` conecta as telas aos endpoints e mantém o histórico SPA usado pelas setas de retorno. Login/cadastro integram autenticação; catálogo/busca consomem livros e exemplares; aluguel, reserva, renovação (exibida apenas nos dois dias finais), devolução e cancelamento executam as rotas correspondentes; perfil edita nome/telefone e consulta empréstimos; botão Sair encerra a sessão local; painel mostra empréstimos ativos/atrasados e cadastra livros e quantidades de exemplares. Cada exemplar exibe seu ID gerado como código único.

### Limites da API atual

- O modelo de livro fornece apenas título e autor e a API atual retorna somente livros. Os filtros visuais de gênero, idade, tipo, ano e outras categorias não têm metadados/rotas correspondentes; a busca funcional é por título e autor.
- A API armazena nome e telefone; CPF não faz parte do modelo persistido.
- Favoritos e identidade da sessão ficam no `localStorage` do navegador (a API não fornece rotas para favoritos nem token de autenticação); o logout remove a identidade local, e a lista de empréstimos e reservas é consultada no H2.
- O painel é encaminhado pelo perfil recebido no login e protegido na navegação do frontend; a API ainda não autentica/autorizada cada rota com token. A configuração atual é adequada para execução local, não para exposição pública.

Para a arquitetura, a modelagem das tabelas, os métodos principais, as consultas e os fluxos detalhados, consulte `DESENVOLVEDORES.md`.

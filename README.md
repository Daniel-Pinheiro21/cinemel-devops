# CineMel

> [!NOTE]
> **Projeto acadêmico em duas fases.** O CineMel foi desenvolvido para a disciplina de Engenharia de Software e agora é reaproveitado no **Projeto Final de Desenvolvimento de Sistemas (backend)**. Nesta fase ganhou login com JWT, perfis de acesso, CRUD de usuários, camada de serviço, tratamento global de erros e banco em Docker. Veja a seção [Projeto de Backend](#projeto-de-backend).

API REST para gerenciar o catálogo de filmes, a programação e as reservas de um cinema. É uma aplicação Java 17 com Spring Boot 4, Spring MVC, Spring Security (JWT), Spring Data JPA/Hibernate, PostgreSQL e Swagger.

A interface do cliente apresenta a programação e permite reservar um assento sem pagamento, depois de entrar na conta. A barra inferior dá acesso a Início, Filmes, Comprar e Perfil. A ficha do filme agrupa as sessões por dia e informa sala, formato e áudio. O Perfil mostra a conta logada, separa reservas futuras do histórico e permite copiar os códigos dos comprovantes. A área de gestão é exclusiva do administrador e pede confirmação para cadastrar, editar e excluir registros.

## Projeto de Backend

### Como o enunciado é atendido

| Requisito do projeto | Onde está |
|---|---|
| Tela e API de login com autenticação segura | `login.html` + `POST /auth/login`, `POST /auth/registrar`, `GET /auth/me`. Token JWT assinado (HS256) com validade configurável |
| Armazenamento adequado de credenciais | Senhas guardadas somente como hash **BCrypt** (`Usuario.senhaHash`); a API nunca devolve o hash. Segredo do JWT e senha do admin vêm de variáveis de ambiente |
| CRUD completo das entidades principais | Filmes, salas, assentos, sessões e usuários (`POST`, `GET`, `GET /{id}`, `PUT /{id}`, `DELETE /{id}`); reservas com criação, consulta e cancelamento |
| Swagger bem documentado | `/docs`: descrição do fluxo de login, botão **Authorize** (Bearer JWT), tags por módulo, exemplos nos DTOs e respostas 400/401/403/404/409 |
| Tratamento elegante de erros | `GlobalExceptionHandler`: todas as falhas viram `application/problem+json` (RFC 7807) em português, sem stack trace |
| Pelo menos 5 testes automatizados | **40 testes** (JUnit 5, MockMvc, Mockito, `@DataJpaTest`), sendo 17 novos para login, permissões, usuários e regras de reserva |
| Banco em container Docker + ORM | `docker-compose.yml` com PostgreSQL 16 e a API; persistência com JPA/Hibernate |
| Arquitetura limpa e Clean Code | Pacotes por módulo com camadas Controller → Service → Repository, DTOs validados e exceções de domínio |
| README com guia de uso | Este arquivo |

### Arquitetura

```mermaid
flowchart LR
    UI["Frontend<br/>index.html · login.html · gestao.html"] -->|"HTTP + Bearer JWT"| SEC["Spring Security<br/>filtro JWT + regras por papel"]
    SEC --> C["Controllers<br/>(HTTP, validação @Valid)"]
    C --> S["Services<br/>(regras de negócio, @Transactional)"]
    S --> R["Repositories<br/>(Spring Data JPA)"]
    R --> DB[("PostgreSQL<br/>container Docker")]
    C -. exceções .-> H["GlobalExceptionHandler<br/>(RFC 7807)"]
```

| Pacote | Responsabilidade |
|---|---|
| `auth` | Casos de uso de login e cadastro de cliente |
| `seguranca` | Configuração do Spring Security, emissão de tokens JWT, respostas 401/403 e criação do admin inicial |
| `usuario` | Entidade `Usuario`, papéis `ADMIN`/`CLIENTE` e CRUD de usuários |
| `catalogo`, `sala`, `sessao`, `reserva` | Módulos de negócio, cada um com controller, service, repository, entidade e DTOs |
| `compartilhado` | Exceções de domínio, `GlobalExceptionHandler` e utilitários comuns |

Os controllers só traduzem HTTP; toda regra fica nos services, que lançam exceções de domínio (`RecursoNaoEncontradoException`, `ConflitoException`, `RegraNegocioException`). O handler global converte cada exceção no status HTTP correto.

### Perfis de acesso e endpoints

| Acesso | Endpoints |
|---|---|
| Público | `POST /auth/login`, `POST /auth/registrar`, `GET` de `/filmes`, `/salas`, `/assentos`, `/sessoes`, `GET /reservas/disponibilidade/{sessaoId}`, `GET /reservas/{codigo}/status`, páginas e `/docs` |
| Logado (CLIENTE ou ADMIN) | `GET /auth/me`, `POST /reservas`, `GET /reservas/minhas` |
| Somente ADMIN | `POST`/`PUT`/`DELETE` de filmes, salas, assentos e sessões; `GET /reservas`; `DELETE /reservas/{sessaoId}/{assentoId}/{referencia}`; todo `/usuarios` |

Exemplo de login:

```http
POST /auth/login
Content-Type: application/json

{ "email": "admin@cinemel.com", "senha": "Admin@123" }
```

```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "tipo": "Bearer",
  "expiraEm": "2026-12-09T20:40:55Z",
  "usuario": { "id": 1, "nome": "Administrador CineMel", "email": "admin@cinemel.com", "papel": "ADMIN" }
}
```

Envie o token nas próximas chamadas: `Authorization: Bearer <token>`.

### Tratamento de erros

Todas as respostas de erro seguem o mesmo formato. Exemplo de validação (`POST /auth/registrar` com dados inválidos):

```json
{
  "type": "about:blank",
  "title": "Requisição inválida",
  "status": 400,
  "detail": "Há campos inválidos na requisição.",
  "instance": "/auth/registrar",
  "campos": { "email": "Informe um e-mail válido.", "senha": "A senha deve ter entre 6 e 72 caracteres." }
}
```

| Situação | Status | Exemplo de `detail` |
|---|---|---|
| Campos inválidos ou JSON mal formatado | 400 | `Há campos inválidos na requisição.` |
| Sem token, token adulterado ou expirado, senha errada | 401 | `Faça login para acessar este recurso.` / `E-mail ou senha inválidos.` |
| Cliente tentando operação de gestão | 403 | `Você não tem permissão para acessar este recurso.` |
| Registro inexistente | 404 | `Filme não encontrado.` |
| Conflito com dados existentes | 409 | `Esse assento já foi reservado para esta sessão.` |
| Falha inesperada | 500 | `Ocorreu um erro inesperado. Tente novamente em instantes.` (detalhes só no log) |

| Recurso | Rota | O que representa |
|---|---|---|
| Filmes | `/filmes` | Título, classificação, duração e situação no catálogo |
| Salas | `/salas` | Sala e dimensões de sua grade de assentos |
| Assentos | `/assentos` | Fileira, número e tipo de assento em uma sala |
| Sessões | `/sessoes` | Exibição de um filme em uma sala, com horário, formato, áudio e preço |
| Reservas | `/reservas` | Reserva de um assento em uma sessão e geração do código do comprovante |

Na aba **Reservas** da Gestão, `GET /reservas` lista filme, sala, horário e assento das reservas confirmadas. O botão **Cancelar reserva** pede confirmação e libera o lugar somente na sessão selecionada. A lista omite os códigos de comprovante.

As rotas de filmes, salas, assentos e sessões permitem cadastrar, listar, consultar por ID, atualizar e excluir. Uma sessão só é cadastrada quando o filme e a sala informados existem. O cliente usa `GET /reservas/disponibilidade/{sessaoId}` para ver os lugares e `POST /reservas` para confirmar uma reserva.

## Requisitos funcionais

| ID | Requisito implementado |
|---|---|
| RF01 | Cadastrar, listar, consultar por ID, atualizar e excluir filmes. |
| RF02 | Cadastrar, listar, consultar por ID, atualizar e excluir salas. |
| RF03 | Cadastrar, listar, consultar por ID, atualizar e excluir assentos vinculados a salas. |
| RF04 | Cadastrar, listar, consultar por ID, atualizar e excluir sessões vinculadas a filmes e salas. |
| RF05 | Consultar os horários e assentos de uma sessão, confirmar uma reserva sem pagamento e receber um comprovante. |
| RF06 | Editar preferências do perfil no navegador; o nome e o e-mail exibidos vêm da conta logada. |
| RF07 | Consultar reservas confirmadas na Gestão, com filme, sala, horário, assento e método de pagamento simulado ou indicação de reserva sem cobrança. |
| RF08 | Cancelar uma reserva pela Gestão após confirmação e liberar o assento somente na sessão correspondente. |
| RF09 | Listar no Perfil as reservas da conta logada, buscadas no servidor (`GET /reservas/minhas`); reservas canceladas deixam de aparecer. |
| RF10 | Simular opcionalmente pagamento por Pix, cartão de crédito, cartão de débito ou boleto ao confirmar a reserva. O Pix exibe QR Code e código copiável de exemplo. |
| RF11 | Entrar com e-mail e senha pela tela de login e receber um token de acesso. |
| RF12 | Criar uma conta de cliente pela tela de login, já entrando no sistema. |
| RF13 | Encerrar a sessão (Sair) no site do cliente e na Gestão. |
| RF14 | Cadastrar, listar, consultar, atualizar e excluir usuários e definir o perfil de acesso (ADMIN ou CLIENTE) pela Gestão. |
| RF15 | Exibir na Gestão o e-mail do cliente responsável por cada reserva. |

## Requisitos não funcionais

| ID | Requisito implementado |
|---|---|
| RNF01 | A API de demonstração está disponível por HTTPS. |
| RNF02 | As operações HTTP e seus esquemas podem ser consultados e executados pela interface Swagger UI. |
| RNF03 | Os dados do ambiente hospedado são persistidos em PostgreSQL. |
| RNF04 | O GitHub Actions executa a suíte automatizada antes de construir a imagem Docker. O deploy automático da `main` depende da aprovação da CI. |
| RNF05 | A interface web adapta a navegação e os formulários a telas pequenas. |
| RNF06 | A simulação dispensa a coleta de dados bancários e de cartão e funciona sem serviços de pagamento externos. |
| RNF07 | Segurança: autenticação stateless por JWT assinado, senhas com hash BCrypt e segredos fornecidos por variáveis de ambiente. |
| RNF08 | Erros padronizados no formato RFC 7807, com mensagens em português e sem exposição de detalhes internos. |
| RNF09 | O banco de dados e a API sobem em containers com um único comando (`docker compose up --build`). |
| RNF10 | O código segue camadas (controller, service, repository) e é coberto por testes automatizados executados na CI. |

## Regras de negócio

| ID | Regra implementada |
|---|---|
| RN01 | Para criar ou atualizar uma sessão, o filme e a sala informados devem existir. Uma referência ausente retorna HTTP 404. |
| RN02 | Para criar ou atualizar um assento, a sala informada deve existir. Uma sala ausente retorna HTTP 404. |
| RN03 | Uma sala só pode ter um assento para cada combinação de fileira e número. A API retorna HTTP 409 se houver conflito. Outras salas podem usar a mesma combinação. |
| RN04 | O estado do filme pode ser `EM_CARTAZ` ou `EM_BREVE`. |
| RN05 | O formato da sessão pode ser `DOIS_D`, `TRES_D` ou `IMAX`. O áudio pode ser `DUBLADO` ou `LEGENDADO`. |
| RN06 | O tipo do assento pode ser `NORMAL`, `PCD`, `OBESO` ou `ACOMPANHANTE`. |
| RN07 | Cada assento pertence à sala da sessão e só pode ser reservado uma vez por sessão. Uma tentativa concorrente de reservar o mesmo lugar retorna HTTP 409. |
| RN08 | A área de gestão bloqueia a edição e a exclusão de uma sessão ou assento vinculados a reservas. |
| RN09 | A reserva pode ser confirmada diretamente ou após a confirmação da simulação pelo usuário. O QR Code e o código exibem apenas um texto de demonstração e o fluxo é concluído sem cobrança. |
| RN10 | Somente usuários logados podem reservar, e cada reserva fica vinculada ao cliente que a fez. |
| RN11 | Somente o ADMIN cadastra, altera e exclui filmes, salas, assentos, sessões e usuários, e lista ou cancela reservas. Visitantes apenas consultam a programação. |
| RN12 | O e-mail do usuário é único (sem diferenciar maiúsculas). O cadastro público sempre cria um CLIENTE. |
| RN13 | O sistema precisa manter ao menos um ADMIN: não é possível excluir nem rebaixar o último administrador. |
| RN14 | A mensagem de login inválido é a mesma para e-mail inexistente e senha errada, para não revelar quais contas existem. |
| RN15 | Filmes com sessões, salas com assentos ou sessões e usuários com reservas não podem ser excluídos (HTTP 409). |

### Reenvio de requisições

Repetir um `GET` apenas consulta os dados. Repetir um `POST` válido para filmes, salas ou sessões pode gerar outro registro com novo ID. Para assentos, a primeira gravação retorna HTTP 201 e a tentativa de cadastrar novamente a mesma combinação de sala, fileira e número retorna HTTP 409 com uma mensagem de conflito.

## Requisitos de dados

| ID | Entidade | Dados obrigatórios na persistência | Dados opcionais e restrições |
|---|---|---|---|
| RD01 | Filme | Título (até 150 caracteres) e situação | Sinopse (até 2.000 caracteres), duração em minutos, classificação (até 3 caracteres), data de estreia e URL do pôster |
| RD02 | Sala | Nome (até 50 caracteres) | Total de fileiras e quantidade de assentos por fileira, ambos inteiros |
| RD03 | Assento | Sala existente, fileira (até 2 caracteres), número inteiro e tipo | A combinação de sala, fileira e número é única |
| RD04 | Sessão | Filme e sala existentes, data e hora, formato, áudio e preço base | O preço admite até 10 dígitos, sendo 2 decimais |
| RD05 | Reserva | Sessão existente e assento da sala correspondente | Código UUID gerado pelo sistema, combinação única de sessão e assento e cliente que reservou (opcional apenas para reservas anteriores ao login) |
| RD06 | Perfil local | Nome e sobrenome | Foto de demonstração, data de nascimento, sexo, telefones, endereço e preferências. As alterações ficam no navegador |
| RD07 | Pagamento simulado | Método (`PIX`, `CREDITO`, `DEBITO` ou `BOLETO`) quando há simulação | Campo opcional na reserva. O código ilustrativo do Pix é fixo e não é persistido. |
| RD08 | Usuário | Nome (até 100 caracteres), e-mail único (até 150), hash BCrypt da senha e papel (`ADMIN` ou `CLIENTE`) | A senha em texto puro nunca é persistida nem devolvida |

Filmes, salas, assentos, sessões e usuários têm IDs numéricos. Uma sala pode ter vários assentos e sessões, um filme pode aparecer em várias sessões e um usuário pode ter várias reservas. A reserva usa um código UUID e dispensa dados bancários ou de cartão.

## Executar o projeto

### Com Docker (recomendado)

Requisito: Docker Desktop (ou Docker Engine com Compose).

```bash
cp .env.example .env        # opcional: ajuste senhas e o segredo do JWT
docker compose up --build
```

O Compose sobe três containers: `cinemel-db` (PostgreSQL 16, com volume persistente), `cinemel-api` (a aplicação, que espera o banco ficar saudável) e `cinemel-adminer` (painel web do banco). Depois abra:

| Endereço | O que é |
|---|---|
| <http://localhost:8080/login.html> | Tela de login e criação de conta |
| <http://localhost:8080/> | Site do cliente (programação e reservas) |
| <http://localhost:8080/gestao.html> | Gestão do cinema (somente ADMIN) |
| <http://localhost:8080/docs> | Swagger UI |
| <http://localhost:8081> | Adminer: painel web para consultar as tabelas do banco |

Para ver os dados no Adminer, entre com Sistema **PostgreSQL**, Servidor `db`, Usuário e Senha iguais a `DB_USER`/`DB_PASSWORD` e Base de dados `cinemel`. A tabela `usuario` mostra as contas cadastradas; a senha aparece só como hash BCrypt (`senha_hash`).

O PostgreSQL fica exposto em `localhost:5433` para ferramentas como DBeaver ou pgAdmin. Essa porta fala o protocolo do banco, não HTTP, então não abre no navegador.

Na primeira inicialização é criado o administrador `admin@cinemel.com` / `Admin@123` (altere com `ADMIN_EMAIL` e `ADMIN_SENHA`). Para encerrar: `docker compose down` (acrescente `-v` para apagar os dados).

### Sem Docker

Use Java 17 e um PostgreSQL com o banco `cinemel`. Configure, se necessário, `DB_URL`, `DB_USER`, `DB_PASSWORD` e `JWT_SECRET` (mínimo de 32 caracteres). No Windows, execute `.\mvnw.cmd spring-boot:run`; no Linux ou macOS, `./mvnw spring-boot:run`.

### Variáveis de ambiente

| Variável | Padrão | Uso |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/cinemel` | Conexão JDBC |
| `DB_USER` / `DB_PASSWORD` | `postgres` / `postgres` | Credenciais do banco |
| `JWT_SECRET` | valor de desenvolvimento | Segredo HS256 dos tokens; **troque em produção** |
| `JWT_EXPIRACAO_MINUTOS` | `120` | Validade do token |
| `ADMIN_NOME` / `ADMIN_EMAIL` / `ADMIN_SENHA` | `Administrador CineMel` / `admin@cinemel.com` / `Admin@123` | Admin criado se ainda não houver nenhum |

### Usar a API pelo Swagger

1. Abra `/docs` e execute `POST /auth/login` com o admin.
2. Copie o `token` da resposta, clique em **Authorize** e cole o valor.
3. Agora as operações protegidas (por exemplo, `POST /filmes`) respondem normalmente. Sem token elas retornam 401; com um token de CLIENTE, 403.

## Testes e integração contínua

Execute `.\mvnw.cmd clean test` (Windows) ou `./mvnw clean test` (Linux/macOS). Os testes usam H2 em memória, então não precisam do Docker. A suíte tem 40 casos, incluindo login válido e inválido, token adulterado, permissões por papel, hash BCrypt, validação de campos, CRUD de usuários e reservas concorrentes.

- [Cenários de testes e comandos para a demonstração](docs/cenarios-de-testes.md)
- [Workflow de integração contínua](.github/workflows/ci.yml)

## Publicação da demonstração

Durante o projeto, o Render hospedou a aplicação de demonstração. A publicação automática da branch `main` dependia da aprovação da integração contínua.

## Proposta de observabilidade

Observabilidade é entender o que acontece dentro do sistema usando a telemetria que ele gera. No CineMel, uma **métrica** mostra se muitas reservas estão ficando lentas, um **log** registra o resultado de uma tentativa e um **trace** acompanha essa tentativa pelas etapas da API e do banco. A integração das ferramentas abaixo é uma proposta.

| Ferramenta | O que faz | Como usar no CineMel |
|---|---|---|
| Prometheus | Coleta e armazena métricas ao longo do tempo. | Acompanhar o tempo de resposta de `POST /reservas` e contar respostas `201`, `409` e `500`. |
| Grafana | Consulta fontes de dados e exibe painéis. Também pode avaliar regras de alerta. | Mostrar o tempo de resposta no painel e avisar se a lentidão persistir por vários minutos. |
| Elastic Stack (ELK) | Reúne ferramentas para processar, indexar e consultar logs. O Logstash processa os eventos, o Elasticsearch os indexa e o Kibana permite explorá-los. | Pesquisar tentativas por horário, resultado ou identificador da requisição, sem registrar códigos de comprovante. |
| OpenTelemetry | Instrumenta aplicações para gerar e exportar telemetria, incluindo traces, métricas e logs. | Acompanhar a confirmação de uma reserva em um trace e medir quanto tempo foi gasto na API e na consulta ao banco. |

Por exemplo, se as confirmações começarem a demorar, o painel e o alerta ajudam a detectar o problema antes de surgirem muitas falhas. A equipe consulta os logs para identificar tentativas afetadas e examina os traces para localizar a demora. Depois da correção, compara as métricas de antes e depois. Um `409` pode ser esperado quando o lugar já está ocupado. Um aumento de `500` indica falhas internas a investigar.

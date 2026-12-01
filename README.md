# SaborJá — pedidos e entregas para restaurantes locais

Plataforma web de delivery próprio para restaurantes de pequeno e médio porte.
O projeto segue a **Opção A — Arquitetura RESTful API + Front-End separado**:

| Camada | Pasta | Tecnologia |
| --- | --- | --- |
| **Back-end** (`saborja-api`) | `src/` | Java 21 · Spring Boot 3.3 · Spring Data JPA · Spring Security + JWT · springdoc-openapi |
| **Front-end** | `frontend/` | HTML, CSS e JavaScript nativos, consumindo a API via `fetch` (JSON) |
| **Documentação da API** | `/swagger-ui.html` | OpenAPI 3 + Swagger UI |

O back-end não renderiza telas: expõe apenas JSON em `/api/v1/**`. O front-end é um conjunto de páginas
estáticas, servido em outra origem, que conversa com a API por HTTP (CORS liberado).

## Como executar

Pré-requisitos: **JDK 21** e **Maven 3.9+** (Docker só para usar PostgreSQL).

### 1. API (porta 8080)

```bash
mvn spring-boot:run
```

> **Windows com acento no caminho** (ex.: `C:\...\programação web\...`): o `spring-boot:run` pode
> falhar com `ClassNotFoundException: br.com.saborja.SaborjaApplication`. Nesse caso gere o jar e
> execute-o diretamente (ou mova o projeto para um caminho sem acentos):
>
> ```bash
> mvn package -DskipTests
> java -jar target/saborja-api-0.1.0-SNAPSHOT.jar
> ```

O perfil `dev` (padrão) usa H2 em memória e carrega **dados de demonstração**: categorias,
4 restaurantes com cardápio, um pedido entregue e avaliado, e as contas abaixo (senha `senha123`):

| Perfil | E-mail |
| --- | --- |
| Cliente | `cliente@saborja.com` |
| Restaurante | `restaurante@saborja.com` (Pizzaria e Sushi) · `restaurante2@saborja.com` |
| Entregador | `entregador@saborja.com` |
| Administrador | `admin@saborja.com` |

- **Swagger UI:** http://localhost:8080/swagger-ui.html (a raiz `/` também redireciona para lá)
- Contrato OpenAPI (JSON): http://localhost:8080/v3/api-docs
- Console H2: http://localhost:8080/h2-console (JDBC URL `jdbc:h2:mem:saborja`, usuário `sa`, sem senha)

Para testar endpoints protegidos no Swagger: execute `POST /api/v1/auth/login`, copie o `token`
da resposta, clique em **Authorize** e cole o token.

### 2. Front-end (porta 5500)

Em outro terminal, sirva a pasta `frontend/` com qualquer servidor estático:

```bash
cd frontend
python3 -m http.server 5500      # ou: npx serve -l 5500
```

Abra http://localhost:5500 e use os botões de conta de demonstração. Se a API estiver em outro
endereço, ajuste em **Configuração da API** na tela de login.

### Testes

```bash
mvn test
```

- `PersistenciaDominioTest` (`@DataJpaTest`, 7 cenários): mapeamento JPA e regras das entidades.
- `ApiIntegracaoTest` (`@SpringBootTest` + MockMvc, 8 cenários): Swagger ativo, login JWT (401),
  validação (400), RBAC (401/403), CRUD completo de categorias, produtos e endereços, fluxo do pedido
  até a avaliação, estorno no cancelamento e conflitos (409).
- `EntregadorApiTest` (`@SpringBootTest` + MockMvc, 5 cenários): endpoints no OpenAPI, cadastro,
  edição e disponibilidade do entregador, CPF formatado e duplicado (409), um cadastro por usuário
  (409), placa obrigatória exceto bicicleta (400) e acesso negado a outros perfis (401/403).
- `AdministracaoApiTest` (`@SpringBootTest` + MockMvc, 6 cenários): escrita de categorias restrita
  ao ADMIN (401/403), nome duplicado (409), exclusão desvinculando restaurantes, listagem paginada
  de usuários, conta desativada sem login nem token válido e bloqueio da autodesativação (409).

### Com PostgreSQL (perfil `prod`)

```bash
docker compose up -d
export DB_PASSWORD=saborja_dev
export JWT_SECRET='troque-por-um-segredo-com-pelo-menos-32-caracteres'
SPRING_PROFILES_ACTIVE=prod mvn spring-boot:run
```

Variáveis de ambiente: `DB_URL` (padrão `jdbc:postgresql://localhost:5432/saborja`), `DB_USER`
(padrão `saborja`), `DB_PASSWORD` e `JWT_SECRET` (obrigatórias), `CORS_ORIGENS` (padrão `*`).
Nenhuma credencial fica versionada (RNF10).

## Telas do front-end

| Tela | Arquivo | Perfil | O que faz (endpoints consumidos) |
| --- | --- | --- | --- |
| Login e cadastro | `index.html` | público | `POST /auth/login`, `POST /auth/registro` |
| Restaurantes e cardápio | `restaurantes.html` | cliente | busca paginada com filtros, cardápio, avaliações, carrinho e `POST /pedidos` |
| Meus pedidos | `pedidos.html` | cliente | histórico, pagamento simulado, cancelamento e avaliação |
| Endereços | `enderecos.html` | cliente | **CRUD completo** de endereços + endereço principal |
| Painel do restaurante | `painel.html` | restaurante | **CRUD completo** de produtos e do restaurante, abrir/fechar, pedidos recebidos (confirmar, preparo, atribuir entregador) · 🚧 aba Relatório |
| Entregas | `entregador.html` | entregador | cadastro, disponibilidade, retirar e concluir entregas |
| Administração | `admin.html` | admin | **CRUD completo** de categorias, ativar/desativar usuários |
| Meu perfil | `perfil.html` | todos | 🚧 a criar: consultar e editar o próprio perfil |

## API REST (`/api/v1`)

Todos os erros seguem **Problem Details (RFC 9457)**, com `status`, `title`, `detail` e, em erros
de validação, o mapa `erros` campo → mensagem. Criações retornam `201` com cabeçalho `Location`;
remoções retornam `204`.

| Recurso | Endpoints | Acesso |
| --- | --- | --- |
| Autenticação | `POST /auth/login` · `POST /auth/registro` | público |
| Usuários | `GET`/`PUT /usuarios/me` · `GET /usuarios` · `GET /usuarios/{id}` · `PATCH /usuarios/{id}/ativacao` · `DELETE /usuarios/{id}` (exclusão lógica) | logado / ADMIN |
| Endereços | `GET`/`POST /enderecos` · `GET`/`PUT`/`DELETE /enderecos/{id}` · `PATCH /enderecos/{id}/principal` | CLIENTE (apenas os próprios) |
| Categorias | `GET /categorias` · `GET /categorias/{id}` · `POST` · `PUT /{id}` · `DELETE /{id}` | leitura pública / escrita ADMIN |
| Restaurantes | `GET /restaurantes?nome=&categoriaId=&apenasAbertos=&page=&size=` · `GET /{id}` · `GET /meus` · `POST` · `PUT /{id}` · `DELETE /{id}` · `PATCH /{id}/abertura` · `GET /{id}/avaliacoes` · `GET /{id}/pedidos?status=&inicio=&fim=` · 🚧 `GET /{id}/relatorio-vendas?inicio=&fim=` | leitura pública / escrita do responsável |
| Produtos | `GET /restaurantes/{id}/produtos[?incluirIndisponiveis=true]` · `GET /{produtoId}` · `POST` · `PUT /{produtoId}` · `PATCH /{produtoId}/disponibilidade` · `DELETE /{produtoId}` | leitura pública / escrita do responsável |
| Pedidos | `POST /pedidos` · `GET /pedidos` (histórico) · `GET /pedidos/{id}` · `PATCH /{id}/status` · `POST /{id}/cancelamento` · `PATCH /{id}/pagamento` · `PATCH /{id}/entregador` · `POST /{id}/avaliacao` | conforme o papel no pedido |
| Entregadores | `POST /entregadores` · `GET`/`PUT /entregadores/me` · `PATCH /me/disponibilidade` · `GET /me/entregas` · `GET /entregadores/disponiveis` | ENTREGADOR / RESTAURANTE |

### Regras de negócio aplicadas na API

- Pedido só para restaurante **aberto** e produtos **disponíveis** do mesmo restaurante; o preço é
  copiado para o item e o total = subtotal + taxa de entrega (RF08).
- Fluxo `CRIADO → CONFIRMADO → EM_PREPARO → SAIU_PARA_ENTREGA → ENTREGUE`; o restaurante confirma,
  prepara e envia, o entregador atribuído retira e conclui. Fora de ordem → `409` (RF09).
- Confirmação exige pagamento `APROVADO`, exceto em `DINHEIRO`, que é aprovado na entrega (RF11).
  O pagamento é simulado por `PATCH /pedidos/{id}/pagamento`.
- Cancelamento até `EM_PREPARO`; pagamento aprovado passa a `ESTORNADO` (RF10).
- Avaliação única, nota 1–5, só após a entrega; a nota média aparece no restaurante (RF13).
- Produto já pedido não pode ser excluído (marque como indisponível); endereço já usado em pedido é
  apenas desvinculado do cliente, preservando o histórico; restaurante com pedidos deve ser fechado.
- Cada usuário só acessa os próprios endereços e pedidos; o responsável só altera o próprio
  restaurante; ADMIN pode tudo (RNF09).

## Divisão do trabalho

Os itens marcados com 🚧 estão em aberto e foram distribuídos como **issues no GitHub**, uma por
integrante. Fluxo sugerido para cada issue:

1. Crie um branch a partir da `main`: `git checkout -b feature/<nome-da-issue>`.
2. Implemente back-end, front-end e testes descritos na issue.
3. Rode `mvn test` e teste a tela no navegador.
4. Abra um Pull Request mencionando `Closes #<número da issue>` e peça revisão de outra colega.

## Estrutura

```
src/main/java/br/com/saborja
├── SaborjaApplication.java
├── config/        # SecurityConfig (JWT, CORS, RBAC), OpenApiConfig, DadosDemonstracao
├── controller/    # controllers REST + ApiExceptionHandler (RFC 9457)
├── domain/
│   ├── enums/       # enumerações persistidas como texto
│   ├── exception/   # RegraNegocio, RecursoNaoEncontrado, Conflito
│   └── model/       # 10 entidades @Entity
├── dto/           # records de entrada/saída com Bean Validation
├── repository/    # interfaces JpaRepository
├── security/      # JwtService, filtro JWT, usuário autenticado
└── service/       # regras de negócio e transações
src/test/java/br/com/saborja
├── controller/ApiIntegracaoTest.java
└── repository/PersistenciaDominioTest.java
frontend/
├── index.html, restaurantes.html, pedidos.html, enderecos.html,
│   painel.html, entregador.html, admin.html
├── css/estilo.css
└── js/api.js (cliente HTTP + sessão JWT), js/ui.js (utilidades de tela)
docs/
└── diagrama-classes.{dot,png,svg}
```

Diagrama de classes UML: [`docs/diagrama-classes.png`](docs/diagrama-classes.png)
(fonte Graphviz em `docs/diagrama-classes.dot`).

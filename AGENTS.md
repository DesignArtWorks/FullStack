# Codex Project Context

## Governança por especificação

- Ler `.specify/memory/constitution.md` antes de planejar ou implementar; implementações comuns não podem alterar seus princípios.
- Manter `specs/<numero>-<slug>/spec.md`, `plan.md` e `tasks.md` por issue relevante, usando `.specify/templates/` e `docs/desenvolvimento-orientado-especificacao.md`.
- Incluir Constitution Check CON-01 a CON-09 antes das tarefas e novamente antes do PR, com evidências e justificativa para pendências/N/A.
- Preservar IDs/origens na cadeia requisito → tarefa → teste/verificação → código/artefato → commit → PR; registrar resultados e SHAs reais.
- Distinguir tarefas produzidas, validação, PR aberto, merge develop e promoção main. Manter o fluxo obrigatório de issues deste arquivo.
- Registrar divergências e dívida legada no plano, sem reverter patches para seguir versões históricas nem afirmar migração hexagonal concluída.
- Esta estrutura documental não instala CLI/skills do Spec Kit nem cria imposição automática no Git/CI.

## Materiais de trabalho com IA

- Antes de qualquer implementação, executar `docs/ai/entrevista-socratica.md` e vincular o dossiê `specs/<numero>-<slug>/interview.md`; na retomada, conferir escopo/validade e reutilizar respostas humanas com origem, sem inventar entrevista ou aprovação.
- O entrevistador faz uma pergunta por mensagem, percorre as fases/categorias e produz dossiê com proveniência; decisões bloqueadoras voltam ao responsável antes do trecho dependente.
- O modo padrão aprovado por Wemerson em 2026-10-08 é execução por fases: revisão humana antes de alterar código existente e após a primeira fatia completa (MVP). Plano/tarefas devem registrar os pontos de parada, a evidência revisada e a autorização para avançar.
- Uma tarefa com decisão ausente da spec para antes da implementação dependente; atualizar entrevista/spec/plan. Checkpoint automatizado, silêncio, timeout, commit ou testes verdes não substituem decisão humana.
- Instrução explícita para executar somente uma fase e parar deve ser respeitada; não avançar nem fazer merge por inferência. Aprovação já registrada para um escopo concreto não deve ser pedida novamente.

- Entrada concisa e fontes por atividade: [docs/ai/indice.md](docs/ai/indice.md).
- Contexto: [docs/ai/contexto-escala.md](docs/ai/contexto-escala.md).
- Prompts reutilizáveis: [docs/ai/prompts-escala.md](docs/ai/prompts-escala.md).
- Handoff de UX/UI: [docs/ai/designer-escala.md](docs/ai/designer-escala.md).
- Skills locais versionadas em `.agents/skills/escala-*/SKILL.md`; selecionar pelo
  trabalho solicitado, sem carregar todas por padrão nem ampliar autorização.
- Manifests e lockfiles determinam versões atuais; números históricos abaixo
  precisam ser reconciliados antes de decisões de upgrade ou implementação.


## Decisoes oficiais

- O frontend principal do produto e `Frontend/web-app3/escala`.
- `Frontend/web-app1/app` deve ser preservado para um frontend futuro, sem ser usado como referencia principal de implementacao.
- O backend oficial da aplicacao e `Backend/java-app1/demo`, em Spring Boot.
- Estado atual validado do backend na branch `feature/backend-upgrade-springboot-4-java-25`: Spring Boot `4.1.0`, Java `25`, Maven, Docker build com `maven:3.9-eclipse-temurin-25` e runtime `eclipse-temurin:25-jre`.
- O Strapi em `Backend/cms-strapi` fica restrito a CMS: conteudo, SEO, acessibilidade editorial, URLs e links/nome dos menus.
- O frontend nunca acessa banco de dados diretamente.
- O frontend deve se comunicar com o backend Spring Boot/BFF. O backend acessa PostgreSQL e, quando necessario, Strapi.
- O PostgreSQL roda em Docker e deve ter banco/usuario separados para Strapi e para o backend da aplicacao.
- O Swagger/OpenAPI atual do backend nao usa Springdoc, pois `springdoc-openapi-starter-webmvc-ui:2.8.17` quebra em runtime com Spring Boot 4/Spring Framework 7. A solucao vigente usa `org.webjars:swagger-ui:5.32.2` e `OpenApiController` manual em `Backend/java-app1/demo/src/main/java/com/escala/authservice/controller/OpenApiController.java`.
- O Swagger local deve responder em `http://localhost:8080/swagger-ui/index.html` e o JSON OpenAPI em `http://localhost:8080/v3/api-docs`.
- O posicionamento de produto vigente esta documentado em `docs/Analise-Produto-Arquitetura-Concorrencia-Oceano-Azul.md`.
- OKRs e roadmap atuais estao em `docs/okr.md` e `docs/roadmap.md`.
- O plano de implementacao da gestao mensal inteligente de escalas esta em `docs/plano-implementacao-gestao-mensal-inteligente-escalas.md`.
- O uso oficial de ferramentas/plugins para estrategia, Product Design, UX/UI, go-to-market e analytics esta documentado em `docs/ferramentas-ai-product-design-go-to-market.md`.
- A politica oficial de AppSec, Definition of Ready/Done e criterios de aceite para contratos, comunicacoes e regras de negocio esta em `docs/appsec-criterios-de-aceite.md`.

## Arquitetura alvo

- Next.js 16 + TypeScript no frontend principal.
- Spring Boot + Java LTS no backend. Java 25 LTS esta em validacao nesta branch; para producao, a decisao final ainda deve considerar maturidade de dependencias, cobertura de testes e estabilidade operacional.
- PostgreSQL em Docker para persistencia.
- Docker Compose com rede comum para frontend, backend, banco e Strapi.
- Ambientes: development, homolog e production via Spring profiles e variaveis de ambiente.
- Frontend com rotas publicas e privadas, tema claro/escuro, menu publico com login/cadastro e dashboard privado.
- NextAuth deve autenticar contra o Spring Boot. Strapi nao deve autenticar usuarios finais da aplicacao.
- O backend e dono de login, JWT, roles, funcionarios, setores, projetos, escalas, trocas de escala, aprovacoes, ponto web, leads, billing, limites comerciais, auditoria e IA operacional.
- O produto deve evoluir como um monolito modular orientado a dominio, usando arquitetura hexagonal/Clean Architecture no backend e organizacao por features no frontend.
- A modularizacao deve refletir limites de negocio, nao apenas pastas por tipo tecnico.
- O Next.js pode atuar como BFF usando Route Handlers em `app/api/...`, mascarando URLs internas do Spring Boot e agregando dados para o cliente quando fizer sentido.
- A promessa vendavel inicial deve ser escala mensal correta para PMEs, com templates, feriados, contadores, alertas e publicacao auditavel. Ponto completo, banco de horas avancado, dimensionamento e IA devem evoluir por fases.

## Modularizacao por dominio

O sistema deve ser pensado em Contextos Delimitados (Bounded Contexts), facilitando manutencao e uma futura extracao para microsservicos sem comecar com complexidade desnecessaria.

Contextos iniciais recomendados:

- `iam`: autenticacao, usuarios, perfis, roles, sessoes, JWT e permissoes.
- `organization`: funcionarios, setores, projetos, alocacoes e estrutura organizacional.
- `planning`: regras de escala, capacidade de escritorio, cobertura minima, geracao mensal/anual e limites operacionais.
- `execution`: acompanhamento do dia a dia, presenca/remoto, calendario operacional, faltas e ausencias.
- `negotiation`: solicitacoes de troca, compensacoes e maquina de estados de aprovacao.
- `notification`: email, push, Slack, MS Teams e outros canais.
- `audit`: trilha de auditoria, soft delete e rastreabilidade de alteracoes.
- `commercial`: leads, campanhas, UTM/referrer, trial, planos, limites comerciais, billing e recomendacao de plano/template.
- `content`: conteudo editorial vindo do Strapi, incluindo landing pages, menus, SEO, legal pages, artigos e formularios editoriais.

No backend, preferir monolito modular com Spring Boot. Spring Modulith pode ser adotado gradualmente para reforcar isolamento entre modulos, eventos de dominio e verificacao de dependencias.

## Backend: Java + Spring Boot com Arquitetura Hexagonal

O backend oficial continua sendo `Backend/java-app1/demo`. A estrutura abaixo e a referencia arquitetural para evolucao gradual do codigo. O nucleo de dominio nao deve depender do Spring: sem `@Entity`, `@Service`, `@RestController`, `@Repository` ou anotacoes de framework dentro de `domain`.

### Estado operacional atual do backend

- Versao atual testada: Spring Boot `4.1.0`, Spring Framework `7.0.8`, Spring Security `7.1.0`, Hibernate ORM `7.4.1.Final`, Tomcat `11.0.22`.
- Java atual testado: `25.0.3 LTS`.
- Maven local validado: `3.8.7`; Maven Docker validado: imagem `maven:3.9-eclipse-temurin-25`.
- Lombok fixado em `1.18.46`, com `maven-compiler-plugin` configurando `annotationProcessorPaths`.
- Jackson no codigo da aplicacao deve usar `tools.jackson.databind.*` quando depender dos tipos gerenciados pelo Spring Boot 4/Jackson 3.
- `ApplicationConfig` deve criar `DaoAuthenticationProvider(userDetailsService())`, conforme Spring Security 7.
- `application.yml` deve manter `spring.jpa.show-sql: false`; o profile `development` nao deve reativar SQL bruto do Hibernate sem decisao explicita.
- Nao configurar `hibernate.dialect` explicitamente para PostgreSQL nesta branch; Hibernate 7 seleciona o dialect automaticamente.
- O warning externo `sun.misc.Unsafe` aparece por Maven/Guava/Lombok em Java 25 e nao e codigo do projeto. Tratar como nao bloqueante enquanto build/testes passam.
- O backend foi validado com `mvn test`, Docker Maven test e `docker compose up -d --build --force-recreate backend`.
- Suite atual validada: `24` testes, `0` falhas, concentrados no dominio de escala. Ainda falta ampliar testes de integracao para autenticacao, JPA, JWT e endpoints.
- Existem entidades e servicos para `MarketingLead`, `TimeRecord`, `OperationalCapacity`, `WorkPost`, `AiUsage`, `Subscription`, `Invoice`, `AuditLog`, `ManagementEdge`, `ManagerAssignment` e `ManagementClosure`.
- `CheckInService` ja persiste ponto web basico em `TimeRecord`, com geolocalizacao, IP, device fingerprint e alternancia simples entre entrada/saida. Isso nao deve ser tratado como REP-P completo ou espelho de ponto assinado.
- `MarketingLeadService` ja captura nome, email, empresa, consentimento, UTM, referrer, landing page e campanha. Ainda falta evoluir segmento, faixa de colaboradores, telefone normalizado, classificacao de email pessoal/corporativo e versao de consentimento.
- `core/ai` possui `AiProviderPort`, `MockAiAdapter` e controle inicial de uso/limites. IA deve permanecer explicavel e validada por regras backend antes de qualquer efetivacao operacional.

### Documentacao OpenAPI atual

- Springdoc 2.8.17 nao deve ser reintroduzido nesta branch sem nova validacao, porque falhou em runtime procurando `org.springframework.boot.autoconfigure.web.servlet.WebMvcProperties`.
- A documentacao Swagger atual e manual, servida por `OpenApiController`.
- O controller documenta os endpoints reais dos controllers atuais em `37` paths e `10` grupos: `Auth`, `Usuarios`, `Empresas`, `Funcionarios`, `Organizacao`, `Escala Operacional`, `Escalas e Trocas`, `Ponto`, `Relatorios` e `Convites`.
- Ao adicionar ou remover endpoints REST, atualizar tambem o `OpenApiController` enquanto a geracao automatica nao estiver disponivel.

Estrutura alvo por modulo/contexto:

```text
escala-backend/
└── src/main/java/com/sistema/escala/
    ├── domain/
    │   ├── models/
    │   │   ├── Funcionario.java
    │   │   ├── EscalaTrabalho.java
    │   │   └── SolicitacaoTroca.java
    │   ├── enums/
    │   │   ├── ModalidadeTrabalho.java
    │   │   └── StatusTroca.java
    │   └── exceptions/
    │       └── TrocaInvalidaException.java
    ├── application/
    │   ├── ports/
    │   │   ├── in/
    │   │   │   ├── DefinirEscalaUseCase.java
    │   │   │   └── SolicitarTrocaUseCase.java
    │   │   └── out/
    │   │       ├── EscalaRepositoryPort.java
    │   │       └── NotificacaoPort.java
    │   └── services/
    │       ├── DefinirEscalaService.java
    │       └── GerenciarTrocaService.java
    ├── adapters/
    │   ├── in/web/
    │   │   ├── FuncionarioController.java
    │   │   ├── GestorEscalaController.java
    │   │   └── dto/
    │   └── out/persistence/
    │       ├── EscalaJpaEntity.java
    │       ├── EscalaJpaRepository.java
    │       ├── EscalaPersistenceAdapter.java
    │       └── mapper/
    └── config/
        ├── BeanConfiguration.java
        └── SecurityConfig.java
```

Responsabilidades:

- `domain`: modelos e regras de negocio puras. Exemplo: `SolicitacaoTroca` valida antecedencia minima, participantes, status e regras de aprovacao.
- `application`: casos de uso e portas. Orquestra dominio sem conhecer HTTP, banco, email ou detalhes de framework.
- `adapters/in/web`: controllers REST, DTOs de request/response e validacoes de transporte.
- `adapters/out/persistence`: entidades JPA, repositories Spring Data, adapters de persistencia e mappers entre JPA e dominio.
- `config`: wiring Spring, seguranca e criacao de beans dos services da camada `application`.

Encaixe funcional:

- Gestao pelo gestor: `GestorEscalaController` recebe JSON do Next.js/BFF e chama `DefinirEscalaUseCase`. `DefinirEscalaService` cria modelos `EscalaTrabalho`, define data e `ModalidadeTrabalho` (`PRESENCIAL` ou `REMOTO`) e salva via `EscalaRepositoryPort`.
- Troca de escala: o funcionario aciona `SolicitarTrocaUseCase`. A regra em `SolicitacaoTroca` valida a troca antes do adapter persistir a solicitacao.
- Notificacoes: casos de uso publicam eventos de dominio ou chamam `NotificacaoPort`; envio de email/mensageria deve ocorrer fora da transacao principal quando possivel.

## Frontend: Next.js + React + TypeScript + Tailwind

O frontend principal continua sendo `Frontend/web-app3/escala`. A organizacao deve migrar gradualmente para uma divisao por features, inspirada em Feature-Sliced Design, mantendo componentes de UI independentes da regra de negocio.

### Estado operacional atual do frontend

- Versao atual: Next.js `16.2.6`, React `19.2.6`, TypeScript `5.9.3`, pnpm `10.33.3`.
- Rotas publicas atuais incluem home, artigos, campanhas, landing pages segmentadas, contato, demo, login, cadastro, recuperacao de senha e convites.
- Rotas privadas atuais incluem dashboard, escala, auditoria, marketing, empresas, setores, projetos, relatorios, ReBAC, time, aprendizado, configuracoes e perfil.
- O BFF atual fica em `src/app/api/bff/...` e cobre auth, leads, check-in, escala, schedules, swap requests, relatorios, audit logs, empresas, funcionarios, organizacao, ReBAC, billing, IA, mensagens, stats e work posts.
- `src/app/api/server/[...endpoint]/route.ts` existe como rota generica; preferir rotas BFF explicitas para fluxos de produto novos.
- O arquivo `proxy.ts` e a fronteira correta para Next.js 16; nao criar `middleware.ts`.
- O frontend ja depende de `@brazilian-utils/brazilian-utils`, que pode ser usado para validacoes/formatacoes brasileiras quando fizer sentido.

Estrutura alvo:

```text
escala-frontend/
└── src/
    ├── core/
    │   ├── models/
    │   │   ├── Funcionario.ts
    │   │   ├── Escala.ts
    │   │   └── SolicitacaoTroca.ts
    │   └── utils/
    │       └── date-format.ts
    ├── infrastructure/
    │   ├── http/
    │   │   └── axios-client.ts
    │   └── api/
    │       ├── escala-api.ts
    │       └── gestor-api.ts
    ├── hooks/
    │   ├── useEscalaFuncionario.ts
    │   ├── useSolicitarTroca.ts
    │   └── useGestaoEscala.ts
    ├── features/
    │   ├── auth/
    │   ├── escala-mensal/
    │   ├── gestao-trocas/
    │   ├── funcionarios/
    │   └── dashboard/
    ├── shared/
    │   ├── components/
    │   ├── http/
    │   └── utils/
    ├── components/
    │   ├── ui/
    │   ├── escala/
    │   │   ├── CalendarioEscala.tsx
    │   │   └── ModalSolicitarTroca.tsx
    │   └── layout/
    │       └── Sidebar.tsx
    └── app/
        ├── (auth)/
        │   └── login/page.tsx
        ├── gestor/
        │   ├── dashboard/page.tsx
        │   └── definir-escala/page.tsx
        └── funcionario/
            ├── minha-escala/page.tsx
            └── trocas-pendentes/page.tsx
```

Responsabilidades:

- `core`: tipos, modelos e utilitarios de dominio independentes de UI.
- `infrastructure`: adaptadores de saida para comunicacao com API Spring Boot/BFF. Trocas de Axios, Fetch nativo ou React Query devem ficar concentradas aqui e nos hooks.
- `hooks` e `features/*`: casos de uso no frontend, estado, loading, erros e integracao com APIs.
- `components/ui`: componentes genericos, preferencialmente shadcn/ui quando ja existir no projeto.
- `components/escala` e `features/*/components`: componentes especificos do dominio de escala.
- `app`: rotas do App Router. As paginas devem compor features e componentes, evitando concentrar regra de negocio.

Encaixe funcional:

- Acompanhamento presencial/remoto: `CalendarioEscala.tsx` renderiza dias com selos visuais usando Tailwind e shadcn/ui `Badge`, por exemplo um selo azul para `REMOTO` e outro padrao para `PRESENCIAL`.
- Solicitacao de troca: a tela do funcionario usa `useSolicitarTroca`, que chama a API em `infrastructure/api` ou o BFF em `app/api/...` e trata erros de dominio retornados pelo Spring.
- Gestao de escala: telas de gestor usam `useGestaoEscala` para definir escalas, visualizar capacidade, cobertura e aprovar/rejeitar solicitacoes.
- Captura comercial: formularios publicos devem enviar dados para o BFF, que adiciona atribuicao UTM/referrer e repassa ao backend Spring Boot. Strapi define conteudo/editorial do formulario, mas nao deve persistir regra operacional do lead.

## Dominio de escala

- A API deve gerenciar escalas mensais/anuais de funcionarios.
- Um funcionario nao deve ter escalas colidindo no mesmo dia.
- A geracao inicial de escala deve distribuir funcionarios ativos de forma justa e evitar repetir funcionario em dias consecutivos quando houver alternativas.
- Funcionarios podem solicitar troca de dia e indicar compensacao em outro dia.
- Administradores aprovam ou rejeitam solicitacoes.
- Administradores visualizam calendario, faltas, solicitacoes, funcionarios, setores, projetos e alocacoes.
- Escalas devem registrar modalidade de trabalho: `PRESENCIAL` ou `REMOTO`.
- A aprovacao de troca deve evoluir para fluxo em duas etapas: aceite do colega envolvido e aprovacao final do gestor.
- A maquina de estados de troca deve contemplar, no minimo: `SOLICITADO`, `EM_ANALISE`, `APROVADO_PELO_COLEGA`, `APROVADO_PELO_GESTOR`, `EFETIVADO`, `REJEITADO` e `CANCELADO`.
- A geracao e alteracao de escalas devem considerar lotacao maxima do escritorio.
- A aprovacao de remoto/troca deve respeitar cobertura minima presencial por setor/projeto.
- Feriados regionais, ferias, licencas e atestados devem bloquear ou sinalizar dias indisponiveis.
- Alteracoes em escala devem gerar eventos de dominio para notificacao e auditoria.
- A escala mensal inteligente deve evoluir para fluxo `rascunho -> validacao -> publicacao -> retificacao -> arquivamento`, com versionamento e ciencia explicita de alertas criticos antes de publicar.
- Templates prioritarios: `5x2`, `6x1`, `12x36`; depois `4x2`, `6x2` e personalizado.
- Legendas configuraveis devem cobrir, no minimo, trabalho, folga, descanso, ferias, atestado, falta, treinamento, curso, outros trabalhados e outros ausentes.
- Feriados devem ser configuraveis por tenant/unidade, com tipos nacional, estadual, municipal e customizado. APIs externas como BrasilAPI ou bibliotecas utilitarias podem ajudar como fonte inicial, mas a regra final deve ser persistida e auditavel no backend.

## Comercial, marketing e Strapi

- O Strapi v5 em `Backend/cms-strapi` e fonte editorial para landing pages, campanhas, segmentos, artigos, menus, footer, SEO, legal pages, planos, FAQs e formularios editoriais.
- Landing pages segmentadas vivem em `/[locale]/lp/[slug]`; campanhas em `/[locale]/campanhas/[slug]`.
- UTM/referrer sao capturados pelo frontend/proxy e enviados ao backend em fluxos de lead/cadastro.
- Leads operacionais devem ser persistidos no Spring Boot, nao no Strapi.
- Nichos prioritarios PLG: igrejas, restaurantes, pequeno varejo, pequenas clinicas, tecnologia/suporte hibrido e facilities com poucos postos.
- Nichos consultivos: seguranca patrimonial, clinicas/hospitais medios, transportadoras, centros de distribuicao, call centers e operacoes 24/7.
- Mensagem central: sair da planilha e montar escala mensal correta com feriados, contadores, alertas e publicacao auditavel.

## Requisitos nao funcionais

- Auditoria: registrar quem alterou a escala, qual funcionario foi afetado, data/hora, motivo e valores antes/depois.
- Soft delete: registros relevantes de escala, solicitacoes, funcionarios e alocacoes nao devem ser removidos fisicamente sem decisao explicita de arquitetura.
- LGPD: funcionarios nao devem ver dados sensiveis de outros funcionarios. Rotas publicas nao devem expor informacoes privadas.
- Notificacoes: mudancas de escala, solicitacoes e aprovacoes devem notificar usuarios por email, push ou integracoes como Slack/MS Teams quando configurado.
- CI/CD: pipelines devem rodar testes unitarios das regras de dominio, especialmente troca de escala, antes de merge.
- Docker: ambiente local com Docker Compose deve se aproximar de homolog/producao, respeitando variaveis de ambiente e perfis.
- Comunicacao assincrona: operacoes secundarias como envio de email devem ser desacopladas via eventos, filas ou workers quando o custo justificar.

## Documentacao

- Os arquivos em `docs/` sao a fonte conceitual do projeto.
- Quando houver divergencia entre codigo e docs, preservar a intencao dos docs e evoluir o codigo gradualmente.
- A modularizacao descrita neste arquivo e diretriz de evolucao. Mudancas devem ser incrementais, mantendo endpoints existentes funcionando enquanto o codigo migra para os limites de dominio.

## Diretrizes de Seguranca, LGPD e Controle de Acessos

- **Isolamento Multi-tenant (company_id):** Todos os controllers e queries do Spring Boot que expõem ou alteram dados devem realizar a verificação explícita do `companyId` associado ao usuário autenticado, nunca permitindo cross-tenant leaks.
- **Armazenamento de Senhas:** Exigir comprimento mínimo de 8 caracteres e criptografar sempre usando BCrypt no backend.
- **Proteção do Spring Actuator:** Somente `/actuator/health` é público para verificação de status. Todos os outros endpoints do Actuator (ex: `metrics`, `prometheus`) devem requerer autenticação ou ser restritos à rede privada de monitoramento.
- **Integridade da Auditoria:** Operações de auditoria e logs no banco de dados devem ser persistidos via append-only, sendo proibida a deleção física ou atualização desses dados.
- **Cookies & Headers:** Configurar cabeçalhos HSTS, Content Security Policy (CSP), X-Frame-Options e SameSite nos cookies para proteção do Frontend contra XSS, CSRF e clickjacking.

# Projeto Escala

## Arquitetura

Este repositório contém o SaaS Escala.

Backend:
Java + Spring Boot.

Frontend:
Next.js + TypeScript.

CMS:
Strapi.

Database:
PostgreSQL.

## Regras

- Não introduzir novas dependências sem justificativa.
- Não alterar contratos REST sem avaliar frontend e backend.
- Manter isolamento multi-tenant.
- Nunca confiar em tenantId recebido diretamente do frontend.
- Validar autorização no backend.
- Criar testes para regras de negócio.
- Evitar lógica de negócio em controllers.
- Evitar lógica de negócio em componentes React.
- Manter DTOs separados das entidades de persistência.
- Não armazenar segredos no repositório.
- Avaliar impacto LGPD.
- Evitar overengineering.

## Antes de implementar

1. analisar código existente;
2. identificar impacto;
3. listar arquivos que serão alterados;
4. verificar testes existentes;
5. propor implementação.

## Fluxo obrigatório de implementação de issues

1. Atualizar as referências remotas e partir da versão mais recente da branch `develop`.
2. Criar uma branch dedicada antes de alterar código, sempre baseada em `develop`.
3. Nomear a branch no formato `<tipo>/issue-<numero>-<slug-curto-em-kebab-case>`.
4. Usar os tipos `security`, `feature`, `fix`, `docs`, `refactor`, `test` ou `chore`, escolhendo o que melhor representa a mudança. Exemplo: `security/issue-38-resource-authorization`.
5. Implementar e validar na branch dedicada, preservando contratos, isolamento multi-tenant e testes existentes.
6. Executar testes, lint aplicável e build. Ao alterar o backend, também iniciar o backend oficial em Docker e validar ao menos o health check e os endpoints Swagger/OpenAPI.
7. Não integrar enquanto houver falha, erro de inicialização ou pendência crítica conhecida.
8. Com todas as validações aprovadas, criar commit referenciando a issue, integrar primeiro em `develop` e depois promover `develop` para `main`, respeitando branch protection, Pull Requests e checks obrigatórios quando configurados.
9. Fazer push das branches integradas e somente então fechar a issue com o inventário da mudança, comandos executados, resultados, riscos e rollback. Excepcionalmente, conforme CON-09 da constituição 2.0.0, a issue pode encerrar o escopo técnico em `develop` quando a especificação definir esse destino com aprovação de Produto, Arquitetura e Segurança e cada obrigação posterior tiver issue vinculada ao gate de publicação. O registro deve dizer “aceite técnico em develop, produção pendente”; isso não autoriza release, deploy nem bypass.

Para repositórios com proteção de branch, `merge para develop e main` significa abrir e concluir os Pull Requests correspondentes; push direto ou bypass não deve ser usado para contornar a governança.

## Depois de implementar

1. executar testes;
2. executar lint;
3. verificar build;
4. apresentar git diff;
5. informar riscos ou pendências.

## Uso de plugins e ferramentas assistivas pelo Codex

Referencia detalhada: `docs/ferramentas-ai-product-design-go-to-market.md`.

### Principio

Plugins sao ferramentas de trabalho para discovery, design, implementacao assistida, marketing, vendas e analytics. Eles **nao sao dependencias do runtime** do Escala. Nao adicionar SDK, API ou integracao de um plugin ao Spring Boot, Next.js ou Strapi apenas porque a ferramenta esta disponivel.

### Ferramentas adotadas e quando usar

- **Business Strategy Builder:** estrategia, escolhas, trade-offs e Business Strategy Canvas.
- **B2B Messaging Workshop:** ICP, alternativas, diferenciacao, proposta de valor, positioning e matriz de claims/evidencias.
- **Deep Research:** pesquisa externa de mercado, concorrencia, regulacao e tendencias, sempre com fontes.
- **Product Design:** discovery, auditoria de UX, user flows e prototipos antes de features de alto custo.
- **Mobbin:** benchmarking de padroes UX/UI; usar como referencia, nunca para clonar identidade ou assets proprietarios.
- **Figma:** fonte de verdade visual para telas aprovadas, Design System, tokens, componentes e handoff para implementacao.
- **Themely Design+Style Generator:** exploracao visual inicial; nao substitui o Figma como fonte de verdade.
- **Font Pairing: Design & Brands:** exploracao tipografica, sujeita a validacao de licenca, acessibilidade e performance.
- **Build Web Data Visualization:** dashboards, graficos, Gantt, UML e visualizacoes implementadas no frontend quando houver metrica/requisito definido.
- **Creative Production:** moodboards, conceitos de campanha e assets, respeitando identidade e claims aprovados.
- **Sales:** discovery comercial, demo, business case, pipeline e follow-up; dados reais devem seguir minimizacao e LGPD.
- **Data Analytics:** metricas de produto/negocio, funil, retention e trial -> paid; evitar analise cross-tenant identificavel sem desenho de privacidade.
- **BuildBetter.ai:** consolidacao de feedback/calls/documentos quando houver volume suficiente de evidencias; nao substitui backlog/docs oficiais.

Ferramentas explicitamente nao adotadas neste momento: **UX Pilot, Zoho CRM e Mailchimp**.

### Fluxo preferencial para features com impacto de UX/produto

1. validar problema e evidencia;
2. revisar estrategia/posicionamento quando aplicavel;
3. pesquisar referencias com Mobbin sem copiar terceiros;
4. explorar fluxo/prototipo com Product Design;
5. consolidar UI/Design System no Figma quando a mudanca for visual relevante;
6. revisar acessibilidade, responsividade, loading, empty, error e permissoes;
7. somente entao implementar no repositorio seguindo os gates tecnicos existentes;
8. instrumentar metricas quando houver finalidade e definicao de evento;
9. usar Data Analytics/BuildBetter para fechar o ciclo de aprendizado.

### Regras de seguranca e governanca para plugins

- Nao enviar secrets, tokens, chaves AWS, dumps de banco ou credenciais a ferramentas de design/marketing.
- Preferir dados ficticios, sinteticos ou anonimizados em prototipos e materiais externos.
- Nenhum output de IA pode decidir autorizacao, tenant, efetivar operacao privilegiada ou substituir validacao backend.
- Claims sobre LGPD, Portaria 671, conformidade trabalhista, reducao de custo ou ganho percentual exigem evidencia adequada antes de publicacao.
- Outputs de plugins devem ser revisados antes de entrar em codigo, documentacao oficial, marketing, contrato ou regra de negocio.
- Novo plugin exige justificativa de problema, sobreposicao, custo, permissoes/dados, LGPD, lock-in e metrica de sucesso.

## AppSec e criterios de aceite obrigatorios

Referencia detalhada: `docs/appsec-criterios-de-aceite.md`.

### Ferramentas de seguranca

- **Codex Security** e a ferramenta assistiva prioritaria para scans, analise e investigacao de seguranca do codigo/configuracao quando disponivel.
- GitHub/CI continua sendo a autoridade para checks e merge.
- Codex Security nao substitui SAST/CodeQL, dependency scanning, secret scanning, testes de autorizacao, threat modeling ou revisao humana.
- ArmorCodex, se adotado futuramente, serve para governanca de agentes e approvals; nao substitui scanner AppSec.
- Scanners externos de privacidade/DNS podem complementar producao publica, mas nao alteram regras de seguranca do backend.

### Definition of Ready obrigatoria

Antes de implementar feature relevante, definir conforme aplicavel:

1. problema, ator e valor;
2. criterios de aceite funcionais;
3. contrato tecnico ou ausencia de mudanca contratual;
4. regras de negocio e invariantes;
5. autorizacao e impacto multi-tenant;
6. impacto LGPD/compliance;
7. estados UX relevantes;
8. dependencias externas e riscos.

### Criterios de aceite de contratos

Mudancas REST/BFF/eventos devem declarar produtor/consumidor, schema, autenticacao, autorizacao, tenant, sucesso/erros, compatibilidade, idempotencia quando aplicavel, observabilidade e testes. Mudancas REST exigem atualizacao do OpenAPI manual enquanto este for o mecanismo vigente.

### Criterios de aceite de comunicacoes

Email, in-app, push e mensagens operacionais devem declarar gatilho, destinatario, canal, conteudo minimo, locale/CTA quando aplicavel, retry/duplicidade, indisponibilidade e auditabilidade. Nenhuma comunicacao pode revelar dados de outro tenant ou substituir autorizacao backend.

### Criterios de aceite de regras de negocio

Toda regra relevante deve explicitar pre-condicoes, atores autorizados, tenant, happy path, casos de borda, invariantes, erros de dominio, efeitos colaterais, concorrencia/idempotencia, observabilidade e testes proporcionais ao risco.

### Definition of Done obrigatoria

Uma issue so deve ser concluida quando, conforme aplicavel:

- criterios de aceite passam;
- testes unitarios e de integracao/contrato passam;
- autorizacao negativa e tentativa cross-tenant estao cobertas para recurso tenant-bound;
- lint/typecheck/build passam;
- backend inicia em Docker e health/OpenAPI sao validados quando backend foi alterado;
- docs/OpenAPI foram atualizados;
- findings criticos/altos relevantes foram corrigidos, mitigados ou possuem aceite formal de risco;
- auditoria/telemetria necessarias existem;
- nao ha secrets ou dados sensiveis indevidos no diff;
- rollback ou estrategia de reversao existe para mudancas de risco.

### Findings que bloqueiam merge/release

Por padrao, finding critico confirmado bloqueia merge/release. Exemplos: cross-tenant leak, auth bypass, segredo valido exposto e execucao remota exploravel. Findings altos normalmente bloqueiam release e exigem correcao ou aceite formal de risco com mitigacao, responsavel e prazo.

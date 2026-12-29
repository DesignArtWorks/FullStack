package com.escala.authservice.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.UUID;
import java.util.List;
import java.util.Map;

@RestController
@ConditionalOnProperty(prefix = "app.openapi", name = "enabled", havingValue = "true", matchIfMissing = true)
public class OpenApiController {

    private static final String SWAGGER_UI_VERSION = "5.32.2";

    @Value("${app.openapi.include-admin:true}")
    private boolean includeAdminPaths;

    @GetMapping(value = {"/swagger-ui/index.html", "/swagger-ui.html"}, produces = MediaType.TEXT_HTML_VALUE)
    public String swaggerUi() {
        return """
                <!doctype html>
                <html lang="pt-BR">
                <head>
                  <meta charset="UTF-8">
                  <meta name="viewport" content="width=device-width, initial-scale=1">
                  <title>Escala API - Swagger UI</title>
                  <link rel="stylesheet" href="/webjars/swagger-ui/%s/swagger-ui.css">
                  <link rel="icon" type="image/png" href="/webjars/swagger-ui/%s/favicon-32x32.png">
                </head>
                <body>
                  <div id="swagger-ui"></div>
                  <script src="/webjars/swagger-ui/%s/swagger-ui-bundle.js"></script>
                  <script src="/webjars/swagger-ui/%s/swagger-ui-standalone-preset.js"></script>
                  <script>
                    window.onload = function() {
                      window.ui = SwaggerUIBundle({
                        url: "/v3/api-docs",
                        dom_id: "#swagger-ui",
                        deepLinking: true,
                        presets: [
                          SwaggerUIBundle.presets.apis,
                          SwaggerUIStandalonePreset
                        ],
                        layout: "StandaloneLayout"
                      });
                    };
                  </script>
                </body>
                </html>
                """.formatted(
                SWAGGER_UI_VERSION,
                SWAGGER_UI_VERSION,
                SWAGGER_UI_VERSION,
                SWAGGER_UI_VERSION
        );
    }

    @GetMapping(value = "/v3/api-docs", produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> apiDocs() {
        Map<String, Object> spec = new LinkedHashMap<>();
        spec.put("openapi", "3.0.3");
        spec.put("info", info());
        spec.put("servers", List.of(Map.of("url", "http://localhost:8080", "description", "Backend local")));
        spec.put("tags", tags());
        spec.put("components", components());
        spec.put("security", List.of(Map.of("bearerAuth", List.of())));
        spec.put("paths", filterExposedPaths(paths()));
        return spec;
    }

    private Map<String, Object> filterExposedPaths(Map<String, Object> paths) {
        if (includeAdminPaths) {
            return paths;
        }

        Map<String, Object> filtered = new LinkedHashMap<>(paths);
        List<String> adminPrefixes = List.of(
                "/api/v1/audit-logs",
                "/api/v1/billing",
                "/api/v1/companies",
                "/api/v1/rebac",
                "/api/v1/stats/marketing",
                "/api/v1/users"
        );
        filtered.keySet().removeIf(path -> adminPrefixes.stream().anyMatch(path::startsWith));
        return filtered;
    }

    private Map<String, Object> info() {
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("title", "Escala API");
        info.put("description", "API Spring Boot para autenticacao, usuarios, empresas, funcionarios, organizacao, escalas, trocas, ponto, relatorios, billing, IA, mensageria, capacidade operacional, marketing e endpoints operacionais.");
        info.put("version", "v1");
        return info;
    }

    private List<Map<String, String>> tags() {
        return List.of(
                tag("Auth", "Cadastro, login, recuperacao de senha, Google SSO e conclusao de cadastro por convite."),
                tag("Conteudo", "Conteudo publico servido pelo backend a partir do CMS, evitando acesso direto do frontend ao Strapi."),
                tag("Usuarios", "Perfil do usuario autenticado, troca de senha, roles, tema e listagem administrativa."),
                tag("Empresas", "CRUD de empresas usadas para separar organizacoes e vincular usuarios e funcionarios."),
                tag("Funcionarios", "Cadastro e manutencao de funcionarios da empresa."),
                tag("Organizacao", "Cadastro de setores e projetos usados na alocacao e planejamento das escalas."),
                tag("Escala Operacional", "Calendario operacional de escalas por usuario, dia, filtros administrativos e usuarios escalaveis."),
                tag("Escalas e Trocas", "Geracao mensal de escala, solicitacoes de troca, aprovacao de colega, decisao final e resumo do dashboard."),
                tag("Ponto", "Registro de ponto com validacao de localizacao e IP."),
                tag("Relatorios", "Relatorios de folha, horas e exportacao CSV."),
                tag("Convites", "Convites de equipe para novos usuarios vinculados a uma empresa."),
                tag("Marketing", "Captura de leads, demo comercial e rastreio de campanha com consentimento."),
                tag("Billing", "Gerenciamento de assinaturas, planos, faturamento e webhooks do Stripe."),
                tag("IA", "Assistente de Inteligência Artificial para escala e riscos."),
                tag("Mensageria", "Mensagens, notificacoes, solicitacoes de permissao e central de comunicacao."),
                tag("Capacidade Operacional", "Gerenciamento de capacidade minima de colaboradores por posto ou setor."),
                tag("Auditoria", "Consulta administrativa de trilhas de auditoria por empresa."),
                tag("Operacional", "Endpoints operacionais de saude e suporte a monitoramento.")
        );
    }

    private Map<String, String> tag(String name, String description) {
        return Map.of("name", name, "description", description);
    }

    private Map<String, Object> components() {
        Map<String, Object> securityScheme = new LinkedHashMap<>();
        securityScheme.put("type", "http");
        securityScheme.put("scheme", "bearer");
        securityScheme.put("bearerFormat", "JWT");

        Map<String, Object> components = new LinkedHashMap<>();
        components.put("securitySchemes", Map.of("bearerAuth", securityScheme));
        components.put("schemas", Map.of("ApiError", Map.of(
                "type", "object",
                "required", List.of("code", "message", "status", "errorId", "correlationId"),
                "properties", Map.of(
                        "code", Map.of("type", "string", "example", "VALIDATION_ERROR"),
                        "message", Map.of("type", "string", "example", "Dados informados sao invalidos."),
                        "status", Map.of("type", "integer", "example", 400),
                        "errorId", Map.of("type", "string", "example", "ERR-550e8400-e29b-41d4-a716-446655440000"),
                        "correlationId", Map.of("type", "string", "example", "550e8400-e29b-41d4-a716-446655440000")
                )
        )));
        return components;
    }

    private Map<String, Object> paths() {
        Map<String, Object> paths = new LinkedHashMap<>();

        paths.put("/api/v1/auth/register", pathPost(postPublic("Auth", "Registrar usuario", "Cria uma nova conta, empresa inicial quando aplicavel, usuario OWNER/ADMIN e retorna tokens de autenticacao.", "RegisterRequest")));
        paths.put("/api/v1/auth/authenticate", pathPost(postPublic("Auth", "Autenticar usuario", "Valida email e senha e retorna um access token de curta duracao para a sessao BFF.", "AuthenticationRequest")));
        paths.put("/api/v1/auth/forgot-password", pathPost(postPublic("Auth", "Solicitar recuperacao de senha", "Recebe o email do usuario e inicia o fluxo de recuperacao de senha.", "ForgotPasswordRequest")));
        paths.put("/api/v1/auth/reset-password", pathPost(postPublic("Auth", "Redefinir senha", "Valida token de recuperacao e troca a senha do usuario.", "ResetPasswordRequest")));
        paths.put("/api/v1/auth/complete-registration", pathPost(post("Auth", "Concluir cadastro convidado", "Completa os dados de um usuario previamente convidado para uma equipe.", "CompleteRegistrationRequest")));
        paths.put("/api/v1/auth/google", pathPost(postPublic("Auth", "Autenticar com Google", "Valida idToken do Google, provisiona ou autentica o usuario e retorna tokens de acesso.", "GoogleLoginRequest")));
        paths.put("/api/v1/public/contact", protectedPost(postPublic("Marketing", "Enviar mensagem de contato", "Recebe nome, email, assunto e mensagem via formulario hexagonal e processa o envio.", "ContactRequest")));
        paths.put("/api/v1/leads", protectedPost(postPublic("Marketing", "Capturar lead comercial", "Recebe nome, email, empresa, consentimento e metadados de campanha para o fluxo de demo e relacionamento comercial.", "LeadCaptureRequest")));
        paths.put("/api/v1/public/content/landing", pathGet(getPublic("Conteudo", "Consultar landing page publica", "Retorna uma landing page publica resolvida pelo backend a partir do CMS, com filtros opcionais por locale, pageKey e slug.", queryParam("locale", "Locale do conteudo, por exemplo pt-BR."), queryParam("pageKey", "Chave semantica da pagina, como home, campaign ou segment."), queryParam("slug", "Slug publico da landing page."))));
        paths.put("/api/v1/public/content/pricing-plans", pathGet(getPublic("Conteudo", "Listar planos publicos", "Retorna planos publicos de pricing publicados no CMS para o locale informado.", queryParam("locale", "Locale do conteudo, por exemplo pt-BR."))));
        paths.put("/api/v1/public/content/testimonials", pathGet(getPublic("Conteudo", "Listar depoimentos publicos", "Retorna depoimentos publicos publicados no CMS para o locale informado.", queryParam("locale", "Locale do conteudo, por exemplo pt-BR."))));

        // IA
        paths.put("/api/v1/ai/suggest-replacement", pathPost(post("IA", "Sugerir substituto", "Sugere um colaborador substituto qualificado para um turno vago usando IA.", "AiContextRequest")));
        paths.put("/api/v1/ai/analyze-risk", pathPost(post("IA", "Analisar riscos de escala", "Analisa os riscos de cobertura e gargalos na escala para o periodo usando IA.", "AiContextRequest")));
        paths.put("/api/v1/ai/explain-conflict", pathPost(post("IA", "Explicar conflito de escala", "Explica o motivo de um conflito trabalhista gerado por uma escala usando IA.", "AiContextRequest")));

        paths.put("/api/v1/learning-progress", path(
                get("Usuarios", "Meu progresso de aprendizado", "Retorna a lista de topicos e modulos concluídos pelo usuario logado."),
                post("Usuarios", "Registrar progresso", "Salva a conclusão de um novo topico de aprendizado.", "LearningProgressRequest")
        ));
        paths.put("/api/v1/learning-progress/{id}/complete", pathPatch(patch("Usuarios", "Marcar como concluído", "Atualiza um item de aprendizado existente para o estado concluído.", pathParam("id", "ID do registro."))));

        paths.put("/api/v1/users", path(
                get("Usuarios", "Listar usuarios", "Lista usuarios cadastrados para administracao.", queryParam("page", "Pagina (zero-based)."), queryParam("size", "Tamanho da pagina.")),
                null,
                null,
                null,
                null
        ));
        paths.put("/api/v1/users/me", path(
                get("Usuarios", "Consultar usuario atual", "Retorna perfil, empresa, roles e preferencias do usuario autenticado."),
                null,
                null,
                patch("Usuarios", "Atualizar usuario atual", "Atualiza dados editaveis do proprio perfil do usuario autenticado.", "UpdateCurrentUserRequest"),
                null
        ));
        paths.put("/api/v1/users/me/password", pathPatch(patch("Usuarios", "Alterar minha senha", "Altera a senha do usuario autenticado apos validar a senha atual.", "ChangePasswordRequest")));
        paths.put("/api/v1/users/{id}/avatar-access", pathGet(get("Usuarios", "Autorizar leitura de avatar",
                "Autoriza o proprio usuario ou colega ativo da mesma empresa ativa. Empresa e identidade sao revalidadas no Spring; nao aceita tenant do cliente. Retorna apenas userId/companyId para o BFF, sem dados de perfil. 401 sem autenticacao, 403 para principal inativo, 404 para proprietario inexistente, inativo ou de outra empresa. Resposta no-store.",
                pathParam("id", "ID do proprietario do avatar."))));
        paths.put("/api/v1/users/{id}/roles", path(
                null,
                post("Usuarios", "Conceder role", "Adiciona uma role ao usuario informado.", "RoleChangeRequest", pathParam("id", "ID do usuario.")),
                null,
                null,
                deleteWithBody("Usuarios", "Revogar role", "Remove uma role do usuario informado.", "RoleChangeRequest", pathParam("id", "ID do usuario."))
        ));
        paths.put("/api/v1/users/{id}/theme", pathPatch(patch("Usuarios", "Atualizar tema do usuario", "Atualiza preferencia visual do usuario para light, dark ou system.", "ThemeRequest", pathParam("id", "ID do usuario."))));

        paths.put("/api/v1/companies", path(
                get("Empresas", "Listar empresas", "Lista empresas cadastradas no backend."),
                post("Empresas", "Criar empresa", "Cria uma empresa para vincular usuarios, funcionarios, setores e projetos.", "CompanyRequest")
        ));
        paths.put("/api/v1/companies/{id}", path(
                get("Empresas", "Buscar empresa", "Retorna os dados de uma empresa por ID.", pathParam("id", "ID da empresa.")),
                null,
                put("Empresas", "Atualizar empresa", "Atualiza cadastro e dados operacionais da empresa. planType e trialExpiresAt sao aceitos somente de SYSTEM_ADMIN; os demais perfis recebem 403.", "CompanyRequest", pathParam("id", "ID da empresa.")),
                null,
                delete("Empresas", "Excluir empresa", "Remove a empresa informada quando permitido pelas regras de persistencia.", pathParam("id", "ID da empresa."))
        ));

        paths.put("/api/v1/employees", path(
                get("Funcionarios", "Listar funcionarios", "Lista funcionarios cadastrados para escalas, ponto e relatorios.", queryParam("page", "Pagina (zero-based)."), queryParam("size", "Tamanho da pagina.")),
                post("Funcionarios", "Criar funcionario", "Cadastra funcionario e seus vinculos operacionais.", "EmployeeRequest")
        ));
        paths.put("/api/v1/employees/{id}", path(
                null,
                null,
                put("Funcionarios", "Atualizar funcionario", "Atualiza dados cadastrais e operacionais do funcionario.", "EmployeeRequest", pathParam("id", "ID do funcionario.")),
                null,
                delete("Funcionarios", "Remover funcionario", "Remove ou desativa o funcionario informado conforme regra do service.", pathParam("id", "ID do funcionario."))
        ));

        paths.put("/api/v1/organization/sectors", path(
                get("Organizacao", "Listar setores", "Lista setores usados para agrupamento, cobertura e filtros de escala.", queryParam("page", "Pagina (zero-based)."), queryParam("size", "Tamanho da pagina.")),
                post("Organizacao", "Criar setor", "Cria setor organizacional para vinculo de funcionarios e projetos.", "SectorRequest")
        ));
        paths.put("/api/v1/organization/sectors/{id}", path(
                null,
                null,
                put("Organizacao", "Atualizar setor", "Atualiza nome e metadados do setor.", "SectorRequest", pathParam("id", "ID do setor.")),
                null,
                delete("Organizacao", "Excluir setor", "Exclui setor quando nao houver bloqueios de relacionamento.", pathParam("id", "ID do setor."))
        ));
        paths.put("/api/v1/organization/projects", path(
                get("Organizacao", "Listar projetos", "Lista projetos usados para alocacao, filtros e cobertura de escala.", queryParam("page", "Pagina (zero-based)."), queryParam("size", "Tamanho da pagina.")),
                post("Organizacao", "Criar projeto", "Cria projeto vinculado a operacao da empresa.", "ProjectRequest")
        ));
        paths.put("/api/v1/organization/projects/{id}", path(
                null,
                null,
                put("Organizacao", "Atualizar projeto", "Atualiza nome, setor ou metadados do projeto.", "ProjectRequest", pathParam("id", "ID do projeto.")),
                null,
                delete("Organizacao", "Excluir projeto", "Exclui projeto quando permitido pelas regras do service.", pathParam("id", "ID do projeto."))
        ));

        // WorkPosts
        paths.put("/api/v1/work-posts", path(
                get("Organizacao", "Listar postos de trabalho", "Lista postos de trabalho cadastrados."),
                post("Organizacao", "Criar posto de trabalho", "Cria um novo posto de trabalho associado a um projeto e empresa.", "WorkPostRequest")
        ));
        paths.put("/api/v1/work-posts/{id}", pathDelete(delete("Organizacao", "Excluir posto de trabalho", "Remove o posto de trabalho informado.", pathParam("id", "ID do posto de trabalho."))));

        paths.put("/api/v1/escala/me", pathGet(get("Escala Operacional", "Minhas escalas", "Lista escalas do usuario autenticado em um periodo opcional.", queryParam("inicio", "Data inicial ISO yyyy-MM-dd."), queryParam("fim", "Data final ISO yyyy-MM-dd."))));
        paths.put("/api/v1/escala/me/atividades", pathGet(get("Escala Operacional", "Minhas atividades publicadas", "Lista treinamentos e cursos publicados para o usuario autenticado, que nao geram turno. Nao mostra retificacao em edicao nem dados de colegas. Periodo de ate um ano.", queryParam("inicio", "Data inicial ISO yyyy-MM-dd."), queryParam("fim", "Data final ISO yyyy-MM-dd."))));
        paths.put("/api/v1/escala", path(
                get("Escala Operacional", "Listar escalas administrativas", "Lista escalas com filtros administrativos por periodo, usuario, setor e projeto. Requer ADMIN.", queryParam("inicio", "Data inicial ISO yyyy-MM-dd."), queryParam("fim", "Data final ISO yyyy-MM-dd."), queryParam("usuarioId", "ID do usuario escalado."), queryParam("setorId", "ID do setor."), queryParam("projetoId", "ID do projeto.")),
                post("Escala Operacional", "Criar escalas", "Cria uma ou mais escalas operacionais e registra o usuario responsavel. Requer ADMIN.", "EscalaRequest")
        ));
        paths.put("/api/v1/escala/dia", pathGet(get("Escala Operacional", "Listar escalas do dia", "Lista escalados para uma data. Admin ve todos; colaborador ve o que tem permissao.", queryParamRequired("data", "Data ISO yyyy-MM-dd."))));
        paths.put("/api/v1/escala/{id}", path(
                null,
                null,
                put("Escala Operacional", "Atualizar escala", "Atualiza escala existente e registra auditoria do responsavel. Requer ADMIN.", "EscalaRequest", pathParam("id", "ID da escala.")),
                null,
                delete("Escala Operacional", "Cancelar escala", "Cancela escala existente e retorna confirmacao. Requer ADMIN.", pathParam("id", "ID da escala."))
        ));
        paths.put("/api/v1/escala/usuarios", pathGet(get("Escala Operacional", "Listar usuarios escalaveis", "Lista usuarios disponiveis para escala com filtros por projeto, setor, empresa e busca textual. Requer ADMIN.", queryParam("projetoId", "ID do projeto."), queryParam("setorId", "ID do setor."), queryParam("empresaId", "ID da empresa."), queryParam("q", "Texto para busca por nome ou email."))));
        paths.put("/api/v1/escala/usuarios/{id}", pathGet(get("Escala Operacional", "Buscar usuario escalavel", "Retorna dados de um usuario disponivel para escala. Requer ADMIN.", pathParam("id", "ID do usuario."))));

        paths.put("/api/v1/rebac/manager-assignments", path(
                get("ReBAC", "Listar manager assignments", "Lista associacoes administrativas entre gestores e escopos operacionais. Requer OWNER ou ADMIN."),
                post("ReBAC", "Criar manager assignment", "Associa um gestor a um escopo COMPANY, SECTOR, PROJECT, WORK_POST, TEAM ou EMPLOYEE. Requer OWNER ou ADMIN.", "ManagerAssignmentRequest")
        ));
        paths.put("/api/v1/rebac/manager-assignments/{id}", pathDelete(delete("ReBAC", "Excluir manager assignment", "Remove uma associacao de gestor por ID. Requer OWNER ou ADMIN.", pathParam("id", "ID do manager assignment."))));
        paths.put("/api/v1/rebac/management-edges", path(
                get("ReBAC", "Listar management edges", "Lista arestas diretas da hierarquia de gestores da empresa. Requer OWNER ou ADMIN."),
                post("ReBAC", "Criar management edge", "Cria vinculo direto de subordinacao entre gestor pai e gestor/usuario subordinado. Requer OWNER ou ADMIN.", "ManagementEdgeRequest")
        ));
        paths.put("/api/v1/rebac/management-edges/{id}", pathDelete(delete("ReBAC", "Excluir management edge", "Remove uma aresta direta da hierarquia. Requer OWNER ou ADMIN.", pathParam("id", "ID da management edge."))));
        paths.put("/api/v1/rebac/management-closure", pathGet(get("ReBAC", "Listar management closure", "Lista a tabela transitiva calculada da hierarquia de gestores. Requer OWNER ou ADMIN.")));
        paths.put("/api/v1/rebac/management-closure/recalculate", pathPost(post("ReBAC", "Recalcular management closure", "Recalcula caminhos transitivos da hierarquia a partir das arestas ativas. Requer OWNER ou ADMIN.", null)));
        paths.put("/api/v1/rebac/enums/manager-scope-types", pathGet(get("ReBAC", "Listar ManagerScopeType", "Lista os escopos de gestao aceitos pelo dominio ReBAC. Requer OWNER ou ADMIN.")));
        paths.put("/api/v1/rebac/enums/manager-role-levels", pathGet(get("ReBAC", "Listar ManagerRoleLevel", "Lista niveis hierarquicos e seus pesos usados pelo PolicyService. Requer OWNER ou ADMIN.")));

        paths.put("/api/v1/schedules", pathGet(get("Escalas e Trocas", "Listar escala mensal", "Lista turnos de trabalho de um mes e ano.", queryParamRequired("year", "Ano da escala."), queryParamRequired("month", "Mes da escala, de 1 a 12."))));
        paths.put("/api/v1/schedules/generate", protectedPost(post("Escalas e Trocas", "Gerar escala mensal", "Gera escala mensal a partir das regras de planejamento e disponibilidade.", "GenerateScheduleRequest")));
        paths.put("/api/v1/schedules/swap-requests", path(
                get("Escalas e Trocas", "Listar solicitacoes de troca", "Lista solicitacoes de troca de escala existentes."),
                post("Escalas e Trocas", "Solicitar troca de escala", "Cria solicitacao de troca para o usuario autenticado.", "CreateShiftSwapRequest")
        ));
        paths.put("/api/v1/schedules/swap-requests/{id}/decision", pathPatch(patch("Escalas e Trocas", "Decidir solicitacao de troca", "Aprova ou rejeita solicitacao de troca conforme decisao administrativa.", "DecideShiftSwapRequest", pathParam("id", "ID da solicitacao de troca."))));
        paths.put("/api/v1/schedules/swap-requests/{id}/colleague-approval", pathPatch(patch("Escalas e Trocas", "Aprovar troca pelo colega", "Registra aceite do colega envolvido na troca de escala.", pathParam("id", "ID da solicitacao de troca."))));
        paths.put("/api/v1/schedules/dashboard-summary", pathGet(get("Escalas e Trocas", "Resumo do dashboard de escala", "Retorna indicadores do mes para dashboard de escala.", queryParamRequired("year", "Ano do resumo."), queryParamRequired("month", "Mes do resumo, de 1 a 12."))));
        paths.put("/api/v1/scheduling/month-calendar", pathGet(get("Escala Inteligente", "Gerar calendario mensal", "Gera os dias de um mes com marcacao de fim de semana e espaco para aplicacao de feriados por unidade.", queryParamRequired("year", "Ano do calendario."), queryParamRequired("month", "Mes do calendario, de 1 a 12."), queryParam("unitId", "ID da unidade operacional."), queryParam("timezone", "Timezone IANA. Padrao: America/Sao_Paulo."))));
        paths.put("/api/v1/scheduling/legends", pathGet(get("Escala Inteligente", "Listar legendas de escala", "Lista as legendas padrao da fundacao mensal com impacto operacional e minutos previstos.")));
        paths.put("/api/v1/scheduling/holidays", path(
                get("Escala Inteligente", "Listar feriados de escala", "Lista feriados configurados para a empresa no ano informado, incluindo feriados globais da empresa e feriados especificos da unidade.", queryParamRequired("year", "Ano dos feriados."), queryParam("unitId", "ID da unidade operacional.")),
                post("Escala Inteligente", "Criar feriado de escala", "Cria um feriado nacional, estadual, municipal ou customizado para a empresa, opcionalmente restrito a uma unidade.", "HolidayRequest")
        ));
        paths.put("/api/v1/scheduling/cycles", path(
                get("Escala Inteligente", "Listar ciclos mensais de escala", "Lista todos os ciclos de escala da empresa do usuario autenticado."),
                post("Escala Inteligente", "Criar ciclo mensal de escala", "Cria um ciclo mensal em rascunho para a empresa e unidade informadas, evitando duplicidade de ciclo ativo no mesmo periodo.", "ScheduleCycleRequest")
        ));
        paths.put("/api/v1/scheduling/cycles/{id}", pathGet(get("Escala Inteligente", "Buscar ciclo mensal de escala", "Retorna um ciclo mensal de escala da empresa do usuario autenticado usando o UUID publico do ciclo.", pathParam("id", "UUID publico do ciclo mensal."))));
        paths.put("/api/v1/scheduling/cycles/{id}/assignments", path(
                get("Escala Inteligente", "Listar atribuicoes do ciclo", "Lista as atribuicoes diarias do ciclo mensal usando o UUID publico do ciclo.", pathParam("id", "UUID publico do ciclo mensal.")),
                null,
                null,
                patch("Escala Inteligente", "Substituir atribuicoes do ciclo", "Substitui de forma idempotente as atribuicoes diarias de um ciclo em rascunho, validacao ou retificacao. O horario padrao vale para os dias de trabalho sem ajuste proprio.", "CycleAssignmentsRequest", pathParam("id", "UUID publico do ciclo mensal.")),
                null
        ));
        paths.put("/api/v1/scheduling/cycles/{id}/counters", pathGet(get("Escala Inteligente", "Calcular contadores do ciclo", "Calcula dias trabalhados, descansos, ausencias, neutros e minutos previstos por colaborador no ciclo.", pathParam("id", "UUID publico do ciclo mensal."))));
        paths.put("/api/v1/scheduling/cycles/{id}/validate", pathPost(post("Escala Inteligente", "Validar ciclo mensal de escala", "Calcula alertas de validacao do ciclo mensal, incluindo ciclo vazio, excesso de dias trabalhados consecutivos e trabalho planejado em fim de semana ou feriado.", null, pathParam("id", "UUID publico do ciclo mensal."))));
        paths.put("/api/v1/scheduling/cycles/{id}/alerts", pathGet(get("Escala Inteligente", "Listar alertas do ciclo", "Lista os alertas calculados para o ciclo mensal usando as atribuicoes atuais.", pathParam("id", "UUID publico do ciclo mensal."))));
        paths.put("/api/v1/scheduling/cycles/{id}/alerts/{alertId}/acknowledge", pathPost(post("Escala Inteligente", "Registrar ciencia de alerta", "Registra ou atualiza ciencia do usuario autenticado sobre um alerta calculado do ciclo mensal.", "AcknowledgeValidationAlertRequest", pathParam("id", "UUID publico do ciclo mensal."), pathParam("alertId", "UUID calculado do alerta."))));
        paths.put("/api/v1/scheduling/cycles/{id}/publication-preview", pathGet(get("Escala Inteligente", "Consultar previa da publicacao", "Calcula, sem gravar, os turnos a criar e a cancelar, os ajustes manuais perdidos e as trocas a desfazer. Responde 409 com o motivo nos mesmos casos da publicacao, exceto lotacao do setor e capacidade minima, conferidas so ao publicar.", pathParam("id", "UUID publico do ciclo mensal."))));
        paths.put("/api/v1/scheduling/cycles/{id}/undo-publication", protectedPost(post("Escala Inteligente", "Desfazer publicacao vigente", "Volta ao estado anterior a publicacao vigente, de hoje em diante. Turnos e trocas que ela cancelou sao devolvidos e o ciclo volta a rascunho ou, havendo versao anterior, a retificado. Responde 409 com os motivos quando algo mudou depois dela ou uma troca a devolver envolve um dia ja iniciado. Dias passados nao mudam e sao listados.", null, pathParam("id", "UUID publico do ciclo mensal."))));
        paths.put("/api/v1/scheduling/cycles/{id}/publish", protectedPost(post("Escala Inteligente", "Publicar ciclo mensal de escala", "Publica um ciclo em rascunho, validacao ou retificacao quando nao houver alertas criticos pendentes de ciencia e grava a escala diaria de hoje em diante. Edicoes manuais sao substituidas e trocas ainda nao cumpridas sao canceladas. Responde 409 quando falta horario, uma regra de jornada e violada ou a pessoa ja esta em outro ciclo publicado no mesmo dia. Com previewReference, responde 409 com o codigo PUBLICATION_PREVIEW_STALE se algo mudou depois da previa.", "PublishCycleRequest", pathParam("id", "UUID publico do ciclo mensal."))));
        paths.put("/api/v1/scheduling/cycles/{id}/rectify", protectedPost(post("Escala Inteligente", "Abrir retificacao do ciclo mensal", "Move um ciclo publicado para retificacao e incrementa a versao de negocio para permitir ajustes auditaveis antes do arquivamento.", null, pathParam("id", "UUID publico do ciclo mensal."))));
        paths.put("/api/v1/scheduling/cycles/{id}/archive", protectedPost(post("Escala Inteligente", "Arquivar ciclo mensal de escala", "Arquiva um ciclo mensal publicado ou retificado, preservando historico e liberando novo ciclo ativo para o mesmo periodo.", null, pathParam("id", "UUID publico do ciclo mensal."))));

        paths.put("/api/v1/check-in", pathPost(post("Ponto", "Registrar ponto", "Registra ponto do usuario autenticado validando geolocalizacao permitida e IP de origem.", "CheckInRequest")));

        paths.put("/api/v1/reports/payroll", pathGet(get("Relatorios", "Relatorio de folha", "Gera dados de folha para a empresa do usuario autenticado no mes informado.", queryParamRequired("month", "Mes de referencia no formato esperado pelo service."))));
        paths.put("/api/v1/reports/payroll/export", pathGet(get("Relatorios", "Exportar folha CSV", "Exporta o relatorio de folha do mes em arquivo CSV.", queryParamRequired("month", "Mes de referencia no formato esperado pelo service."))));

        paths.put("/api/v1/team/invitations", path(
                get("Convites", "Listar convites", "Lista convites da empresa do usuario autenticado."),
                post("Convites", "Convidar usuario", "Cria convite para novo membro da equipe e retorna token/status do convite.", "TeamInvitationRequest")
        ));
        paths.put("/api/v1/team/invitations/token/{token}", pathGet(getPublic("Convites", "Buscar convite por token", "Consulta convite publico por token para preencher fluxo de cadastro.", pathParam("token", "Token do convite."))));
        paths.put("/api/v1/team/invitations/{id}", pathDelete(delete("Convites", "Cancelar convite", "Cancela convite de equipe da empresa do usuario autenticado.", pathParam("id", "ID do convite."))));

        paths.put("/api/v1/billing/checkout", pathPost(post("Billing", "Criar sessao de checkout", "Gera uma URL do Stripe Checkout para assinatura de plano.", "BillingCheckoutRequest")));
        paths.put("/api/v1/billing/subscription", pathGet(get("Billing", "Consultar assinatura", "Retorna dados da assinatura ativa da empresa do usuario.")));
        paths.put("/api/v1/billing/cancel", pathPost(post("Billing", "Cancelar assinatura", "Solicita o cancelamento da assinatura ativa no Stripe.", null)));
        paths.put("/api/v1/billing/webhook", pathPost(postPublic("Billing", "Webhook do Stripe", "Endpoint assincrono para recebimento de eventos do Stripe (pagamento, atualizacao), protegido por assinatura digital.", null)));

        // Stats
        paths.put("/api/v1/stats/summary", pathGet(get("Relatorios", "Resumo estatistico do dashboard", "Retorna indicadores do mes para o dashboard administrativo.", queryParamRequired("year", "Ano do resumo."), queryParamRequired("month", "Mes do resumo, de 1 a 12."))));
        paths.put("/api/v1/stats/marketing", pathGet(get("Marketing", "Estatisticas de marketing", "Retorna metricas de conversao de leads e atribuicao de campanhas. Requer ADMIN, OWNER ou MARKETING.")));

        paths.put("/api/v1/audit-logs", pathGet(get("Auditoria", "Consultar logs de auditoria", "Lista eventos de auditoria da empresa do usuario autenticado. Requer OWNER ou ADMIN.", queryParam("actor", "Filtro parcial por ator/email."), queryParam("action", "Filtro parcial por acao."), queryParam("entityType", "Filtro exato por tipo de entidade."), queryParam("page", "Pagina zero-based."), queryParam("size", "Tamanho da pagina, limitado pelo backend."))));

        // Mensageria e Notificações (ReBAC)
        paths.put("/api/v1/messages", path(
                get("Mensageria", "Listar mensagens", "Retorna mensagens e solicitacoes recebidas ou enviadas pelo usuario autenticado, opcionalmente filtrando por status.", queryParam("status", "Status da mensagem (PENDING, APPROVED, REJECTED, READ)."), queryParam("page", "Pagina (zero-based)."), queryParam("size", "Tamanho da pagina.")),
                post("Mensageria", "Criar/Enviar mensagem", "Envia uma mensagem ou cria uma solicitacao de decisao.", "MessageRequest")
        ));
        paths.put("/api/v1/messages/{id}/decision", pathPatch(patch("Mensageria", "Decidir solicitacao", "Aprova ou rejeita uma solicitacao pendente (por exemplo, troca de escala ou permissao).", "MessageDecisionRequest", pathParam("id", "ID da mensagem/solicitacao."))));

        // Capacidade Operacional
        paths.put("/api/v1/operational-capacities", path(
                get("Capacidade Operacional", "Listar capacidades", "Retorna a lista completa de capacidades operacionais configuradas para a empresa do usuario logado."),
                post("Capacidade Operacional", "Definir capacidade", "Configura uma nova capacidade minima operacional para um setor ou posto de trabalho.", "OperationalCapacityRequest")
        ));
        paths.put("/api/v1/operational-capacities/target", pathGet(get("Capacidade Operacional", "Buscar por setor ou posto", "Retorna capacidades operacionais filtradas por targetId e targetType.", queryParamRequired("targetId", "ID do setor ou posto de trabalho."), queryParamRequired("targetType", "Tipo de destino (SECTOR ou WORK_POST)."))));
        paths.put("/api/v1/operational-capacities/{id}", path(
                null,
                null,
                put("Capacidade Operacional", "Atualizar capacidade", "Atualiza os limites de capacidade operacional existentes.", "OperationalCapacityRequest", pathParam("id", "ID do registro de capacidade.")),
                null,
                delete("Capacidade Operacional", "Excluir capacidade", "Exclui a configuracao de capacidade operacional informada.", pathParam("id", "ID do registro de capacidade."))
        ));

        // IA Chatbot Webhook
        paths.put("/api/v1/webhooks/chatbot", pathPost(postPublic("IA", "Webhook do Chatbot", "Recebe payloads simulados de mensagens do WhatsApp/Telegram para analise de trocas via IA.", "ChatbotWebhookRequest")));

        paths.put("/actuator/health", pathGet(getPublic("Operacional", "Health check", "Retorna o estado de saude do backend para validacao local, Docker e monitoramento.")));
        paths.put("/actuator/health/liveness", pathGet(getPublic("Operacional", "Liveness", "Confirma que o processo esta vivo sem depender de servicos externos.")));
        paths.put("/actuator/health/readiness", pathGet(getPublic("Operacional", "Readiness", "Confirma que banco e Redis necessarios para atender trafego estao disponiveis.")));

        return paths;
    }

    private Map<String, Object> pathGet(Map<String, Object> operation) {
        return path(operation, null, null, null, null);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> protectedPost(Map<String, Object> operation) {
        var responses = (Map<String, Object>) operation.get("responses");
        var schema = Map.of("$ref", "#/components/schemas/ApiError");
        responses.put("503", response("Servico temporariamente indisponivel.",
                Map.of("content", Map.of("application/json", Map.of("schema", schema)))));
        return pathPost(operation);
    }

    private Map<String, Object> pathPost(Map<String, Object> operation) {
        return path(null, operation, null, null, null);
    }

    private Map<String, Object> pathPatch(Map<String, Object> operation) {
        return path(null, null, null, operation, null);
    }

    private Map<String, Object> pathDelete(Map<String, Object> operation) {
        return path(null, null, null, null, operation);
    }

    private Map<String, Object> path(Map<String, Object> get, Map<String, Object> post) {
        return path(get, post, null, null, null);
    }

    private Map<String, Object> path(Map<String, Object> get, Map<String, Object> post, Map<String, Object> put, Map<String, Object> patch, Map<String, Object> delete) {
        Map<String, Object> path = new LinkedHashMap<>();
        if (get != null) {
            path.put("get", get);
        }
        if (post != null) {
            path.put("post", post);
        }
        if (put != null) {
            path.put("put", put);
        }
        if (patch != null) {
            path.put("patch", patch);
        }
        if (delete != null) {
            path.put("delete", delete);
        }
        return path;
    }

    @SafeVarargs
    private Map<String, Object> get(String tag, String summary, String description, Map<String, Object>... parameters) {
        return operation(tag, summary, description, false, null, parameters);
    }

    @SafeVarargs
    private Map<String, Object> getPublic(String tag, String summary, String description, Map<String, Object>... parameters) {
        return operation(tag, summary, description, true, null, parameters);
    }

    @SafeVarargs
    private Map<String, Object> post(String tag, String summary, String description, String requestName, Map<String, Object>... parameters) {
        return operation(tag, summary, description, false, requestName, parameters);
    }

    private Map<String, Object> postPublic(String tag, String summary, String description, String requestName) {
        return operation(tag, summary, description, true, requestName);
    }

    @SafeVarargs
    private Map<String, Object> put(String tag, String summary, String description, String requestName, Map<String, Object>... parameters) {
        return operation(tag, summary, description, false, requestName, parameters);
    }

    @SafeVarargs
    private Map<String, Object> patch(String tag, String summary, String description, Map<String, Object>... parameters) {
        return operation(tag, summary, description, false, null, parameters);
    }

    @SafeVarargs
    private Map<String, Object> patch(String tag, String summary, String description, String requestName, Map<String, Object>... parameters) {
        return operation(tag, summary, description, false, requestName, parameters);
    }

    @SafeVarargs
    private Map<String, Object> delete(String tag, String summary, String description, Map<String, Object>... parameters) {
        return operation(tag, summary, description, false, null, parameters);
    }

    @SafeVarargs
    private Map<String, Object> deleteWithBody(String tag, String summary, String description, String requestName, Map<String, Object>... parameters) {
        return operation(tag, summary, description, false, requestName, parameters);
    }

    @SafeVarargs
    private Map<String, Object> operation(String tag, String summary, String description, boolean publicEndpoint, String requestName, Map<String, Object>... parameters) {
        Map<String, Object> operation = new LinkedHashMap<>();
        operation.put("tags", List.of(tag));
        operation.put("summary", summary);
        operation.put("description", description);
        operation.put("operationId", operationId(tag, summary));
        if (parameters.length > 0) {
            operation.put("parameters", List.of(parameters));
        }
        if (requestName != null) {
            operation.put("requestBody", requestBody(requestName));
        }
        String responseName = inferResponseName(summary, requestName);
        operation.put("responses", responses(responseName));
        if (publicEndpoint) {
            operation.put("security", List.of());
        }
        return operation;
    }

    private String operationId(String tag, String summary) {
        return (tag + " " + summary)
                .toLowerCase()
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
    }

    private Map<String, Object> requestBody(String requestName) {
        Map<String, Object> schema = buildRequestSchema(requestName);

        Map<String, Object> mediaType = new LinkedHashMap<>();
        mediaType.put("schema", schema);

        Map<String, Object> requestBody = new LinkedHashMap<>();
        requestBody.put("required", !"PublishCycleRequest".equals(requestName));
        requestBody.put("description", requestName);
        requestBody.put("content", Map.of("application/json", mediaType));
        return requestBody;
    }

    private Map<String, Object> buildRequestSchema(String requestName) {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("title", requestName);

        Map<String, Object> properties = new LinkedHashMap<>();

        switch (requestName) {
            case "AuthenticationRequest":
                properties.put("email", Map.of("type", "string", "example", "admin@escala.local"));
                properties.put("password", Map.of("type", "string", "format", "password", "example", "********"));
                properties.put("companySlug", Map.of("type", "string", "example", "escala-demo"));
                properties.put("recaptchaToken", Map.of("type", "string", "example", "<recaptcha-token>"));
                break;
            case "RegisterRequest":
                properties.put("username", Map.of("type", "string", "example", "gestor1"));
                properties.put("email", Map.of("type", "string", "example", "gestor1@escala.local"));
                properties.put("password", Map.of("type", "string", "format", "password", "example", "********"));
                properties.put("companyName", Map.of("type", "string", "example", "Minha Empresa LTDA"));
                properties.put("companySlug", Map.of("type", "string", "example", "minha-empresa"));
                properties.put("recaptchaToken", Map.of("type", "string", "example", "<recaptcha-token>"));
                break;
            case "ForgotPasswordRequest":
                properties.put("email", Map.of("type", "string", "example", "admin@escala.local"));
                properties.put("companySlug", Map.of("type", "string", "example", "escala-demo"));
                properties.put("recaptchaToken", Map.of("type", "string", "example", "<recaptcha-token>"));
                break;
            case "ResetPasswordRequest":
                properties.put("code", Map.of("type", "string", "example", "<reset-code>"));
                properties.put("password", Map.of("type", "string", "format", "password", "example", "********"));
                properties.put("passwordConfirmation", Map.of("type", "string", "format", "password", "example", "********"));
                properties.put("recaptchaToken", Map.of("type", "string", "example", "<recaptcha-token>"));
                break;
            case "CompleteRegistrationRequest":
                properties.put("companyName", Map.of("type", "string", "example", "Minha Empresa LTDA"));
                properties.put("cnpj", Map.of("type", "string", "example", "12.345.678/0001-90"));
                properties.put("password", Map.of("type", "string", "format", "password", "example", "********"));
                break;
            case "GoogleLoginRequest":
                properties.put("idToken", Map.of("type", "string", "example", "<google-id-token>"));
                properties.put("companySlug", Map.of("type", "string", "example", "escala-demo"));
                properties.put("recaptchaToken", Map.of("type", "string", "example", "<recaptcha-token>"));
                properties.put("attribution", Map.of(
                    "type", "object",
                    "properties", Map.of(
                        "utm_source", Map.of("type", "string", "example", "google"),
                        "utm_medium", Map.of("type", "string", "example", "cpc"),
                        "utm_campaign", Map.of("type", "string", "example", "blackfriday")
                    )
                ));
                break;
            case "ContactRequest":
                properties.put("name", Map.of("type", "string", "example", "João Silva"));
                properties.put("email", Map.of("type", "string", "example", "joao@empresa.com"));
                properties.put("subject", Map.of("type", "string", "example", "Dúvida sobre planos"));
                properties.put("message", Map.of("type", "string", "example", "Gostaria de saber mais sobre o plano Professional."));
                properties.put("recaptchaToken", Map.of("type", "string", "example", "<recaptcha-token>"));
                break;
            case "LeadCaptureRequest":
                properties.put("name", Map.of("type", "string", "example", "João Silva"));
                properties.put("email", Map.of("type", "string", "example", "joao@empresa.com"));
                properties.put("phone", Map.of("type", "string", "example", "+5531999998888"));
                properties.put("companyName", Map.of("type", "string", "example", "Minha Empresa LTDA"));
                properties.put("employeeRange", Map.of("type", "string", "enum", List.of("1-10", "11-50", "51-100", "101-200", "201-500", "501+"), "example", "51-100"));
                properties.put("companySegment", Map.of("type", "string", "example", "seguranca"));
                properties.put("marketingConsentGranted", Map.of("type", "boolean", "example", true));
                properties.put("consentVersion", Map.of("type", "string", "example", "marketing-consent-v1"));
                properties.put("landingPageSlug", Map.of("type", "string", "example", "seguranca-e-facilities"));
                properties.put("campaignSlug", Map.of("type", "string", "example", "google-cpc-seguranca-6x1"));
                properties.put("recaptchaToken", Map.of("type", "string", "example", "<recaptcha-token>"));
                break;
            case "LearningProgressRequest":
                properties.put("module", Map.of("type", "string", "example", "Treinamento Inicial"));
                properties.put("topic", Map.of("type", "string", "example", "introducao-escala"));
                properties.put("completed", Map.of("type", "boolean", "example", true));
                properties.put("notes", Map.of("type", "string", "example", "Comentários adicionais sobre o progresso"));
                break;
            case "UpdateCurrentUserRequest":
                properties.put("username", Map.of("type", "string", "example", "admin_novo"));
                properties.put("email", Map.of("type", "string", "example", "admin@escala.local"));
                properties.put("theme", Map.of("type", "string", "example", "dark"));
                properties.put("avatarUrl", Map.of("type", "string", "example", "http://avatar.url"));
                properties.put("address", Map.of("type", "string", "example", "Rua A, 123"));
                properties.put("cep", Map.of("type", "string", "example", "30140-000"));
                properties.put("street", Map.of("type", "string", "example", "Rua A"));
                properties.put("number", Map.of("type", "string", "example", "123"));
                properties.put("complement", Map.of("type", "string", "example", "Apto 1"));
                properties.put("neighborhood", Map.of("type", "string", "example", "Centro"));
                properties.put("city", Map.of("type", "string", "example", "Belo Horizonte"));
                properties.put("state", Map.of("type", "string", "example", "MG"));
                properties.put("position", Map.of("type", "string", "example", "Diretor"));
                properties.put("function", Map.of("type", "string", "example", "Administrador"));
                break;
            case "ChangePasswordRequest":
                properties.put("currentPassword", Map.of("type", "string", "format", "password", "example", "********"));
                properties.put("newPassword", Map.of("type", "string", "format", "password", "example", "********"));
                break;
            case "RoleChangeRequest":
                properties.put("roleName", Map.of("type", "string", "example", "MANAGER"));
                break;
            case "ThemeRequest":
                properties.put("theme", Map.of("type", "string", "example", "dark"));
                break;
            case "SectorRequest":
                properties.put("name", Map.of("type", "string", "example", "UTI Pediátrica"));
                properties.put("description", Map.of("type", "string", "example", "Ala de internação intensiva pediátrica"));
                properties.put("maxSeats", Map.of("type", "integer", "example", 5));
                break;
            case "ProjectRequest":
                properties.put("name", Map.of("type", "string", "example", "Plantão Noturno HGB"));
                properties.put("description", Map.of("type", "string", "example", "Alocação do plantão noturno no Hospital Geral"));
                properties.put("active", Map.of("type", "boolean", "example", true));
                break;
            case "AiContextRequest":
                properties.put("employeeId", uuidSchema());
                properties.put("shiftId", uuidSchema());
                properties.put("date", Map.of("type", "string", "format", "date", "example", "2026-06-25"));
                properties.put("sectorId", uuidSchema());
                break;
            case "WorkPostRequest":
                properties.put("name", Map.of("type", "string", "example", "Posto de Recepção"));
                properties.put("description", Map.of("type", "string", "example", "Guarita de entrada do bloco A"));
                properties.put("project", Map.of(
                    "type", "object",
                    "properties", Map.of("id", uuidSchema())
                ));
                break;
            case "GenerateScheduleRequest":
                properties.put("year", Map.of("type", "integer", "example", 2026));
                properties.put("month", Map.of("type", "integer", "example", 6));
                properties.put("startTime", Map.of("type", "string", "format", "time", "example", "08:00:00"));
                properties.put("endTime", Map.of("type", "string", "format", "time", "example", "17:00:00"));
                properties.put("workMode", Map.of("type", "string", "example", "PRESENCIAL"));
                properties.put("maxPresentialPerDay", Map.of("type", "integer", "example", 10));
                properties.put("employeeIds", Map.of("type", "array", "items", uuidSchema(), "example", List.of("11111111-1111-1111-1111-111111111111", "22222222-2222-2222-2222-222222222222")));
                break;
            case "CheckInRequest":
                properties.put("latitude", Map.of("type", "number", "format", "double", "example", -23.55052));
                properties.put("longitude", Map.of("type", "number", "format", "double", "example", -46.633308));
                properties.put("deviceFingerprint", Map.of("type", "string", "example", "browser-fingerprint-abc123xyz"));
                properties.put("recaptchaToken", Map.of("type", "string", "example", "<recaptcha-token>"));
                break;
            case "EscalaRequest":
                properties.put("employeeId", uuidSchema());
                properties.put("dates", Map.of("type", "array", "items", Map.of("type", "string", "format", "date"), "example", List.of("2026-06-20", "2026-06-21")));
                properties.put("startTime", Map.of("type", "string", "format", "time", "example", "08:00:00"));
                properties.put("endTime", Map.of("type", "string", "format", "time", "example", "17:00:00"));
                properties.put("workMode", Map.of("type", "string", "enum", List.of("PRESENCIAL", "REMOTO"), "example", "PRESENCIAL"));
                properties.put("padraoEscala", Map.of("type", "string", "enum", List.of("COMUM", "SEIS_X_UM", "CINCO_X_DOIS", "DOZE_X_TRINTA_E_SEIS"), "example", "COMUM"));
                properties.put("notes", Map.of("type", "string", "example", "Escala do plantão"));
                properties.put("sectorId", uuidSchema());
                properties.put("projectId", uuidSchema());
                properties.put("companyId", uuidSchema());
                break;
            case "ManagerAssignmentRequest":
                properties.put("managerUserId", uuidSchema());
                properties.put("scopeType", Map.of("type", "string", "enum", List.of("COMPANY", "SECTOR", "PROJECT", "WORK_POST", "TEAM", "EMPLOYEE"), "example", "SECTOR"));
                properties.put("scopeId", uuidSchema());
                properties.put("roleLevel", Map.of("type", "string", "enum", List.of("OWNER", "ADMIN", "MANAGER_DIRETOR", "MANAGER_GERENTE", "MANAGER_COORDENADOR", "MANAGER_SUPERVISOR"), "example", "MANAGER_GERENTE"));
                properties.put("startsAt", Map.of("type", "string", "format", "date-time", "example", "2026-06-24T08:00:00"));
                properties.put("endsAt", Map.of("type", "string", "format", "date-time", "example", "2026-12-31T18:00:00"));
                properties.put("active", Map.of("type", "boolean", "example", true));
                break;
            case "ManagementEdgeRequest":
                properties.put("parentUserId", uuidSchema());
                properties.put("childUserId", uuidSchema());
                properties.put("relationType", Map.of("type", "string", "example", "REPORTS_TO"));
                properties.put("startsAt", Map.of("type", "string", "format", "date-time", "example", "2026-06-24T08:00:00"));
                properties.put("endsAt", Map.of("type", "string", "format", "date-time", "example", "2026-12-31T18:00:00"));
                properties.put("active", Map.of("type", "boolean", "example", true));
                break;
            case "CreateShiftSwapRequest":
                properties.put("requesterId", uuidSchema());
                properties.put("originalShiftId", uuidSchema());
                properties.put("compensationDate", Map.of("type", "string", "format", "date", "example", "2026-06-25"));
                properties.put("comments", Map.of("type", "string", "example", "Necessidade pessoal"));
                break;
            case "DecideShiftSwapRequest":
                properties.put("approved", Map.of("type", "boolean", "example", true));
                properties.put("effective", Map.of("type", "boolean", "example", true));
                properties.put("adminComments", Map.of("type", "string", "example", "Aprovado de acordo com a escala"));
                break;
            case "EmployeeRequest":
                properties.put("fullName", Map.of("type", "string", "example", "João Silva"));
                properties.put("email", Map.of("type", "string", "example", "joao.silva@empresa.com"));
                properties.put("active", Map.of("type", "boolean", "example", true));
                properties.put("sectorId", uuidSchema());
                properties.put("projectId", uuidSchema());
                break;
            case "CompanyRequest":
                properties.put("name", Map.of("type", "string", "example", "Minha Empresa LTDA"));
                properties.put("cnpj", Map.of("type", "string", "example", "12.345.678/0001-90"));
                properties.put("active", Map.of("type", "boolean", "example", true));
                properties.put("planType", Map.of("type", "string", "example", "TRIAL"));
                properties.put("allowedRadius", Map.of("type", "integer", "example", 100));
                properties.put("latitude", Map.of("type", "number", "format", "double", "example", -23.55052));
                properties.put("longitude", Map.of("type", "number", "format", "double", "example", -46.633308));
                break;
            case "TeamInvitationRequest":
                properties.put("email", Map.of("type", "string", "example", "novo_membro@empresa.com"));
                properties.put("roleName", Map.of("type", "string", "example", "USER"));
                break;
            case "BillingCheckoutRequest":
                properties.put("planType", Map.of("type", "string", "example", "PROFESSIONAL"));
                properties.put("successUrl", Map.of("type", "string", "example", "http://localhost:3000/success"));
                properties.put("cancelUrl", Map.of("type", "string", "example", "http://localhost:3000/cancel"));
                break;
            case "MessageRequest":
                properties.put("receiverId", uuidSchema());
                properties.put("type", Map.of("type", "string", "enum", List.of("PERMISSION_REQUEST", "SHIFT_SWAP", "MESSAGE", "CHAT"), "example", "PERMISSION_REQUEST"));
                properties.put("title", Map.of("type", "string", "example", "Solicitação de Acesso"));
                properties.put("content", Map.of("type", "string", "example", "Solicito permissão para gerenciar a escala do setor UTI."));
                properties.put("metadata", Map.of("type", "string", "example", "{\"sectorId\":1}"));
                break;
            case "MessageDecisionRequest":
                properties.put("decision", Map.of("type", "string", "enum", List.of("APPROVED", "REJECTED"), "example", "APPROVED"));
                break;
            case "OperationalCapacityRequest":
                properties.put("targetId", uuidSchema());
                properties.put("targetType", Map.of("type", "string", "enum", List.of("SECTOR", "WORK_POST"), "example", "SECTOR"));
                properties.put("dayOfWeek", Map.of("type", "integer", "minimum", 1, "maximum", 7, "example", 1));
                properties.put("startTime", Map.of("type", "string", "format", "time", "example", "08:00:00"));
                properties.put("endTime", Map.of("type", "string", "format", "time", "example", "17:00:00"));
                properties.put("minEmployeesRequired", Map.of("type", "integer", "example", 2));
                break;
            case "HolidayRequest":
                properties.put("date", Map.of("type", "string", "format", "date", "example", "2026-12-25"));
                properties.put("name", Map.of("type", "string", "example", "Natal"));
                properties.put("type", Map.of("type", "string", "enum", List.of("NATIONAL", "STATE", "MUNICIPAL", "CUSTOM"), "example", "NATIONAL"));
                properties.put("unitId", uuidSchema());
                break;
            case "ScheduleCycleRequest":
                properties.put("year", Map.of("type", "integer", "example", 2026));
                properties.put("month", Map.of("type", "integer", "minimum", 1, "maximum", 12, "example", 6));
                properties.put("unitId", uuidSchema());
                properties.put("timezone", Map.of("type", "string", "example", "America/Sao_Paulo"));
                break;
            case "PublishCycleRequest":
                properties.put("previewReference", Map.of("type", "string", "maxLength", 64, "description", "Campo reference da previa confirmada pelo gestor."));
                break;
            case "CycleAssignmentsRequest":
                properties.put("assignments", Map.of(
                        "type", "array",
                        "items", Map.of(
                                "type", "object",
                                "properties", Map.of(
                                        "employeeId", Map.of("type", "string", "format", "uuid", "example", "11111111-1111-1111-1111-111111111111"),
                                        "date", Map.of("type", "string", "format", "date", "example", "2026-06-01"),
                                        "legendCode", Map.of("type", "string", "example", "T"),
                                        "modality", Map.of("type", "string", "enum", List.of("PRESENCIAL", "REMOTO"), "example", "PRESENCIAL"),
                                        "startTime", timeSchema("08:00:00"),
                                        "endTime", timeSchema("17:00:00")
                                )
                        )
                ));
                properties.put("defaultStartTime", timeSchema("08:00:00"));
                properties.put("defaultEndTime", timeSchema("17:00:00"));
                break;
            case "AcknowledgeValidationAlertRequest":
                properties.put("reason", Map.of("type", "string", "example", "Ciente do risco e cobertura confirmada pela operacao."));
                break;
            case "ChatbotWebhookRequest":
                properties.put("senderEmail", Map.of("type", "string", "example", "colaborador@escala.local"));
                properties.put("message", Map.of("type", "string", "example", "Preciso de uma troca para o meu plantão de amanhã"));
                properties.put("phone", Map.of("type", "string", "example", "+5531999998888"));
                break;
            default:
                schema.put("description", "Payload " + requestName + ". Consulte os DTOs Java do backend para os campos exatos.");
                return schema;
        }

        schema.put("properties", properties);
        return schema;
    }

    private Map<String, Object> responses() {
        return responses(null);
    }

    private Map<String, Object> responses(String responseName) {
        Map<String, Object> responses = new LinkedHashMap<>();
        if (responseName != null) {
            Map<String, Object> schema = buildResponseSchema(responseName);
            Map<String, Object> mediaType = new LinkedHashMap<>();
            mediaType.put("schema", schema);
            responses.put("200", Map.of(
                "description", "Operacao realizada com sucesso.",
                "content", Map.of("application/json", mediaType)
            ));
        } else {
            responses.put("200", Map.of("description", "Operacao realizada com sucesso."));
        }
        Map<String, Object> errorContent = Map.of("content", Map.of("application/json", Map.of(
                "schema", Map.of("$ref", "#/components/schemas/ApiError"))));
        responses.put("400", response("Requisicao invalida ou regra de dominio violada.", errorContent));
        responses.put("401", response("Token ausente, invalido ou expirado.", errorContent));
        responses.put("403", response("Usuario autenticado sem permissao para a operacao.", errorContent));
        responses.put("404", response("Recurso nao encontrado.", errorContent));
        responses.put("409", response("Conflito com o estado atual do recurso.", errorContent));
        responses.put("429", response("Limite de requisicoes excedido.", errorContent));
        responses.put("500", response("Falha interna sem exposicao de detalhes tecnicos.", errorContent));
        return responses;
    }

    private Map<String, Object> response(String description, Map<String, Object> content) {
        Map<String, Object> response = new LinkedHashMap<>(content);
        response.put("description", description);
        return response;
    }

    private String inferResponseName(String summary, String requestName) {
        String s = summary.toLowerCase();
        if (s.equals("autorizar leitura de avatar")) return "AvatarAccessResponse";
        if (s.contains("autenticar") || s.contains("registrar usuario") || s.contains("google")) {
            return "AuthResponse";
        }
        if (s.contains("usuario") || s.contains("users") || s.contains("minha senha") || s.contains("role")) {
            return "UserResponse";
        }
        if (s.contains("funcionario")) {
            return "EmployeeResponse";
        }
        if (s.contains("empresa")) {
            return "CompanyResponse";
        }
        if (s.contains("setor")) {
            return "SectorResponse";
        }
        if (s.contains("projeto")) {
            return "ProjectResponse";
        }
        if (s.contains("posto de trabalho")) {
            return "WorkPostResponse";
        }
        if (s.contains("mensagem") || s.contains("solicitacao") || s.contains("decidir")) {
            return "MessageResponse";
        }
        if (s.contains("capacidade")) {
            return "OperationalCapacityResponse";
        }
        if (s.contains("calendario mensal")) {
            return "MonthCalendarResponse";
        }
        if (s.contains("legendas de escala")) {
            return "LegendResponse";
        }
        if (s.contains("feriado")) {
            return "HolidayResponse";
        }
        if (s.equals("consultar previa da publicacao")) return "CyclePublicationPreviewResponse";
        if (s.equals("desfazer publicacao vigente")) return "CyclePublicationUndoResponse";
        if (s.equals("minhas atividades publicadas")) return "AtividadePublicadaResponse";
        if (s.contains("ciclo mensal")) {
            return "ScheduleCycleResponse";
        }
        if (s.contains("atribuicoes do ciclo")) {
            return "CycleAssignmentResponse";
        }
        if (s.contains("contadores do ciclo")) {
            return "CycleCounterResponse";
        }
        if (s.contains("alertas do ciclo") || s.contains("validar ciclo")) {
            return "CycleValidationAlertResponse";
        }
        if (s.contains("ciencia de alerta")) {
            return "ValidationAcknowledgementResponse";
        }
        if (s.contains("ponto") || s.contains("check-in")) {
            return "CheckInResponse";
        }
        if (s.contains("escala") || s.contains("schedule")) {
            return "EscalaResponse";
        }
        if (s.contains("troca")) {
            return "ShiftSwapResponse";
        }
        if (s.contains("checkout")) {
            return "CheckoutResponse";
        }
        if (s.contains("assinatura")) {
            return "SubscriptionResponse";
        }
        if (s.contains("progresso")) {
            return "LearningProgressResponse";
        }
        if (s.contains("folha") || s.contains("payroll")) {
            return "PayrollResponse";
        }
        if (s.contains("estatistico") || s.contains("marketing")) {
            return "StatsResponse";
        }
        if (s.contains("webhook")) {
            return "WebhookResponse";
        }
        return null;
    }

    private Map<String, Object> buildResponseSchema(String responseName) {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("title", responseName);

        Map<String, Object> properties = new LinkedHashMap<>();

        switch (responseName) {
            case "AuthResponse":
                properties.put("token", Map.of("type", "string", "example", "<jwt-token>"));
                properties.put("user", Map.of(
                    "type", "object",
                    "properties", Map.of(
                        "id", uuidSchema(),
                        "username", Map.of("type", "string", "example", "admin"),
                        "email", Map.of("type", "string", "example", "admin@escala.local")
                    )
                ));
                break;
            case "AvatarAccessResponse":
                properties.put("userId", uuidSchema());
                properties.put("companyId", uuidSchema());
                break;
            case "UserResponse":
                properties.put("id", uuidSchema());
                properties.put("username", Map.of("type", "string", "example", "admin"));
                properties.put("email", Map.of("type", "string", "example", "admin@escala.local"));
                properties.put("roles", Map.of("type", "array", "items", Map.of("type", "string"), "example", List.of("ADMIN")));
                properties.put("theme", Map.of("type", "string", "example", "dark"));
                properties.put("avatarUrl", Map.of("type", "string", "example", "http://avatar.url"));
                properties.put("active", Map.of("type", "boolean", "example", true));
                break;
            case "EmployeeResponse":
                properties.put("id", uuidSchema());
                properties.put("fullName", Map.of("type", "string", "example", "João Silva"));
                properties.put("email", Map.of("type", "string", "example", "joao.silva@empresa.com"));
                properties.put("active", Map.of("type", "boolean", "example", true));
                properties.put("sectorId", uuidSchema());
                properties.put("projectId", uuidSchema());
                break;
            case "CompanyResponse":
                properties.put("id", uuidSchema());
                properties.put("name", Map.of("type", "string", "example", "Minha Empresa LTDA"));
                properties.put("cnpj", Map.of("type", "string", "example", "12.345.678/0001-90"));
                properties.put("active", Map.of("type", "boolean", "example", true));
                properties.put("planType", Map.of("type", "string", "example", "TRIAL"));
                properties.put("allowedRadius", Map.of("type", "integer", "example", 100));
                break;
            case "SectorResponse":
                properties.put("id", uuidSchema());
                properties.put("name", Map.of("type", "string", "example", "UTI Pediátrica"));
                properties.put("description", Map.of("type", "string", "example", "Ala intensiva"));
                properties.put("maxSeats", Map.of("type", "integer", "example", 5));
                break;
            case "ProjectResponse":
                properties.put("id", uuidSchema());
                properties.put("name", Map.of("type", "string", "example", "Plantão Noturno HGB"));
                properties.put("description", Map.of("type", "string", "example", "Ala HGB"));
                properties.put("active", Map.of("type", "boolean", "example", true));
                break;
            case "WorkPostResponse":
                properties.put("id", uuidSchema());
                properties.put("name", Map.of("type", "string", "example", "Posto Recepção"));
                properties.put("description", Map.of("type", "string", "example", "Guarita bloco A"));
                break;
            case "MessageResponse":
                properties.put("id", uuidSchema());
                properties.put("senderId", uuidSchema());
                properties.put("receiverId", uuidSchema());
                properties.put("type", Map.of("type", "string", "example", "PERMISSION_REQUEST"));
                properties.put("title", Map.of("type", "string", "example", "Solicitação"));
                properties.put("content", Map.of("type", "string", "example", "Permissão para escala."));
                properties.put("status", Map.of("type", "string", "example", "PENDING"));
                properties.put("metadata", Map.of("type", "string", "example", "{}"));
                break;
            case "OperationalCapacityResponse":
                properties.put("id", uuidSchema());
                properties.put("targetId", uuidSchema());
                properties.put("targetType", Map.of("type", "string", "example", "SECTOR"));
                properties.put("dayOfWeek", Map.of("type", "integer", "example", 1));
                properties.put("startTime", Map.of("type", "string", "example", "08:00:00"));
                properties.put("endTime", Map.of("type", "string", "example", "17:00:00"));
                properties.put("minEmployeesRequired", Map.of("type", "integer", "example", 2));
                break;
            case "CheckInResponse":
                properties.put("message", Map.of("type", "string", "example", "Ponto registrado com sucesso dentro da área permitida"));
                break;
            case "AtividadePublicadaResponse":
                properties.put("date", Map.of("type", "string", "format", "date", "example", "2026-06-20"));
                properties.put("legendCode", Map.of("type", "string", "example", "TR"));
                properties.put("legendLabel", Map.of("type", "string", "example", "Treinamento"));
                properties.put("workMode", Map.of("type", "string", "enum", List.of("PRESENCIAL", "REMOTO"), "example", "PRESENCIAL"));
                break;
            case "CyclePublicationPreviewResponse":
                properties.put("reference", Map.of("type", "string", "nullable", true));
                properties.put("updatesDailySchedule", Map.of("type", "boolean", "example", true));
                properties.put("businessVersion", Map.of("type", "integer", "example", 2));
                properties.put("effectiveFrom", Map.of("type", "string", "format", "date", "example", "2026-06-10"));
                properties.put("createdShifts", Map.of("type", "integer", "example", 20));
                properties.put("cancelledShifts", Map.of("type", "integer", "example", 18));
                properties.put("lostEdits", Map.of("type", "integer", "example", 2));
                properties.put("cancelledSwaps", Map.of("type", "integer", "example", 1));
                properties.put("keptSwaps", Map.of("type", "integer", "example", 0));
                properties.put("losses", Map.of("type", "array", "items", Map.of("type", "object", "properties", Map.of(
                        "type", Map.of("type", "string", "enum", List.of("EDIT", "REMOVAL", "SWAP")),
                        "employeeId", uuidSchema(),
                        "employeeName", Map.of("type", "string", "example", "Ana Silva"),
                        "date", Map.of("type", "string", "format", "date", "example", "2026-06-12")))));
                properties.put("unlistedLosses", Map.of("type", "integer", "example", 0));
                break;
            case "CyclePublicationUndoResponse":
                properties.put("cycle", Map.of("type", "object", "description", "Mesmo formato da consulta do ciclo."));
                properties.put("undoneVersion", Map.of("type", "integer", "example", 2));
                properties.put("cancelledShifts", Map.of("type", "integer", "example", 20));
                properties.put("restoredShifts", Map.of("type", "integer", "example", 18));
                properties.put("restoredSwaps", Map.of("type", "integer", "example", 1));
                properties.put("unchangedDays", Map.of("type", "array", "items", Map.of("type", "object", "properties", Map.of(
                        "employeeId", uuidSchema(),
                        "employeeName", Map.of("type", "string", "example", "Ana Silva"),
                        "date", Map.of("type", "string", "format", "date", "example", "2026-06-02")))));
                properties.put("unlistedUnchangedDays", Map.of("type", "integer", "example", 0));
                break;
            case "EscalaResponse":
                properties.put("id", uuidSchema());
                properties.put("employeeId", uuidSchema());
                properties.put("shiftDate", Map.of("type", "string", "example", "2026-06-20"));
                properties.put("startTime", Map.of("type", "string", "example", "08:00:00"));
                properties.put("endTime", Map.of("type", "string", "example", "17:00:00"));
                properties.put("workMode", Map.of("type", "string", "example", "PRESENCIAL"));
                properties.put("padraoEscala", Map.of("type", "string", "example", "COMUM"));
                properties.put("notes", Map.of("type", "string", "example", "Plantão"));
                properties.put("sectorId", uuidSchema());
                properties.put("projectId", uuidSchema());
                properties.put("version", Map.of("type", "integer", "example", 0));
                break;
            case "ShiftSwapResponse":
                properties.put("id", uuidSchema());
                properties.put("requesterId", uuidSchema());
                properties.put("originalShiftId", uuidSchema());
                properties.put("compensationDate", Map.of("type", "string", "example", "2026-06-25"));
                properties.put("comments", Map.of("type", "string", "example", "Troca"));
                properties.put("status", Map.of("type", "string", "example", "SOLICITADO"));
                break;
            case "CheckoutResponse":
                properties.put("url", Map.of("type", "string", "example", "https://checkout.stripe.com/..."));
                break;
            case "SubscriptionResponse":
                properties.put("id", uuidSchema());
                properties.put("status", Map.of("type", "string", "example", "ACTIVE"));
                properties.put("planType", Map.of("type", "string", "example", "TRIAL"));
                properties.put("stripeSubscriptionId", Map.of("type", "string", "example", "sub_123"));
                break;
            case "LearningProgressResponse":
                properties.put("id", uuidSchema());
                properties.put("module", Map.of("type", "string", "example", "Treinamento"));
                properties.put("topic", Map.of("type", "string", "example", "escala"));
                properties.put("completed", Map.of("type", "boolean", "example", true));
                break;
            case "PayrollResponse":
                properties.put("month", Map.of("type", "string", "example", "2026-06"));
                properties.put("totalHours", Map.of("type", "integer", "example", 160));
                properties.put("totalEmployees", Map.of("type", "integer", "example", 10));
                break;
            case "StatsResponse":
                properties.put("activeEmployees", Map.of("type", "integer", "example", 50));
                properties.put("totalSectors", Map.of("type", "integer", "example", 5));
                properties.put("totalProjects", Map.of("type", "integer", "example", 3));
                break;
            case "WebhookResponse":
                properties.put("status", Map.of("type", "string", "example", "success"));
                properties.put("action", Map.of("type", "string", "example", "SUGGEST_REPLACEMENT"));
                properties.put("response", Map.of("type", "string", "example", "Olá! Analisamos a mensagem..."));
                properties.put("suggestions", Map.of("type", "array", "items", Map.of("type", "string"), "example", List.of("João Silva (joao@escala.local)")));
                break;
            case "HolidayResponse":
                properties.put("id", Map.of("type", "string", "format", "uuid", "example", "22222222-2222-2222-2222-222222222222"));
                properties.put("date", Map.of("type", "string", "format", "date", "example", "2026-12-25"));
                properties.put("name", Map.of("type", "string", "example", "Natal"));
                properties.put("type", Map.of("type", "string", "example", "NATIONAL"));
                properties.put("unitId", uuidSchema());
                break;
            case "ScheduleCycleResponse":
                properties.put("id", Map.of("type", "string", "format", "uuid", "example", "33333333-3333-3333-3333-333333333333"));
                properties.put("year", Map.of("type", "integer", "example", 2026));
                properties.put("month", Map.of("type", "integer", "example", 6));
                properties.put("unitId", uuidSchema());
                properties.put("timezone", Map.of("type", "string", "example", "America/Sao_Paulo"));
                properties.put("status", Map.of("type", "string", "example", "PUBLICADO"));
                properties.put("businessVersion", Map.of("type", "integer", "example", 1));
                properties.put("publishedAt", Map.of("type", "string", "format", "date-time"));
                properties.put("publishedBy", Map.of("type", "string", "example", "admin@escala.local"));
                properties.put("archivedAt", Map.of("type", "string", "format", "date-time"));
                properties.put("archivedBy", Map.of("type", "string", "example", "admin@escala.local"));
                properties.put("createdAt", Map.of("type", "string", "format", "date-time"));
                properties.put("updatedAt", Map.of("type", "string", "format", "date-time"));
                properties.put("defaultStartTime", timeSchema("08:00:00"));
                properties.put("defaultEndTime", timeSchema("17:00:00"));
                properties.put("publication", Map.of(
                        "type", "object",
                        "nullable", true,
                        "description", "Efeito na escala diaria. Preenchido so na resposta da publicacao.",
                        "properties", Map.of(
                                "businessVersion", Map.of("type", "integer", "example", 1),
                                "effectiveFrom", Map.of("type", "string", "format", "date", "example", "2026-06-01"),
                                "createdShifts", Map.of("type", "integer", "example", 20),
                                "cancelledShifts", Map.of("type", "integer", "example", 3),
                                "cancelledSwaps", Map.of("type", "integer", "example", 1),
                                "keptSwaps", Map.of("type", "integer", "example", 0)
                        )
                ));
                break;
            case "CycleAssignmentResponse":
                properties.put("id", Map.of("type", "string", "format", "uuid", "example", "44444444-4444-4444-4444-444444444444"));
                properties.put("employeeId", Map.of("type", "string", "format", "uuid", "example", "11111111-1111-1111-1111-111111111111"));
                properties.put("employeeName", Map.of("type", "string", "example", "Ana Silva"));
                properties.put("date", Map.of("type", "string", "format", "date", "example", "2026-06-01"));
                properties.put("legendCode", Map.of("type", "string", "example", "T"));
                properties.put("legendLabel", Map.of("type", "string", "example", "Trabalho"));
                properties.put("legendImpact", Map.of("type", "string", "example", "WORKED"));
                properties.put("plannedMinutes", Map.of("type", "integer", "example", 480));
                properties.put("modality", Map.of("type", "string", "example", "PRESENCIAL"));
                properties.put("startTime", timeSchema("08:00:00"));
                properties.put("endTime", timeSchema("17:00:00"));
                break;
            case "CycleCounterResponse":
                properties.put("employeeId", Map.of("type", "string", "format", "uuid", "example", "11111111-1111-1111-1111-111111111111"));
                properties.put("employeeName", Map.of("type", "string", "example", "Ana Silva"));
                properties.put("workedDays", Map.of("type", "integer", "example", 20));
                properties.put("restDays", Map.of("type", "integer", "example", 8));
                properties.put("absenceDays", Map.of("type", "integer", "example", 1));
                properties.put("neutralDays", Map.of("type", "integer", "example", 1));
                properties.put("plannedMinutes", Map.of("type", "integer", "example", 9600));
                break;
            case "CycleValidationAlertResponse":
                properties.put("id", Map.of("type", "string", "format", "uuid", "example", "55555555-5555-5555-5555-555555555555"));
                properties.put("severity", Map.of("type", "string", "example", "WARNING"));
                properties.put("ruleCode", Map.of("type", "string", "example", "WEEKEND_WORK"));
                properties.put("message", Map.of("type", "string", "example", "Funcionario possui trabalho planejado em fim de semana"));
                properties.put("employeeId", Map.of("type", "string", "format", "uuid", "example", "11111111-1111-1111-1111-111111111111"));
                properties.put("employeeName", Map.of("type", "string", "example", "Ana Silva"));
                properties.put("date", Map.of("type", "string", "format", "date", "example", "2026-06-06"));
                properties.put("acknowledged", Map.of("type", "boolean", "example", false));
                properties.put("acknowledgedAt", Map.of("type", "string", "format", "date-time"));
                break;
            case "ValidationAcknowledgementResponse":
                properties.put("id", Map.of("type", "string", "format", "uuid", "example", "66666666-6666-6666-6666-666666666666"));
                properties.put("alertId", Map.of("type", "string", "format", "uuid", "example", "55555555-5555-5555-5555-555555555555"));
                properties.put("ruleCode", Map.of("type", "string", "example", "WEEKEND_WORK"));
                properties.put("severity", Map.of("type", "string", "example", "WARNING"));
                properties.put("acknowledgedBy", Map.of("type", "string", "example", "admin@escala.local"));
                properties.put("reason", Map.of("type", "string", "example", "Ciente do risco e cobertura confirmada."));
                properties.put("acknowledgedAt", Map.of("type", "string", "format", "date-time"));
                break;
            default:
                schema.put("description", "Retorno " + responseName + ". Consulte os DTOs/Entities Java do backend.");
                return schema;
        }

        schema.put("properties", properties);
        return schema;
    }

    private Map<String, Object> pathParam(String name, String description) {
        return parameter(name, "path", description, true);
    }

    private Map<String, Object> queryParam(String name, String description) {
        return parameter(name, "query", description, false);
    }

    private Map<String, Object> queryParamRequired(String name, String description) {
        return parameter(name, "query", description, true);
    }

    private Map<String, Object> timeSchema(String example) {
        return Map.of("type", "string", "format", "time", "example", example);
    }

    private Map<String, Object> uuidSchema() {
        return Map.of(
                "type", "string",
                "format", "uuid",
                "example", "11111111-1111-1111-1111-111111111111"
        );
    }

    private Map<String, Object> parameter(String name, String in, String description, boolean required) {
        Map<String, Object> parameter = new LinkedHashMap<>();
        parameter.put("name", name);
        parameter.put("in", in);
        parameter.put("description", description);
        parameter.put("required", required);
        parameter.put("schema", Map.of("type", "string"));
        return parameter;
    }
}

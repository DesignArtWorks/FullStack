# Plano da #188

Base origin/develop 64235ef. Revisar DataInitializer, Flyway, application.yml, manifestos Compose, testes e documentação. Remover DDL do runner e garantir o catálogo de papéis sem atribuições. O gatilho legado declara setor BIGINT, enquanto o schema usa UUID. Manter a verificação em PostgreSQL via migração versionada. Sem endpoints novos nem alteração de autorização.

## Constituição antes das tarefas

| ID | Estado | Evidência ou responsável |
|---|---|---|
| CON-01 | PASS desenho | Spring e Flyway controlam inicialização. |
| CON-02 | PASS desenho | Configuração e persistência fora do domínio. |
| CON-03 | PENDING | Engenharia verifica proteção de empresas existentes. |
| CON-04 | PENDING | Engenharia prova opt-in e idempotência. |
| CON-05 | PENDING | Somente fixtures efêmeras e saídas agregadas. |
| CON-06 | N/A | Nenhum contrato REST ou evento alterado. |
| CON-07 | N/A | Sem mudança de tela. |
| CON-08 | PENDING | RED, GREEN, integração, Docker e gates. |
| CON-09 | PENDING | H2, PR e integração posteriores. |

Rollback por correção progressiva mantendo seed desligado. Não apagar dados ou reverter para inicialização automática. Registrar divergências em cópia isolada.

O gatilho preserva BEFORE UPDATE OR DELETE, a referência NEW para atualização e OLD para exclusão e a exclusão da própria linha da contagem diária. A migração usa os tipos da tabela e restringe capacidade e funcionários à empresa. Regras sobre intervalos sobrepostos e concorrência permanecem fora desta entrega. Falha de migração agora impede inicialização. Conferir propriedade da função legada antes de atualizar bancos existentes.

FR-05 usa DemoAccountGuard na inicialização e uma fixture isolada em scripts/security/seed-profiles.py. Não há mudança em TenantContext ou IAM. O controle reconhece o par de identificadores reservado, sem tentar identificar contas renomeadas. Inventário manual continua necessário antes de promover uma base.

## Revisão local antes de propor PR

| ID | Estado | Evidência |
|---|---|---|
| CON-01 | PASS | Spring mantém IAM e PostgreSQL mantém a estrutura via Flyway. |
| CON-02 | PASS | Alterações de configuração e persistência, sem dependências novas. A migração hexagonal continua gradual. |
| CON-03 | PASS local | Papel global separado da demonstração. Gatilho filtra por empresa. |
| CON-04 | PASS local | Condição exclusiva e transação única para demonstração. |
| CON-05 | PASS local | Dados sintéticos, BCrypt, proteção sem exclusão e sem log dos identificadores. |
| CON-06 | N/A | Sem modificação REST, eventos ou comunicações. |
| CON-07 | N/A | Não há mudança visual ou comercial. |
| CON-08 | Parcial | Evidências locais em tasks.md. CI ainda pendente. |
| CON-09 | Pendente | Revisão H2 pelo responsável, publicação, checks e PR para develop. Sem promoção para main. |

## Retomada do Draft #201

A revisão de FR-06 substitui a decisão inicial de manter BEFORE. Reproduzir em CapacityTriggerIntegrationTest antes da correção. Ajustar o gatilho da migração V2026122801 ainda em Draft e ensaiada somente em bancos descartáveis. Validar após a instrução usando OLD e o conjunto resultante, preservando o critério de turno contido na janela. Não alterar API, entidades, dados locais ou permissões. Constitution Check inicial acima reaplicado. CON-03, CON-04 e CON-08 em revalidação. CON-09 pendente de revisão do Draft.

## Revisão T006 antes da atualização do PR

- CON-01 e CON-02 permanecem atendidos. Apenas persistência e teste de integração do backend.
- CON-03 e CON-04 verificados por isolamento de empresa e validação da perda de cobertura de origem.
- CON-05 preservado por rollback da instrução rejeitada e fixtures sintéticas.
- CON-06 e CON-07 sem mudanças de contrato ou tela.
- CON-08 com resultados locais em tasks.md. A CI deve validar a nova revisão.
- CON-09 permanece pendente de revisão e integração via PR. Sem autorização para merge.

Ajuste de versão ainda não integrada. A mudança de checksum requer recriar apenas os bancos descartáveis de ensaio que já aplicaram a versão inicial. Se houver aplicação em base persistente, interromper a adoção e preparar migração adicional sem apagar dados ou mascarar o histórico. A verificação opera por instrução e não serializa alterações em transações concorrentes. Falha de capacidade deve reverter a instrução. Para rollback da entrega, corrigir por PR sem reativar seed por omissão.

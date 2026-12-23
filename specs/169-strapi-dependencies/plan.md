# Plano da #169
[Requisitos](spec.md) · [Tarefas](tasks.md). H1 conforme PROV-01. Atualizar axios e limitar a alteração de domutils aos consumidores em renderkid. As versões disponíveis de pretty-error e renderkid ainda referenciam a cadeia antiga. Usar instalação limpa e testes de contrato antes de H2. Em regressão, suspender a entrega, rever manifesto e lockfile juntos e manter a publicação bloqueada.
## Constitution Check inicial
CON-01 e CON-02 preservam fronteiras e dependências de domínio. CON-03 e CON-04 exigem validar a separação de identidade do CMS. CON-05 usa dados sintéticos. CON-06 exclui mudança REST. CON-07 exige build do painel. CON-08 exige comparação SCA e testes. CON-09 pendente de H2, PR e CI. Repetir antes do PR.

## Decisão após o teste de compatibilidade
O override direto de domutils 4.1.0 com css-select 4.3.0 produziu TypeError em adapter.isTag na renderização de erros. A correção usa css-select 7.0.0 e htmlparser2 12.0.0 no escopo de renderkid 3.0.0. Ambos aceitam domutils ^4.0.2. css-what continua em 8.1.0 pelo lockfile. Risco residual de manutenção devido aos intervalos originais de renderkid e dos consumidores de axios. Reavaliar os overrides quando os pais declararem versões seguras e repetir os testes em cada upgrade.
## Constitution Check após validação
CON-01/02 mantidos sem mudanças em domínio ou fronteiras. CON-03/04 cobertos pela integração de identidade e acesso editorial. CON-05 com banco sintético descartado e informações sanitizadas. CON-06 sem alteração REST. CON-07 build e login renderizado. CON-08 ver [evidências](tasks.md). CON-09 pendente de revisão H2, publicação e CI. Repetir antes do PR.

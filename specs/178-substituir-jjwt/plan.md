# Plano #178
[Entrevista](interview.md). Base develop 0c32fd4093f7eba3b112daac762aae335aca4a20. Branch security/issue-178-substituir-jjwt.

## H1 proposto
Avaliar spring-security-oauth2-jose com Nimbus gerenciado pelo ecossistema Spring, sem configurar um segundo fluxo de autenticação. Backend/java-app1/demo usa Java 25, Boot 4.1.3 e BOM Security 7.1.3. Resolução transitiva e compatibilidade ainda não testadas. Justificativa da dependência proposta é substituir os três módulos JJWT por implementação integrada ao Spring Security.

Alterar pom.xml, service/JwtService.java e config/JwtAuthenticationFilter.java. Conferir chamadas em AuthenticationService e contratos NextAuth/BFF. Propor leitura de tokens HS256 vigentes válidos até expirar, sem segundo parser, mudança de segredo ou ampliação da janela de validade. Sem mudança REST prevista. Em incompatibilidade, interromper a entrega e decidir sobre reautenticação antes de prosseguir. Recuperação por PR para uma versão validada, preservando a SCA.

## Constitution Check inicial
- CON-01 PASS. Spring mantém autenticação e autorização.
- CON-02 PASS. Escopo de infraestrutura IAM existente. Sem alegar migração hexagonal.
- CON-03 PENDING. Testar isolamento e identidade ativa em T4.
- CON-04 PENDING. Responsável pelo H1 decide continuidade de tokens.
- CON-05 PASS no plano. Fixtures sintéticas, sem segredos, dados reais ou logs de tokens.
- CON-06 PENDING. Contratos e erros em T2 a T4.
- CON-07 N/A. Sem mudança de interface prevista.
- CON-08 PENDING. Evidências técnicas em T5.
- CON-09 PENDING. Branch dedicada criada, sem PR ou integração.

Repetir CON-01 a CON-09 antes do PR. H2 após primeira fatia, sem merge implícito.

H1 aprovado conforme entrevista. CON-04 aprovado para preservar JWS HS256 válidos. T2 usa tokens efêmeros em laboratório privado, sem dados reais.

## Constitution Check após validação local
CON-01 e CON-02 PASS pelo escopo IAM sem alteração de fronteiras. CON-03 PASS pelos testes de isolamento e usuário inativo. CON-04 PASS com H1 e interoperabilidade T2. CON-05 PASS com registros agregados e dados sintéticos. CON-06 PASS local pelos testes T2 a T4 sem mudança REST. CON-07 N/A sem UX nova. CON-08 PASS local conforme tasks.md. CON-09 pendente de H2, PR e CI. Rever antes do PR.

A chave HS256 em Base64 precisa ter pelo menos 32 bytes decodificados e a duração configurada precisa ser positiva. Configuração inválida impede inicialização. Em regressão, interromper a promoção, corrigir por PR e repetir os testes. Não retornar ao componente bloqueado. A migração não introduz serviço de identidade externo nem resolve por si só revogação imediata de tokens.

# Evidências #178
- [x] T1 FR-01. [SCA](https://github.com/DesignArtWorks/FullStack/actions/runs/52198951204/job/161416033662) e inspeção de pom.xml, JwtService e JwtAuthenticationFilter em 0c32fd4. JJWT 0.11.5, emissão HS256 e parseClaimsJws. Nenhuma conclusão de falso positivo.
- [x] H1. Registrar decisão humana sobre JOSE e compatibilidade antes de editar código.
- [x] T2 FR-02. Caracterizar tokens sintéticos legados e contratos de login, renovação, logout e sessão. Ajustar JwtAuthenticationFilterTest e executar AuthenticationServiceTest.
- [x] T3 FR-01/02. Migrar emissão e validação, testar formatos recusados, expiração e assinatura. Conferir árvore e JAR. Parada H2.
- [x] T4 FR-03. Integração Spring e BFF com identidade inativa, divergência de sujeito, permissões e isolamento. Incluir AvatarAuthorizationIntegrationTest.
- [ ] T5 FR-04. Testes completos, lint aplicável, build, Docker, health, Swagger, OpenAPI, SBOM, SCA, revisão constitucional. Registrar SHAs, PR, CI, riscos e recuperação na #99.
- [ ] T6. Após integração autorizada, revalidar #177 antes da ativação real da #143. Produção segue pendente.

## Resultados locais para H2
Commit de implementação 95f7c62f859dc1c14b0031f448a703ed29e9a041. Base 0c32fd4. Sem publicação ou merge.

- T2. Antes da substituição, um teste temporário emitiu um JWS HS256 sintético pelo JwtService legado com JJWT 0.11.5. Após a troca, outro teste temporário confirmou a leitura do mesmo sujeito. Sem chaves ou tokens no Git. JwtServiceTest mantém regressão de compatibilidade sem typ e valida os claims emitidos. AuthenticationServiceTest existente passou. Não há endpoint de refresh no AuthenticationController. O ensaio cobre nova autenticação, sem alegar renovação automática.
- T3. Spring Security OAuth2 JOSE 7.1.3 e Nimbus JOSE JWT 10.9.1 resolvidos pelo Maven. Nenhum JJWT na árvore, no JAR ou no CycloneDX. JwtServiceTest cobre chave errada, algoritmo inesperado, zip, formatos recusados, restrições temporais e identidade. O filtro valida uma vez e busca a identidade ativa no backend. Não houve alteração de REST, OpenAPI, banco ou segredo.
- T4. AvatarAuthorizationIntegrationTest confirmou 401 para identidade desativada e 404 entre empresas. JwtAuthenticationFilterTest confirmou papéis e empresa atuais. Ensaio isolado com PostgreSQL 17, Redis 7.4, imagem local escala-backend:production com JAR recém-compilado montado somente para leitura e Next em modo start. Health, readiness, Swagger e OpenAPI 200. Cadastro sintético, Bearer, login NextAuth, sessão e /api/bff/users/me passaram. Após logout, acesso negado sem sessão e novo login aprovado. Sem dados ou serviços originais.
- T5 local. Java 25, Maven com -Dapi.version=1.44 -Pintegration package, 211 testes sem falhas, erros ou skips. Node 26, pnpm lint com 77 avisos e zero erros, typecheck e build aprovados. Playwright test:e2e:ci passou 12/12 com backend simulado, separadamente do ensaio real.
- T5 local. CycloneDX Maven 2.9.1 com escopo de testes. Trivy 0.74.0 da CI, base atualizada em 2026-12-27 UTC, zero HIGH/CRITICAL no SBOM Java sem exceção. Mesma faixa sem achados bloqueantes nos lockfiles do CMS, frontend e ação de cache Maven com a política existente. Nenhuma nova supressão. Não equivale a CI remota ou análise de todas as severidades.
- Pendente. H2 humano, publicação, PR, CI, registro na #99 e T6. A #143 e o PR #177 continuam independentes.

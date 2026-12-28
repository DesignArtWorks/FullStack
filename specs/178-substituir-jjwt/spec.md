# #178 • Substituição do JJWT
[Origem](https://github.com/DesignArtWorks/FullStack/issues/178) · [Decisões](interview.md) · [SCA](https://github.com/DesignArtWorks/FullStack/actions/runs/52198951204/job/161416033662)

## US1 — Autenticação e continuidade de sessão (P1)
Usuários de NextAuth/BFF precisam manter a identidade e os limites de acesso durante a migração do backend. A #99 mantém o bloqueio da entrega.

- FR-01. Remover JJWT das dependências diretas, transitivas e do pacote. O [aviso](https://github.com/advisories/GHSA-j78m-9g88-c867) descreve JWE e inclui a versão instalada. O caminho observado usa JWS HS256. A aplicabilidade ao fluxo atual requer avaliação documentada.
- FR-02. Preservar contratos de autenticação e renovação. Aceitar somente JWS HS256 válido, sem compressão, com expiração válida. Exigir correspondência entre sujeito e id para autenticação. Falhas não concedem identidade nem expõem tokens.
- FR-03. Manter a consulta à identidade ativa e às permissões no backend. Impedir acesso entre empresas, usuários inativos e elevação de privilégios.
- FR-04. Comprovar interoperabilidade com fixtures sintéticas, CI e SCA sem exceção. Preservar gates da #99 e separação da #143.

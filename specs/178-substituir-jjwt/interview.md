# Retomada da análise de segurança
Fonte humana — Wemerson solicitou a criação da filha da #99 conforme a proposta de substituição do JJWT, em branch própria antes da ativação real do Redis da #143. Preservar a #136 e o Draft #177. Sem autorização de integração ou promoção.

A análise do código e os alertas da CI fundamentam a proposta técnica, sem comprovar exploração. A decisão H1 sobre a biblioteca e a continuidade dos tokens válidos permanece pendente. H2 após a primeira fatia validada.

H1 aprovado por Wemerson para migrar para Spring Security OAuth2 JOSE com Nimbus mantendo compatibilidade, executar testes completos, Docker, Swagger, autenticação integrada e SCA. Sem merge e sem alteração da #136 ou do PR #177.

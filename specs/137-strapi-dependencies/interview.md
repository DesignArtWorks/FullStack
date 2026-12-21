# Dossiê da #137 — 17/12/2026

## 1. Problema, público e resultado
Wemerson, mantenedor do Escala, pediu a correção das dependências do Strapi que bloqueiam o PR #135, em branch separada de develop. O critério é reconciliar o lockfile com os alertas, preservar a #136 e validar o CMS em Node 22. Retomada da discussão de SCA da #99. Não há aceite de risco implícito.

## 2. Proveniência
- P01, pedido nesta conversa e [issue #137](https://github.com/DesignArtWorks/FullStack/issues/137), filha da #99. Preservar o trabalho local e não usar --force.
- P02, evidência. Log Trivy fornecido pelo usuário (#139), [CI #140](https://github.com/DesignArtWorks/FullStack/actions/runs/50098631897/job/154463957418) e manifests em f3426c2. A #136 tem outro lockfile.
- P03, exploração e síntese. Pergunta de H1 nesta conversa sobre atualizar os três pacotes do Strapi para 5.67.0 mantendo o Router compatível e o bloqueio se necessário. Resposta humana “Aprovo a atualização conjunta para 5.67.0”.
- P04, verificação técnica. Metadados npm consultados em 17/12. @strapi/admin e @strapi/strapi 5.67.0 declaram react-router-dom ^6.30.3. A última 6.x consultada é 6.30.6.

## 3. Medidas
Base com 25 ocorrências High/Critical. Conferir resolução de cada família no lockfile, instalação limpa, testes e build. Só a CI da revisão avaliada pode comprovar o gate.

## 4. Alternativas e limites
Forçar a versão 7 de React Router DOM violaria os peers do painel. Uma compilação verde não provaria a compatibilidade. Preferir atualização suportada sem ocultar alertas.

## 5. Pendências
H1 específico para P03. H2 de revisão do resultado pendente. O responsável deve avaliar separadamente qualquer migração incompatível ou aceite formal. Não há autorização de merge por inferência.

## Retomada de 18/12/2026
P05. Após o ensaio isolado com 7.18.8, aviso de peer apresentado e pergunta sobre aplicação na #137, o mantenedor solicitou aplicar a correção, executar testes, validar painel, build e SCA com Node 22 e atualizar o PR #138 em Draft. H1 da segunda fatia e publicação em Draft autorizados. Preservar #136. H2 anterior limitado ao Draft. Sem autorização de merge ou aceite de risco.

## P06 — adaptação do koa-session
Após a demonstração da falha da troca direta por Zod 4 e do ensaio com as dez funções adaptadas, o mantenedor aprovou nesta conversa versionar a correção com Zod 4.6.7 sobre o PR #140, testar com Node 22, executar SCA e publicar em Draft. H1 e publicação restritos a esse escopo. Sem merge, alteração da #136 ou aceite de risco.

## P07 — moderados do PR #141
Após o resultado de T006 o mantenedor pediu, nesta conversa, analisar 28 moderados, corrigir versões compatíveis na branch do #141 e validar testes, build e SCA com Node 22. Preservar #136. Sem --force, mudança de major, novo override ou autorização de integração.

## P08 — dependências transitivas do PR #141

Em 19/12/2026, após o ensaio isolado, o mantenedor aprovou nesta conversa aplicar os quatro overrides testados, repetir testes, build e SCA com Node 22 e documentar antes da publicação. H1 limitado a essa combinação. Preservar #136. H2 antes de publicar. Sem merge.

## P09 — aceite temporário de R01

Em 21/12/2026, após a revisão do PR #141 em 3b879ec, Wemerson relatou que a aplicação funciona normalmente em seu ambiente e aprovou nesta conversa os [termos de R01](spec.md#r01). Autorizou atualizar a documentação da #137 e registrar as evidências na #99. A aprovação amplia P05 apenas quanto à divergência do peer para develop. Manter o #141 em Draft e preservar a #136. A decisão de merge continua separada.

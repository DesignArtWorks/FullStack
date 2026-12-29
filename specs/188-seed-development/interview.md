# Entrevista da #188

Wemerson pediu iniciar a #188 após o merge do #186, restringir DataInitializer ao desenvolvimento e validar em ambiente descartável. Fonte complementar [critérios da #188](https://github.com/DesignArtWorks/FullStack/issues/188), filha da #99.

O objetivo é impedir que a inicialização automática crie empresas e contas demonstrativas fora de uma solicitação local explícita. Afeta operadores e todos os tenants. O sucesso exige zero exemplos em perfil ausente, misto ou não local, manutenção das estruturas obrigatórias e idempotência no ambiente autorizado. H1 limitado à alteração e aos testes locais solicitados. Sem modificação do ambiente existente, da #136, publicação ou promoção. H2 após a fatia validada.

Wemerson esclareceu nesta conversa que os seis usuários servem exclusivamente ao desenvolvimento local. Em seguida confirmou identidades e credenciais distintas e precisou que “root” designa a conta da aplicação com permissão geral. O usuário PostgreSQL é independente. A #188 não inclui criação de administrador, cadastro público privilegiado, alteração de permissões ou troca de senha. A decisão de implementação para a demonstração é aceitar senhas individuais opcionais por ambiente e gerar valores aleatórios não divulgados na ausência delas.

Na retomada, Wemerson aprovou corrigir e testar os três apontamentos do Bugbot no Draft #201. Manter o PR em Draft, sem integração. O provisionamento do administrador global foi separado na #202, filha confirmada da #99, sem criar contas reais.

Wemerson solicitou atualizar a branch do PR #201 com develop, reconciliar #188 e #199, corrigir as duas regressões, testar e acompanhar a CI. Apenas a branch do Draft recebe develop. O PR permanece aberto sem integração em develop ou main e a #136 continua isolada.

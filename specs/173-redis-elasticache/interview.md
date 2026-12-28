# Dossiê da entrevista socrática — Redis e ElastiCache

[Issue #173](https://github.com/DesignArtWorks/FullStack/issues/173) · Wemerson, Produto · Codex · 23/12/2026 · EM_ENTREVISTA

## Decisões e proveniência

| Pergunta | Resposta e origem | Situação |
|---|---|---|
| O que construir? | Wemerson pediu a filha Security P1 da #99 para corrigir o fallback inseguro e preparar ElastiCache, em branch separada. | Escopo de abertura confirmado |
| Para quem? | Gestores que geram e publicam escalas e usuários das rotas protegidas. Inferência da revisão de 0c32fd4. | Validar em H1 |
| Como medir? | Em duas instâncias, verificar contagem comum, exclusão concorrente, ausência de efeitos sem garantia distribuída e recuperação. Proposta de Engenharia em [spec.md](spec.md). | Pendente |

## Observações e riscos

O ensaio local da #143 usou credenciais sintéticas. Com dois clientes e uma instância de cada aplicação, o BFF contou 11 requisições e o Spring 10, ambas com TTL. A prontidão retornou 503, mas o contato retornou 200 durante a indisponibilidade e com senha desatualizada. Neste último caso havia zero chaves. A recuperação foi comprovada após reconfiguração. A duplicação entre instâncias permanece um risco a testar. Nenhum ensaio ocorreu na AWS.

## Perguntas abertas

Wemerson deve confirmar em H1 quais operações devem recusar a requisição sem Redis e em quais perfis a memória é aceitável. Arquitetura e Segurança devem definir topologia, autenticação, limites de espera e garantias durante failover antes da parte dependente. O custo de negar temporariamente uma operação deve ser avaliado frente ao risco de perder limites e exclusão. H2 após a primeira fatia. A solicitação não aprova provisionamento, mudança de segredos ou promoção.

## H1 · decisão posterior de Wemerson

Após a abertura da #173, Wemerson aprovou nesta conversa a política proposta para a primeira fase. Spring e BFF devem recusar com 503 a operação dependente quando faltar decisão distribuída. Memória exige desenvolvimento ou teste explícito e opção ligada. Homologação, produção, ausência ou ambiguidade de perfil falham de forma segura. A implementação, os testes e o ensaio de recuperação local estão autorizados. H2, topologia, autenticação gerenciada e homologação AWS seguem pendentes.

## H2 · segunda fase

Wemerson aprovou os dois commits da primeira fase e pediu concorrência e recuperação com duas réplicas reais. Executar T004, incluindo a proteção de titularidade e o teste de perda da chave previsto em FR-02. Pagamento e mensageria são uma consulta de arquitetura separada, sem autorização para alterar contratos financeiros. Preservar #136 e main.

## T005 · aprovação de Wemerson na retomada após bf0fef3

Aprovação explícita nesta conversa para o endpoint primário privado sem sharding, TLS com validação da cadeia e do hostname, usuários separados por cliente, 700 ms no BFF e 2 s no Spring, falha 503 sem repetir escrita incerta. Implementar e validar em laboratório descartável. Sem provisionar AWS, alterar o Redis local ou promover para main. A publicação futura depende do gate de segurança.

Wemerson solicitou em seguida corrigir a incompatibilidade do Compose de produção sem TLS. O contrato aprovado usa o primário privado externo, sem subir infraestrutura. Preservar o Compose de desenvolvimento.

### FR-04 · retomada do Draft #186

Wemerson solicitou implementar a telemetria, validar T006 e registrar T007 na #99, preservando o Draft sem merge e sem AWS. A comparação de provedores antiabuso não autoriza substituir o reCAPTCHA. Aplicam-se H1 e H2 anteriores e a política aprovada de falha segura.

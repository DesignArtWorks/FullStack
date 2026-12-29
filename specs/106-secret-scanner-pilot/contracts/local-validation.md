# FR-006 / SC-006 — contrato de configuração e rotação

Revisão de 17/12/2026, PROV-018/019. Substitui integralmente o contrato de novembro. O mantenedor e a CI usam Python 3 padrão, sem parâmetros, no checkout. A ferramenta confere declarações nos modelos de exemplo versionados e metadados em scripts/security/rotation-inventory.json. Não verifica o conteúdo dos valores, o ambiente em execução ou a validade de uma credencial. Nunca fornecer .env, logs ou segredos. Não há modo ativo, login, sessão, rede, subprocessos, consulta ao histórico ou escrita.

Cada item lógico agrupa os nomes equivalentes de configuração (incluindo aliases de Compose). As declarações esperadas precisam existir uma única vez em seus respectivos modelos. O inventário deve conter exatamente os IDs previstos, sem duplicatas. Estado PENDING indica revisão ou rotação pendente. ROTATED:#123 e REVOKED:#123 referenciam uma issue de evidência sanitizada por número positivo. Para primeira ativação comprovada, redis.password admite CONFIGURED com referência positiva, como CONFIGURED:#143. O papel novo postgres.runtime admite exclusivamente CONFIGURED:#181. Os demais itens não aceitam esse estado. Ensaios descartáveis mantêm PENDING. Trocas posteriores exigem ROTATED ou REVOKED conforme o caso. O programa só confere a sintaxe. O responsável Wemerson revisa a evidência e coordena rotação antes do gate final da #99. Uma linha de inventário não corresponde necessariamente a um incidente.

A saída JSON contém estado, contagens quando válidas e releases_findings=false. Código 2 indica contrato ou configuração inválida, 3 indica pendência e 0 indica referências registradas em todos os itens. Nenhum código comprova revogação, elimina achado ou autoriza release. A CI verifica a consistência do inventário, aceita explicitamente o estado pendente nesta fase e exibe aviso. Pendências operacionais ficam visíveis para T011 e o aceite final da #99. US1 mantém seu próprio gate 0/42/2.

Com segredo real, relatar sem valores, abrir issue filha e bloquear o PR afetado até remediação. Não confundir uma declaração faltante com exposição comprovada.

## Cobertura

Modelos fixos em Backend/java-app1/demo, Frontend/web-app3/escala, Backend/cms-strapi e Data/postgres (arquivo .env.example), além de .env.compose.example na raiz. Só são aceitas linhas vazias, comentários e declarações simples NOME=valor. A ferramenta ignora a parte após o primeiro sinal de igualdade. Arquivos ausentes, links simbólicos, nomes duplicados ou declarações obrigatórias faltantes invalidam a entrada.

TEMPLATES define aliases e itens. Nomes novos terminados em PASS, PASSWORD, SECRET, TOKEN, SALT, KEY ou KEYS, como palavra separada por sublinhado, exigem revisão. NEXT_PUBLIC_RECAPTCHA_SITE_KEY é uma declaração pública. A convenção não detecta todo nome possível. Cada item é uma responsabilidade de revisão, não uma afirmação de que valores ou ambientes coincidem.

## Raiz do checkout

O verificador resolve a raiz existente antes de montar os caminhos fixos. Um alias no prefixo da raiz é permitido, como em diretórios temporários do macOS. Abaixo dela, diretórios intermediários e arquivos não podem ser links simbólicos. Caminho ausente ou inválido retorna 2 sem expor o caminho na saída. A CLI continua sem parâmetros.

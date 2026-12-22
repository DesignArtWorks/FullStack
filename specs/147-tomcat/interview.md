# Dossiê da #147 · 22/12/2026

Retomada por Codex com Wemerson. Escopo confirmado na conversa após revisão da #146. Sem entrevista fictícia ou autorização de publicação.

- Enquadramento e esclarecimento · PROV-001. O que e para quem? Wemerson solicitou corrigir o Tomcat do backend do Escala para 11.0.29 na filha da #99.
- Exploração e pressupostos · PROV-002. O pedido inclui testes, Docker, Swagger e SCA. O download de Maven falhou antes dos testes na CI da #146. Revalidar sem assumir a causa.
- Aprofundamento e evidências · [job SCA](https://github.com/DesignArtWorks/FullStack/actions/runs/51036448938/job/157573383000) e propriedade 11.0.25 no POM.
- Ampliação e alternativas · verificar o patch isolado antes de considerar troca do Spring Boot ou mudanças de CI. Em regressão, manter bloqueio.
- Síntese e meta-pensamento · sucesso exige artefato corrigido, testes e verificações de execução e segurança. PROV-003 preserva #136 e #146 em Draft, sem merge. Wemerson decide publicação após H2.

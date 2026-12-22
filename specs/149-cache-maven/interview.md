# Retomada da #149 · 22/12/2026

Wemerson e Codex. Registro das decisões existentes na conversa. Escopo de implementação local confirmado, publicação pendente.

- Enquadramento e esclarecimento · PROV-001. Wemerson pediu cache e retentativas para reduzir HTTP 429 na CI do Escala. Destinatários são mantenedores da #99.
- Exploração e pressupostos · PROV-002. A organização permite actions locais. Cache frio e serviço indisponível não garantem acesso ao Central.
- Aprofundamento e evidências · [#148](https://github.com/DesignArtWorks/FullStack/actions/runs/51040112871/job/157588100026) registrou 429 ao baixar o parent. [#146](https://github.com/DesignArtWorks/FullStack/actions/runs/51036448938/job/157573382504) registrou falha do Wrapper sem código HTTP.
- Ampliação e alternativas · evitar repetir todo o workflow ou adotar espelho externo. Se a indisponibilidade persistir, manter falha visível.
- Síntese e meta-pensamento · PROV-003. Sucesso mensurável por reuso e falha limitada, sem suprimir testes. Preservar #136 e Drafts #146 e #148. Sem merge. Intervalos e implementação são escolhas técnicas propostas por Codex para revisão por Wemerson.

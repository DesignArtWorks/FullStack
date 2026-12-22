# Ledger #149

T001 · FR-01 · Cache local e isolamento.

T002 · FR-02 · Tentativas limitadas.

T003 · FR-03 · Validar workflow e documentar riscos.

## Validação de 22/12/2026 · 24e25071771ce972e356ea6834b2135b6a4bc7a2

- T001 / SC-01 PASS local. Dois testes de escopo e invalidação em cache.test.mjs. A action executada sem serviço de cache indicou miss e permitiu continuar. SDK 6.2.0 com lockfile, npm ci --ignore-scripts, npm audit sem alertas e Trivy sem HIGH/CRITICAL para o lockfile. A avaliação inicial de 6.3.0 reportou três alertas moderados via minimatch. Não foi usado --force.
- T001 / T003. Reexecução dos comandos extraídos do YAML em diretórios independentes. Com HOME vazio e Docker Maven 3.9/Java 25, 709 linhas de download do Central e 123 testes em 74 s. Após retirar target, com o mesmo repositório Maven local, zero linhas de download do Central e 123 testes em 9,521 s. Medição local única. Ainda falta comprovar transporte do cache no GitHub.
- T002 / SC-02 PASS. O caso Maven Wagon com status 429 falhou antes do ajuste do padrão e passou depois. Sete testes Python com saídas sintéticas e relógio simulado cobrem 429, Wrapper, esgotamento, erro permanente e sucesso. Não provocamos limite real no Central.
- T003 / SC-03 PASS nos controles de CI. actionlint 1.7.12, bash -n nos comandos, sintaxe Node e git diff --check aprovados. Oito jobs, triggers, permissões e Required Gate preservados. Perfil integration com Java 25, 206 testes incluindo 83 de integração, zero erros, falhas ou skips. Oito testes do verificador de relatórios e 20 suítes XML de integração aprovados.
- SCA BLOCKED. Geração CycloneDX aprovada. Trivy 0.74.0 no SBOM da base 80a0d4c retornou 1 por CVE-2026-118028, Tomcat 11.0.25. Correção separada no [PR #148](https://github.com/DesignArtWorks/FullStack/pull/148). Sem exceção, merge ou mudança de POM.
- H2 PENDING. Revisão humana, publicação e CI remota pendentes. Em eventual PR, verificar cache vazio e restauração no mesmo escopo. Não fechar a issue nesta fase.

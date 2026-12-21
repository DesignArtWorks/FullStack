# 🚀 Getting started with Strapi

Strapi comes with a full featured [Command Line Interface](https://docs.strapi.io/dev-docs/cli) (CLI) which lets you scaffold and manage your project in seconds.

### Instalação do CMS com Node 22

Use `npm ci` com os scripts de instalação habilitados. O Strapi 5.67.0 carrega
`koa-session@7.0.2`, que ainda usa a API do Zod 3. O `postinstall` verifica a versão
e o SHA-256 da fonte distribuída, adapta as dez assinaturas para Zod 4.6.7 em memória
e gera a entrada CommonJS, ESM e os tipos dentro de `node_modules`. O TypeScript
também é necessário na instalação de produção. Não reutilize um volume de
dependências anterior sem reinstalar.

Se a verificação falhar, revise a versão e a API do fornecedor antes de atualizar
o patch. Quando o Strapi adotar uma versão compatível, remova o instalador e as
cópias nos Dockerfiles, reavalie o override de Zod e execute novamente
`npm ci`, `npm run test:security`, o build, a integração em banco descartável e o SCA.
Veja [FR-005](../../specs/137-strapi-dependencies/spec.md).

### `develop`

Start your Strapi application with autoReload enabled. [Learn more](https://docs.strapi.io/dev-docs/cli#strapi-develop)

```
npm run develop
# or
yarn develop
```

### `start`

Start your Strapi application with autoReload disabled. [Learn more](https://docs.strapi.io/dev-docs/cli#strapi-start)

```
npm run start
# or
yarn start
```

### `build`

Build your admin panel. [Learn more](https://docs.strapi.io/dev-docs/cli#strapi-build)

```
npm run build
# or
yarn build
```

## ⚙️ Deployment

Strapi gives you many possible deployment options for your project including [Strapi Cloud](https://cloud.strapi.io). Browse the [deployment section of the documentation](https://docs.strapi.io/dev-docs/deployment) to find the best solution for your use case.

```
yarn strapi deploy
```

## 📚 Learn more

- [Resource center](https://strapi.io/resource-center) - Strapi resource center.
- [Strapi documentation](https://docs.strapi.io) - Official Strapi documentation.
- [Strapi tutorials](https://strapi.io/tutorials) - List of tutorials made by the core team and the community.
- [Strapi blog](https://strapi.io/blog) - Official Strapi blog containing articles made by the Strapi team and the community.
- [Changelog](https://strapi.io/changelog) - Find out about the Strapi product updates, new features and general improvements.

Feel free to check out the [Strapi GitHub repository](https://github.com/strapi/strapi). Your feedback and contributions are welcome!

## ✨ Community

- [Discord](https://discord.strapi.io) - Come chat with the Strapi community including the core team.
- [Forum](https://forum.strapi.io/) - Place to discuss, ask questions and find answers, show your Strapi project and get feedback or just talk with other Community members.
- [Awesome Strapi](https://github.com/strapi/awesome-strapi) - A curated list of awesome things related to Strapi.

---

<sub>🤫 Psst! [Strapi is hiring](https://strapi.io/careers).</sub>

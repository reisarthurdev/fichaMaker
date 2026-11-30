# fichamaker

App Android de fichas de personagem de D&D 5e, 100% offline, em Material You (cores do papel de parede no Android 12+).

**Baixar:** [último release](https://github.com/reisarthurdev/fichaMaker/releases/latest)

## O que tem

- Explicação curta embaixo de cada campo, classe, subclasse, característica e regra de magia.
- Lista de fichas com foto, raça, classe, nível, PV e CA. Botão + cria uma ficha nova.
- Ficha em abas: **Básico**, **Atributos**, **Combate**, **Inventário**, **Magias**, **História**.
- Foto de perfil pelo seletor de fotos do Android (sem permissão de armazenamento, sem internet).
- 13 classes oficiais (as 12 do Livro do Jogador + Artífice) com todas as subclasses oficiais, 14 raças/sub-raças e 14 antecedentes, com:
  - testes de resistência, perícias de classe, dado de vida e PV médio automáticos;
  - array padrão / rolagem 4d6 distribuídos pela prioridade de atributos da classe;
  - características por nível e recursos (fúrias, ki, ataque furtivo, pontos de feitiçaria...);
  - espaços de magia (completo, meio-conjurador e pacto), CD e bônus de ataque mágico;
  - equipamento inicial de cada classe.
- Catálogo do SRD com armas, armaduras, equipamento, ferramentas e pacotes. CA e ataques
  são calculados a partir do que está equipado.

## Como os dados são salvos

Cada ficha é um JSON em `files/characters/` e as fotos ficam em `files/photos/`, dentro do armazenamento privado do app.

## Build

O workflow `.github/workflows/build.yml` compila a cada push na `main` e publica o APK num release `v1.0.<n>`.

Assinatura: por padrão usa `app/ci-debug.keystore` (credenciais públicas de debug), para que todo APK
instale por cima do anterior. Para assinar com chave própria, crie os secrets `KEYSTORE_BASE64`,
`KEYSTORE_PASSWORD`, `KEY_ALIAS` e `KEY_PASSWORD` (trocar de chave exige desinstalar o app uma vez).

Conteúdo de regras baseado no System Reference Document 5.1 (CC-BY-4.0, Wizards of the Coast).

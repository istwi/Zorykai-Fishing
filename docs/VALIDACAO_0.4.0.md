# Validação da beta 0.4.0-beta.1

O JAR foi compilado para Fabric 1.21.1, Java 21 e Cobblemon 1.8.3.

## Resultados automatizados

- 31 testes JUnit: 31 aprovados, 0 falhas.
- Runtime Fabric isolado: 140/140 verificações aprovadas.
- Runtime Fabric integrado com Multiworld 1.13.1, Guard, Trainers, Zorykai Menus e Impactor: 161/161 aprovadas.
- Queda e reinício: 7/7 verificações aprovadas.

Os testes cobrem, entre outros pontos: pools com soma 100%, 115 espécies, fallback Tier 1, categorias por espécie, alvo dinâmico de progresso, migração sem apagar valores personalizados, proteção do perímetro e recuperação após reinício. Os relatórios e logs finais estão em `docs/tests/040-*`.

## Limites da evidência

Os testes foram executados em runtimes automatizados, não no servidor de produção. Não houve validação visual com um cliente humano nas seis construções reais. Antes de liberar, marque as coordenadas reais, teste a profundidade dos lagos, percorra suas bordas e realize capturas de cada tier com uma cópia do modpack do servidor.

Avisos de modo offline, Yggdrasil indisponível, perfil artificial e “No data fixer” do Cobblemon pertencem ao ambiente isolado e não foram contados como aprovação funcional.

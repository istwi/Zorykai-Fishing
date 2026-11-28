# Fishing 0.4.0-beta.1 — seis áreas e dificuldade por peixe

## O que mudou

- 115 espécies foram distribuídas em seis pools: 19/19/19/19/19/20. Cada pool soma 100%.
- As áreas seguem a ordem: Lago Florestal, Lago das Cerejeiras, Lago Tropical, Pântano Antigo, Lago Glacial e Caverna Cristalina.
- Água dentro do perímetro total que não pertença a uma área especial usa o Tier 1.
- Pokémon naturais do Cobblemon são bloqueados em todo o perímetro; encontros pescados continuam permitidos.
- As partículas de contorno foram removidas. O aviso de entrada e o sino permanecem configuráveis.
- Espécie, raridade e tamanho são sorteados antes da luta, sem trocar silenciosamente o peixe no final.
- Peso, tamanho, raridade e tier alteram tensão segura, progresso necessário, duração das puxadas e perda de progresso.
- Folga excessiva também reduz progresso. Peixes maiores podem “nadar” e recuperar distância.
- Wailord, Dondozo, Gyarados, Milotic e Lapras exigem pelo menos seis blocos consecutivos de água abaixo da boia.

## Configuração das seis áreas

Depois de demarcar e salvar cada área, use:

```
/pescaadmin area tier <id> <1-6>
/pescaadmin area validar <id>
/pescaadmin validar
/pescaadmin reload
```

O comando preserva limites, nome e requisitos da área e substitui seu pool pelo tier escolhido. Os arquivos de exemplo em `examples/areas-v2/` têm coordenadas ilustrativas; não os copie como coordenadas reais.

## Arquivos novos

- `area-balance.json`: pools, chances e perfis de tamanho dos seis tiers.
- `species-balance.json`: tamanho relativo mínimo/máximo, altura de referência e peso de cada espécie.
- `minigame.json`: fórmulas e limites da dificuldade dinâmica.

Na primeira inicialização, chaves ausentes são adicionadas recursivamente. Valores já personalizados são preservados. JSON inválido ou schema desconhecido continua sendo recusado.

## Atualização segura

Pare o servidor, faça backup de `config/zorykai-fishing/` e do banco em `<mundo>/data/zorykai-fishing/`, remova o JAR anterior e instale somente o JAR principal 0.4.0-beta.1. Inicie, confira os arquivos migrados, aplique os tiers e execute a validação antes de liberar aos jogadores.

Nenhuma coordenada foi aplicada ao servidor de produção. A posição exata das seis seleções precisa ser marcada dentro do jogo.

# Fishing 0.4.4-beta.1 — rastro de água removido

O Cobblemon 1.8.3 possui uma rotina própria de pesca dentro de `PokeRodFishingBobberEntity`, separada da rotina vanilla. Ela era responsável pelo rastro de água que se aproximava da isca.

A 0.4.4 cancela essa rotina somente quando a boia pertence a uma sessão do `/pesca`. Permanecem ativos a linha, o modelo da vara, o som de lançamento, o splash azul/vermelho e o minigame de tensão/progresso. Varas usadas normalmente fora do `/pesca` não são alteradas.

Validação automatizada: 31/31 testes JUnit e 144/144 verificações no runtime Fabric, incluindo chamada direta da rotina de rastro do Cobblemon sem alterar os contadores internos da boia controlada.

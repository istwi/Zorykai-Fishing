# Fishing 0.4.3-beta.1 — sem fisgada vanilla conflitante

O estado visual nativo de peixe fisgado foi removido das linhas controladas pelo `/pesca`, pois o efeito do Cobblemon podia parecer uma fisgada normal e competir com o minigame.

Antes do splash azul oficial do Fishing, o botão direito não recolhe mais a boia nem reinicia o progresso. Ele apenas mostra a orientação para aguardar. Para cancelar ou recolher de propósito em qualquer etapa, use `Shift + botão direito`.

O lançamento, o modelo da vara, a linha, o som, o splash azul/vermelho e o sistema de tensão/progresso continuam ativos. A lógica vanilla de loot permanece cancelada.

Validação automatizada: 31/31 testes JUnit e 143/143 verificações no runtime Fabric, incluindo clique antecipado sem remoção da boia.

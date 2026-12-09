# Zorykai Fishing 0.6.6-beta.1

A oficina não oferece mais iscas. Em **Aprimorar Vara**, a melhoria permanente **Fisgada rápida** tem cinco níveis por vara equipada. Cada compra aumenta somente a vara selecionada, custa o preço base multiplicado pelo próximo nível e consome XP na mesma proporção. O padrão é $10.000 e 250 XP no primeiro nível; administradores podem editar `upgrades.json`.

| Nível | Tempo aleatório até a fisgada |
| --- | --- |
| 0 | 25–45 segundos |
| 1 | 22–41 segundos |
| 2 | 19–37 segundos |
| 3 | 16–33 segundos |
| 4 | 13–29 segundos |
| 5 | 10–25 segundos |

Não há recarga entre lançamentos. O tempo é sorteado novamente quando a boia entra em água válida. O nível da melhoria da vara equipada determina o intervalo. A melhoria não altera a chance de espécies raras, tamanho, shiny nem XP.

O JAR acrescenta a melhoria a `config/zorykai-fishing/upgrades.json` existente sem substituir os preços personalizados e guarda uma cópia em `config/zorykai-fishing/backups/`. Instalações novas geram a melhoria automaticamente. O arquivo antigo `baits.json` e os estoques antigos do jogador são preservados como dados históricos, mas não participam mais da pesca. Compras novas de isca e o menu de iscas foram removidos. Transações antigas já iniciadas continuam recuperáveis.

Com o servidor desligado, remova o JAR anterior de `mods` e coloque somente `Zorykai-Fishing-0.6.6-beta.1.jar`. Inicie o servidor e abra `/pesca melhorias` → **Aprimorar Vara**.

# Zorykai Fishing 0.6.6-beta.3

Licenças e melhorias de vara agora exigem nível de pesca, sem consumir XP de pesca. O valor em dinheiro continua sendo cobrado. As licenças dos tiers 2 a 6 exigem níveis 10, 20, 30, 40 e 50. Cada melhoria de vara exige níveis 10, 20, 30, 40 e 50 para os cinco níveis.

Os preços padrão das licenças do Lago Glacial e da Caverna Cristalina passam a $500.000 e $900.000. Na primeira inicialização, os preços antigos de $700.000 e $1.500.000 são migrados; preços personalizados são preservados. Os arquivos anteriores ficam em `config/zorykai-fishing/backups/levels-before-0.6.6-beta.3-*.json`. Configurações antigas de XP (`xp` e `xpPrice`) permanecem no JSON como histórico, mas não são cobradas em compras novas. Transações antigas pendentes conservam seus termos originais.

Com o servidor desligado, remova versões anteriores do Fishing de `/home/minecraft/server/mods` e coloque apenas `Zorykai-Fishing-0.6.6-beta.3.jar`. Inicie e confira `/pesca melhorias` e `/pesca areas`.

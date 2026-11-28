# Fishing 0.4.1-beta.1 — linha, som e fisgada nativa

O `/pesca` agora chama o lançamento real do item de vara do Cobblemon e assume o controle da boia criada por ele. Isso corrige a linha visual deslocada sem trocar a aparência das varas.

Também foram adicionados:

- som garantido para o próprio pescador ao lançar;
- som ao recolher antes da fisgada;
- estado sincronizado `caught fish` por seis ticks quando o peixe fisga;
- mergulho/puxada visual nativa da boia, junto do splash e das partículas existentes.

A lógica vanilla que sorteia peixe ou item permanece cancelada para as boias do mod. Portanto, a animação não duplica encontros, loot ou recompensas.

Validação automatizada: 31 testes JUnit e 143/143 verificações em runtime Fabric isolado. Isso confirma os pacotes e estados do servidor; a aparência final ainda precisa ser conferida com um cliente real no modpack do servidor.

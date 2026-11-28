# Fishing 0.4.5-beta.1

Baixe o JAR principal para atualizar o servidor. O pacote completo contém também configurações, código e documentação. Preserve o banco e seus JSONs antes da troca.

A versão inclui seis pools prontos, dificuldade por peso/tamanho, Tier 1 nas águas livres dentro do perímetro, bloqueio de spawns naturais na construção e remoção das partículas de contorno. Veja [mudanças e configuração](../docs/ATUALIZACAO_0.4.0.md) e [resultados dos testes](../docs/VALIDACAO_0.4.0.md).

A 0.4.1 corrige a linha deslocada no `/pesca`, adiciona som de lançamento/recolhimento e usa a puxada nativa da boia na fisgada. Veja [detalhes da correção](../docs/CORRECAO_0.4.1.md).

A 0.4.2 preserva a posição e a velocidade oficial da boia durante essa animação, evitando que a linha suma e o progresso reinicie.

A 0.4.3 remove o efeito nativo conflitante. Cliques antes do splash azul são ignorados; `Shift + botão direito` recolhe manualmente.

A 0.4.4 remove o rastro de água próprio do Cobblemon somente nas boias do `/pesca`.

A 0.4.5 faz a barra de progresso crescer visualmente de 10 até 20 partes conforme a dificuldade do peixe.

Não copie as coordenadas dos exemplos diretamente para produção: marque cada área no jogo e aplique seu tier com `/pescaadmin area tier <id> <1-6>`.

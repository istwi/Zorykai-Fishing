# Fishing 0.4.2-beta.1 — estabilidade da linha

A animação `caught fish` do Minecraft/Cobblemon aplica um impulso vertical ao receber o estado sincronizado. Na 0.4.1 esse impulso também atingia a boia oficial do servidor. Ao sair momentaneamente do bloco de água, a proteção do Fishing encerrava a linha e o progresso era perdido.

A 0.4.2 preserva a velocidade oficial antes de sincronizar a animação. O cliente ainda vê a puxada da fisgada, mas o servidor mantém a boia na água e conserva tensão e progresso.

Validação automatizada: 31/31 testes JUnit e 143/143 verificações no runtime Fabric. A nova verificação confirma que a flag nativa é sincronizada sem alterar a velocidade oficial da boia. Ainda é necessária confirmação visual no cliente real.

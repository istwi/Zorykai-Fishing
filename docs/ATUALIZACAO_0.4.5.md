# Fishing 0.4.5-beta.1 — barra de progresso dinâmica

A barra de progresso agora cresce visualmente junto do objetivo calculado para o peixe. A barra de tensão permanece com 10 partes.

Com a configuração padrão:

- objetivo 100: 10 partes;
- objetivo 130: 13 partes;
- objetivo 160: 16 partes;
- objetivo 200 ou superior: máximo de 20 partes.

As opções ficam em `minigame.json`:

```json
"progressBarMinimumSegments": 10,
"progressBarMaximumSegments": 20,
"progressBarPointsPerSegment": 10
```

Arquivos antigos recebem essas chaves automaticamente sem perder valores personalizados. Validação automatizada: 31/31 testes JUnit e 144/144 verificações no runtime Fabric.

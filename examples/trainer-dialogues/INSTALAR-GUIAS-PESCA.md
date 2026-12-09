# Dois guias da pesca

Copie `guia_pesca.json` e `guia_armazem_pesca.json` para `/home/minecraft/server/config/shirokai_trainers/dialogues/`. Não coloque este ZIP nem os JSONs na pasta `mods`.

No jogo, com permissão de administrador, fique no ponto onde Marina deve aparecer e execute:

```text
/traineradmin npc create-command marina_guia
/traineradmin npc name marina_guia &b&l✦ Marina, Guia dos Lagos
```

Vá até o ponto onde Bento deve aparecer e execute:

```text
/traineradmin npc create-command bento_armazem
/traineradmin npc name bento_armazem &6&l✦ Bento, Guardião do Armazém
```

Depois de copiar os dois JSONs para a pasta `dialogues`, execute no jogo:

```text
/traineradmin npc dialogue-reload
/traineradmin npc dialogue marina_guia guia_pesca
/traineradmin npc dialogue bento_armazem guia_armazem_pesca
```

Teste clicando nos dois NPCs. Se os NPCs forem colocados dentro da área protegida de pesca, acrescente `marina_guia` e `bento_armazem` a `allowedNpcIds` em `/home/minecraft/server/config/zorykai-fishing/npc.json` e execute `/pescaadmin reload`.

O botão do Bento abre `pesca abrir venda`, concedendo acesso temporário ao armazém. O menu precisa estar disponível no Fishing instalado.

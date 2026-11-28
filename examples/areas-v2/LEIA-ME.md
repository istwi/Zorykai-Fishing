# Modelos das seis áreas

Os arquivos desta pasta contêm os pools completos da versão 0.4.0. As coordenadas são apenas exemplos e **não devem ser copiadas para produção**.

A forma recomendada é demarcar cada lago no jogo e aplicar seu tier:

```text
/pescaadmin area criar <id>
/pescaadmin area pos1 <id>
/pescaadmin area pos2 <id>
/pescaadmin area salvar <id>
/pescaadmin area tier <id> <1-6>
```

Ordem definida:

1. Print 2 — Lago Florestal
2. Print 4 — Lago das Cerejeiras
3. Print 1 — Lago Tropical
4. Print 3 — Pântano Antigo
5. Print 5 — Lago Glacial
6. Print 6 — Caverna Cristalina

O comando `tier` preserva as coordenadas e troca a tabela de Pokémon pela tabela configurada em `area-balance.json`.

Fora dos lagos cadastrados, mas ainda dentro do perímetro de `mapa.json`, a pesca usa automaticamente o Tier 1. Fora de `mapa.json`, o sistema exclusivo de pesca continua indisponível.

Os modelos JSON possuem um campo `_instruction` apenas para documentação. Remova-o se decidir instalar um modelo manualmente.

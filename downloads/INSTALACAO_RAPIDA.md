# Instalação rápida

1. Coloque **somente** o JAR principal em `mods/` de uma cópia do servidor (MC1.21.1, Java21, Fabric e Cobblemon1.8.3).
2. Inicie para gerar a pasta `config/zorykai-fishing/`.
3. Crie/carregue a dimensão de pesca no Multiworld, manualmente. Exemplo: `/mw create pesca NORMAL`, depois `/mw tp pesca`.
4. Construa o local, selecione o volume inteiro com `/pescaadmin mapa pos1` e `pos2`, marque `mapa entrada` em chão seguro e use `mapa salvar`.
5. Para cada lago: `area criar <id>`, `area pos1 <id>`, `area pos2 <id>`, `area salvar <id>`.
6. Aplique o pool pronto com `/pescaadmin area tier <id> <1-6>`, depois use `/pescaadmin validar` e `/pescaadmin reload`.
7. Configure permissões VIP e confira as permissões/interações/entrada/saída no Guard. O Fishing não abre regiões protegidas.
8. Use `/pesca entrar`, pesque e teste `/pesca sair` antes de liberar aos jogadores.

O ZIP de configurações não contém mapa ativo nem lago instalado. Não substitua JSONs personalizados sem comparar. Exemplos de NPC/menu são optativos e precisam ser instalados nas pastas correspondentes; veja README.md.

Para o servidor real, ainda valide com seu cliente, autenticador, dimensão construída e modpack. Os JARs de teste `checks` criam dados artificiais e encerram o runtime: não devem ir para produção.

Atualizando da beta anterior: troque somente o JAR, preserve banco e JSONs; veja `ATUALIZACAO_0.2.1.md`. A recarga começa em 10s e as melhorias ficam em `/pesca recarga`.

Na 0.2.2, o novo `minigame.json` é gerado automaticamente. Veja `ATUALIZACAO_0.2.2.md` para perdas de progresso e tolerâncias.

Na 0.2.3, `area-feedback.json` controla aviso/sino e indicação da borda na água. Consulte `ATUALIZACAO_0.2.3.md`; não amplie os limites do lago para desenhar partículas.

Na 0.2.4, o bloco `display` no JSON da área configura texto, cores e duração. Recolha a vara antes da fisgada clicando novamente ou cancele com Shift + clique direito. Veja `ATUALIZACAO_0.2.4.md`.

A 0.3.0 preserva os IDs das varas, upgrades e dados, adicionando modelos nativos e captura animada. Veja `ATUALIZACAO_0.3.0.md`; troque o JAR com o servidor parado.

A 0.4.0 adiciona os seis pools, dificuldade por peso/tamanho e Tier 1 nas águas livres dentro do mapa. Veja `ATUALIZACAO_0.4.0.md`. Os exemplos não possuem coordenadas reais do seu servidor.

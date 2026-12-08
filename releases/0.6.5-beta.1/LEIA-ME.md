# Zorykai Fishing 0.6.5-beta.1

Este pacote contém o JAR instalável, o código-fonte, os novos padrões de configuração e a descrição das mudanças. A base é a `main` 0.6.4-beta.3, o JAR mais recente entre as três branches conferidas.

## Instalação

1. Pare o servidor. Guarde uma cópia do JAR antigo e da pasta `config/zorykai-fishing`.
2. Coloque somente `Zorykai-Fishing-0.6.5-beta.1.jar` na pasta `mods`, retirando a versão antiga. O arquivo `-sources.jar` serve apenas para consulta e não deve ir em `mods`.
3. Inicie o servidor. O JAR cria os novos padrões de pools, preços e iscas. Se já existirem pools iguais aos antigos, o mod migra esses pools e guarda cópias em `config/zorykai-fishing/backups`. Configurações personalizadas de pools são preservadas.
4. As seis áreas físicas serão demarcadas depois. Use os comandos de mapa e área já existentes do mod e atribua o tier com `/pescaadmin area tier <id> <1..6>`. Água dentro do mapa e fora de uma área cadastrada usa Tier 1.

Na oficina interna, `/pesca melhorias` abre a página de iscas, e `/pesca iscas` vai diretamente a ela. A isca rápida é consumida ao iniciar uma pescaria válida na água. O tempo até a fisgada é sorteado a cada lançamento: 25 a 45 segundos com isca comum e 10 a 25 segundos com isca rápida. Não há recarga entre lançamentos.

As chances somam 80% comuns, 18% incomuns, 1,8% raros e 0,2% especiais por tier. Os valores do TXT são limites máximos por captura, inclusive shiny; tamanho menor rende menos. O mod calcula centavos, mas o pagamento final usa a precisão real da moeda `impactor:dollars`, que precisa ser conferida no servidor.

O JAR depende dos mods já exigidos pelo Fishing, incluindo Cobblemon e Impactor para compras e vendas. Os testes locais passaram, mas o comportamento com a moeda, os addons e as áreas demarcadas ainda requer verificação no servidor real.

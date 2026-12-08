# Rebalanceamento da pesca 0.6.5-beta.1

Base de código: `main` 0.6.4-beta.3, o JAR mais recente entre as três branches consultadas.

Ao iniciar, o JAR cria `config/zorykai-fishing/area-balance.json`, `species-balance.json`, `prices.json`, `capture.json` e `baits.json` se não existirem. Cada um dos seis pools mantém as espécies da versão anterior e recebe as probabilidades novas. As categorias somam 80% comuns, 18% incomuns, 1,8% raros e 0,2% especiais em cada tier. Os limites de venda do TXT foram incluídos para as 115 espécies. O limite informado é o valor máximo por captura, inclusive para shiny. O preço da captura pode ser menor conforme o tamanho. Os valores monetários das capturas usam dois centavos internamente; o depósito final continua sujeito à precisão configurada para `impactor:dollars` no servidor.

O tempo até a fisgada é sorteado em cada lançamento: 25 a 45 segundos com isca comum e 10 a 25 segundos com isca rápida. Não há recarga entre lançamentos. A isca rápida é comprada na oficina por $338 o lote de 10 usos e é consumida ao começar uma pescaria válida na água. As outras iscas da configuração também podem ser compradas e selecionadas no menu. Raras, gigantes, especializadas, brilhantes e de evento usam seus multiplicadores de encontro, tamanho, shiny ou XP já previstos na configuração.

A oficina interna tem uma nova página de iscas, acessível por `/pesca melhorias` ou `/pesca iscas`. A compra exige o Impactor e usa o fluxo de transações persistente do mod. Os preços dos consumíveis presentes na tabela do TXT foram aplicados às iscas geradas por padrão; valores personalizados existentes são preservados. Pools existentes iguais ao antigo padrão são migrados automaticamente com cópia de segurança. Pools personalizados são preservados.

As seis áreas físicas precisam ser demarcadas no servidor, pois o repositório não contém as coordenadas do seu mapa. Depois de marcar o mapa e cada área, atribua os tiers com `/pescaadmin area tier <id> <1..6>`. A água livre dentro do mapa usa o Tier 1. O JAR não altera NPCs nem rotas.

Validação local: `test` e `remapJar` concluídos. Os testes incluem as seis tabelas, os limites por espécie, o intervalo de fisgada e a migração de pools. Não foi possível executar uma captura real com a configuração e a moeda do servidor de produção neste ambiente.

# Relatório do Projeto de SD

## 1. Nível de Dificuldade

**Escolha:** "I am Death Incarnate"


## 2. Entregas Realizadas e Limitações

| Entrega | Estado |
|---------|--------|
| A1. Cliente-servidor sem front-end | ✅ Sem limitações |
| A2. Cliente -> front-end -> servidor | ✅ Sem limitações |
| B1. Read e Put com servidores replicados | ✅ Sem limitações |
| B2. Take | ✅ Sem limitações |
| C1. Take com expressões regulares | ✅ Sem limitações |
| C2. Otimizações de desempenho do algoritmo Xu-Liskov | ✅ Sem limitações |


## 3. Questões Específicas

### B2. Take

#### B2.i. Suporte a Operações Concorrentes
- A nossa implementação permite que uma operação `take` seja executada se, e só se, houver um tuplo (guardado no espaço de tuplos partilhado) que corresponda ao tuplo pedido e tiver o `lock` relativo a esse tuplo.  
  Para isto, implementámos o conceito de secção crítica (para cada tuplo existente no espaço de tuplos partilhado) e utilizámos um mapa que, para cada tuplo, associa a respetiva fila (contendo os IDs de todos os pedidos `take` ativos para esse tuplo). Para entrar na secção crítica, um pedido `take` tem de ser o primeiro da fila.  
  Apesar da implementação descrita garantir que dois pedidos de `take` distintos não acedem ao mesmo tuplo em simultâneo, implementámos um `lock` por cada tuplo de forma a evitar que outras operações possam aceder ao tuplo ao mesmo tempo.
- Esta lógica é implementada no ficheiro `Server/src/main/java/pt/ulisboa/tecnico/tuplespaces/server/domain/ServerState.java` (da tag `SD_Entrega2`) com recurso às seguintes estruturas e funções:
  - `tupleSpaceLocks` contém um `lock` para cada tuplo existente no espaço partilhado;
  - `queue` é a estrutura que associa um tuplo à respetiva fila (para controlar todos os pedidos de `take` ativos para esse tuplo). `queueLocks` é um mapa que associa cada tuplo ao `lock` da respetiva fila, garantindo que esta não é acedida ao mesmo tempo por dois pedidos `take` distintos.
  - `enterCriticalSection` é a função que implementa a lógica de entrada na secção crítica (com auxílio da fila mencionada).
  - `take` é a função executada após um pedido `take` entrar na secção crítica. Esta remove o tuplo escolhido do espaço de tuplos partilhado.
  - `exitCriticalSection` é a função que retira um pedido `take` da fila, notificando todos os pedidos `take` que estejam à espera para aceder ao mesmo tuplo.

### C1. Take com Expressões Regulares

#### C1.i. Alteração do Funcionamento do Take
- Com a possibilidade da existência de pedidos `take` com expressões regulares, a implementação descrita acima deixa de garantir um paralelismo (quando o espaço de tuplos coberto por dois pedidos se interseta).
- Para garantir um paralelismo total, a nossa nova implementação permite que uma operação `take` seja executada se, e só se, houver um tuplo (guardado no espaço de tuplos partilhado) que corresponda à sua expressão e não corresponda à expressão de nenhum outro `take` (pedido antes deste).  
  Para isto, utilizamos uma fila (contendo todos os pedidos de `take` ativos). Para entrar na secção crítica, um pedido `take` certifica-se, através da fila, que verfica as condições descritas acima.  
  Apesar da implementação descrita garantir que dois pedidos de `take` distintos não acedem ao mesmo tuplo em simultâneo, implementámos um `lock` por cada tuplo de forma a evitar que outras operações possam aceder ao tuplo ao mesmo tempo.
- Esta lógica é implementada no ficheiro `Server/src/main/java/pt/ulisboa/tecnico/tuplespaces/server/domain/ServerState.java` (da tag `SD_Entrega3`) com recurso às seguintes estruturas e funções:
  - `tupleSpaceLocks` contém um `lock` para cada tuplo existente no espaço partilhado;
  - `queue` é a fila para controlar todos os pedidos de `take` ativos e `queueLock` é um `lock` geral para garantir que esta fila não é acedida ao mesmo tempo por dois pedidos `take`.
  - `enterCriticalSection` é a função que implementa a lógica de entrada na secção crítica (com auxílio da fila mencionada).
  - `take` é a função executada após um pedido `take` entrar na secção crítica. Esta remove o tuplo escolhido do espaço de tuplos partilhado.
  - `exitCriticalSection` é a função que retira um pedido `take` da fila, notificando todos os pedidos `take` que estejam à espera.

### C2. Otimizações do Algoritmo Xu-Liskov
Foram realizadas três grandes otimizações para melhorar o desempenho do algoritmo Xu-Liskov: a redução do número de mensagens trocadas, a execução ordenada dos comandos de um cliente com concorrência entre `reads`, e a diminuição do tempo de espera para o cliente nos comandos `take` e `put`.
- Redução do número de mensagens trocadas: Removemos as mensagens de saída da secção crítica. Agora, em vez de enviar um pedido separado para sair da secção crítica, a saída ocorre automaticamente assim que um `take` termina a sua execução. Isso reduz a latência e melhora o desempenho geral do sistema.  
- Execução ordenada dos comandos com concorrência entre `reads`: Cada comando de um cliente só pode iniciar após o anterior ter terminado. No entanto, `reads` consecutivos podem ser executados em paralelo, pois não violam a linearizabilidade. Isso melhora o desempenho sem comprometer a consistência.  
- Diminuição do tempo de espera do cliente nos comandos `take` e `put`: Em vez de esperar que a execução termine, o servidor confirma imediatamente ao cliente que o comando foi recebido com sucesso, continuando a sua execução em segundo plano. Dessa forma, o cliente pode prosseguir sem aguardar a finalização completa do comando.  

A implementação destas otimizações está dividida nos seguintes ficheiros e funções principais:  
- `/home/crispantea/SD/projeto/A52-Tuplespaces-2025/Front-End/src/main/java/pt/ulisboa/tecnico/tuplespaces/frontend/grpc/FrontEndService.java`:  
  - `updateClientSequenceNumber` – Atualiza e retorna o número de sequência do comando, garantindo a correta ordenação dos pedidos.  
- `/home/crispantea/SD/projeto/A52-Tuplespaces-2025/Server/src/main/java/pt/ulisboa/tecnico/tuplespaces/server/domain/ServerService.java`:  
  - `waitForClientSequence` – Contém a lógica de bloqueio para comandos fora de ordem e gere a execução concorrente dos `reads`.  
  - `exitFunction` – Notifica que um comando terminou, permitindo que o próximo na ordem possa ser executado.  
- `/home/crispantea/SD/projeto/A52-Tuplespaces-2025/Server/src/main/java/pt/ulisboa/tecnico/tuplespaces/server/ServerServiceImpl.java`:  
  - Implementa a lógica de saída automática da secção crítica após um `take`, eliminando mensagens desnecessárias.  
- `/home/crispantea/SD/projeto/A52-Tuplespaces-2025/Front-End/src/main/java/pt/ulisboa/tecnico/tuplespaces/frontend/FrontEndServiceImpl.java`
  - Modifica `take` e `put` para enviar a confirmação ao cliente antes da execução completa, reduzindo o tempo de espera percebido.

#### C2.ii. Mitigação de Problemas
- Explicação das possíveis falhas introduzidas pelas otimizações.
- Medidas adotadas para mitigar esses problemas.


## 4. Testes Incluídos

Os testes estão localizados na pasta `testes-finais` e cobrem os seguintes aspectos:

| Teste | Objetivo | Comportamento Esperado |
|-------|---------|----------------------|
| Teste 1 | Descrição | Explicação do resultado esperado |
| Teste 2 | Descrição | Explicação do resultado esperado |


## 5. Outras Notas e Comentários



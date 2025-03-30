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
- No Front-End, a modificação dos comandos `take` e `put` para melhorar o ponto de vista do cliente, pode trazer problemas de inconsistência se a ordem com que as operações forem executadas não for mantida. Para eliminar este problema, é implementado (para cada cliente) um contador com a ordem real dos comandos executados (explicado acima), impedindo que haja inconsistências.
- Ao eliminar as mensagens trocadas para um pedido `take` sair da secção crítica, esta função é chamada após a operação de `take` ser realizada. Como haverá sempre um servidor que não faz parte do voter set (ou seja, não tem a responsabilidade de tirar o pedido da secção crítica), é feita uma verificação, em cada servidor.


## 4. Testes Incluídos

Os testes estão localizados na pasta `testes-finais` e cobrem os seguintes aspectos:

### **Teste 1**

**Objetivo:**
Este teste demonstra o funcionamento da nossa implementação do take quando há competição entre pedidos que utilizam expressões regulares. O objetivo é verificar se os takes são ordenados corretamente e se apenas o primeiro na fila correspondente ao tuplo inserido é desbloqueado.

**Comportamento Esperado:**  
1. O primeiro `take <.*?>` de **Cliente 1** fica bloqueado, seguido pelo `take <a>` de **Cliente 2**, que também fica bloqueado.  
2. Quando **Cliente 3** faz `put <a>`, o `take <.*?>` do **Cliente 1** é desbloqueado, pois estava primeiro na fila. O `take <a>` do **Cliente 2** continua bloqueado.  
3. **Cliente 1** faz um novo `take <.*?>`, que fica bloqueado.  
4. **Cliente 3** faz outro `put <a>`, desbloqueando agora o `take <a>` do **Cliente 2**, que estava primeiro na fila após a saída do `take <.*?>`. O `take <.*?>` do **Cliente 1** continua bloqueado.  
5. Por fim, **Cliente 3** faz `put <b>`, desbloqueando o `take <.*?>` do **Cliente 1**.  

Com isso, garantimos que a ordem de desbloqueio respeita a ordem de chegada dos pedidos e que `takes` com expressões regulares não interferem com `takes` mais específicos já na fila.


### **Teste 2**  

**Objetivo:**  
Este teste demonstra o bloqueio de comandos que chegam fora de ordem.

**Comportamento Esperado:**  
1. **Cliente 2** faz um `put <a>`, adicionando um tuplo ao espaço partilhado.  
2. **Cliente 1** executa um `take <a>` com um atraso de 10 segundos em cada servidor, mantendo a operação bloqueada por algum tempo.  
3. **Cliente 1** tenta um `read <a>` imediatamente após o `take <a>`, mas o comando não é executado porque o `take <a>` ainda não foi finalizado.  
4. Após os 10 segundos, o `take <a>` termina, removendo o tuplo.  
5. O `read <a>` de **Cliente 1** pode então ser processado, mas fica bloqueado porque o tuplo já foi removido pelo `take <a>`.  

Esse teste assegura que os comandos são processados pela ordem correta e que operações pendentes bloqueiam comandos subsequentes do mesmo cliente.  


### **Teste 3**  

**Objetivo:**  
Este teste verifica a otimização que permite que leituras (`read`) consecutivas sejam executadas concorrentemente, sem bloqueio, desde que não haja uma operação diferente entre elas.  

**Comportamento Esperado:**  
1. **Cliente 2** faz um `put <a>`, inserindo um tuplo no espaço partilhado.  
2. **Cliente 1** executa um `read <a>` com um atraso de 10 segundos em cada servidor, mantendo a operação ativa por um tempo prolongado.  
3. **Cliente 1** executa um segundo `read <a>` imediatamente após o primeiro, que não fica bloqueado e pode ser executado concorrentemente com o primeiro `read`.  
4. Ambos os `reads` retornam o mesmo tuplo `<a>`, pois leituras não alteram o estado do espaço partilhado.  

Esse teste confirma que múltiplos `reads` consecutivos do mesmo cliente podem ser concorrentes, melhorando o desempenho sem violar a linearizabilidade.  

## 5. Outras Notas e Comentários

- A nossa solução garante um total paralelismo em operações `take` cujo espaço não se intersete. No entanto, ao tentar otimizar ao máximo o paralelismo em operações `take` que cubram espaço em comum, encontrámos uma limitação na implementação do algoritmo `Maekawa`.  
O exemplo seguinte mostra esta limitação:  

  - O espaço de tuplos partilhado contém, inicialmente, os tuplos `<a>` e `<a>`.
  - O cliente `1` dá o comando: `take <a> 5 5 5`.
  - De seguida, o cliente `2` dá o comando: `take <a>`.  

  Acontece que o cliente `2` só recebe resposta quando o cliente `1` terminar a operação e sair da secção crítica, mesmo que o segundo tuplo `<a>` esteja "livre".  
  Para resolver este problema, visto que só o Front-End pode decidir qual o tuplo a retirar (para o caso de operações `take` com expressões regulares), seria necessário que o Front-End enviasse, antes de entrar na secção crítica, uma mensagem a todos os servidores indicando qual o tuplo que iria tirar.  
  No entanto, esta solução vai em contra o propósito do algoritmo `Maekawa`, pelo que não considerámos pertinente implementá-la.



# ♟️ Chess: xadrez em Java com IAs de personalidades diferentes

> Um jogo de xadrez completo, escrito **do zero** em Java puro, sem frameworks e sem bibliotecas de xadrez.
> Humanos e inteligências artificiais com "personalidades" diferentes se enfrentam numa interface gráfica moderna.

![Java](https://img.shields.io/badge/Java-21%2B-orange?logo=openjdk)
![Maven](https://img.shields.io/badge/build-Maven-C71A36?logo=apachemaven)
![JUnit](https://img.shields.io/badge/testes-JUnit%205-25A162?logo=junit5)
![Swing](https://img.shields.io/badge/UI-Swing%20%2B%20FlatLaf-blue)
![Dependências](https://img.shields.io/badge/depend%C3%AAncias%20de%20xadrez-zero-success)

<!-- Coloque um print da janela em docs/tela.png e descomente a linha abaixo -->
<!-- ![Tela do jogo](docs/tela.png) -->

---

## 📑 Sumário

- [Propósito](#-propósito)
- [Funcionalidades](#-funcionalidades)
- [Como rodar](#-como-rodar)
- [Como jogar](#-como-jogar)
- [Arquitetura](#-arquitetura)
- [Como funciona o motor de regras](#-como-funciona-o-motor-de-regras)
- [Como a IA pensa](#-como-a-ia-pensa)
- [As personalidades](#-as-personalidades)
- [Concorrência: várias threads trabalhando juntas](#-concorrência-várias-threads-trabalhando-juntas)
- [PGN: o formato universal do xadrez](#-pgn-o-formato-universal-do-xadrez)
- [Testes](#-testes)
- [Onde o programa guarda as coisas](#-onde-o-programa-guarda-as-coisas)
- [O que eu aprendi](#-o-que-eu-aprendi)
- [Próximos passos](#-próximos-passos)

---

## 🎯 Propósito

Este projeto nasceu de uma pergunta simples:

> **"Dá pra fazer dois sistemas diferentes jogarem xadrez um contra o outro, rodando só no meu notebook, sem servidor nenhum?"**

Dá! E, no caminho, o projeto virou uma forma de **aprender programação de verdade**. O xadrez é um domínio perfeito pra isso, porque ele exige:

| Área | Onde aparece no projeto |
|---|---|
| **Modelagem de dados** | Representar tabuleiro, peças, lances e regras especiais sem ambiguidade |
| **Algoritmos** | Geração de lances, busca em árvore (minimax, alfa-beta), ordenação, hashing |
| **Testes automatizados** | O *perft*, que confere as regras contra números conhecidos mundialmente |
| **Orientação a objetos** | Interfaces, herança, polimorfismo e padrões de projeto |
| **Concorrência** | IA pensando, relógio correndo e tela respondendo, tudo ao mesmo tempo |
| **Interface gráfica** | Desenho do tabuleiro, animações, som sintetizado, temas |
| **Formatos de arquivo** | Ler e escrever PGN, o padrão mundial de partidas |

Tudo foi escrito **à mão**, passo a passo, pra entender cada decisão. Não há nenhuma biblioteca de xadrez: as regras, a IA, a notação e o PGN são código próprio.

---

## ✨ Funcionalidades

### Jogo
- ✅ **Todas as regras oficiais**: roque (curto e longo), *en passant*, promoção (com escolha da peça), xeque, xeque-mate, afogamento.
- ✅ **Todos os empates**: repetição tripla, regra dos 50 lances, material insuficiente e afogamento.
- ✅ **Humano × Humano**, **Humano × IA** e **IA × IA**.
- ✅ Botão **⇄** para trocar de cor, com o tabuleiro virando automaticamente pro lado do humano.
- ✅ **Desfazer lance** (Ctrl+Z), que volta até a sua vez, mesmo contra a IA.
- ✅ **Dica da IA**, com uma seta desenhada no tabuleiro.
- ✅ **Barra de avaliação**, no estilo do Lichess, mostrando quem está ganhando e anunciando mates (`#3`).

### Relógio
- ⏱️ Controles de tempo **bullet, blitz e rápido**: 1 min, 3+2, 5 min, 10 min e 15+10.
- ⏱️ **Incremento** por lance e **derrota por tempo**, inclusive com a regra da FIDE: se o adversário não tem material para dar mate, o resultado é empate.
- ⏸️ **Pausar** a partida (Ctrl+P): o relógio para e o tabuleiro fica escondido.
- 💾 **Guardar ao fechar**: feche a janela no meio do jogo e continue depois, com os mesmos jogadores, o mesmo nível e o mesmo tempo no relógio.

### Inteligência artificial
- 🧠 **4 personalidades**: Equilibrada, Agressiva, Defensiva e Aleatória.
- 🧠 **4 níveis**: Fácil, Médio, Difícil e **Mestre** (até 8 lances de profundidade, conforme o tempo).
- 🧠 Alfa-beta com **ordenação MVV-LVA**, **busca de quiescência**, **aprofundamento iterativo**, **tabela de transposição** com hash de Zobrist e **gerenciamento de tempo**.

### Partidas e análise
- 📄 **Salvar em PGN**, compatível com Lichess, Chess.com e qualquer programa de xadrez.
- 📄 **Abrir PGN** de qualquer origem: ignora comentários, variantes e anotações.
- 🔍 **Modo análise**: navegue lance a lance com ← →.
- ▶️ **Continuar daqui**: a partir de qualquer lance de um PGN, jogue contra a IA ("e se o Morphy tivesse jogado outra coisa?").

### Interface
- 🎨 Tema escuro moderno (**FlatLaf**).
- 🎬 **Animação** das peças deslizando, com *easing*, inclusive a torre no roque.
- 🔊 **Efeitos sonoros sintetizados matematicamente**, sem nenhum arquivo de áudio: lance, captura, roque, xeque e fim de jogo.
- 💡 Destaque do último lance, do rei em xeque e dos lances possíveis.
- ⚙️ **Preferências lembradas** entre execuções: jogadores, nível, relógio, velocidade e som.
- 🏆 **Placar** acumulado de vitórias, empates e derrotas.

---

## 🚀 Como rodar

### Requisitos
- **Java 21** ou mais novo ([Adoptium](https://adoptium.net/), por exemplo).
- **Maven** (ou só o IntelliJ IDEA, que já traz o Maven embutido).

### Pelo IntelliJ IDEA
1. Abra a pasta do projeto (o IntelliJ reconhece o `pom.xml` sozinho).
2. Abra `src/main/java/chess/ui/JanelaXadrez.java` e clique no ▶ ao lado do `main`.

> 💡 No Java 22 ou mais novo, o FlatLaf pode mostrar avisos de *"restricted method"*. Para sumirem, adicione esta opção de VM na configuração de execução: `--enable-native-access=ALL-UNNAMED`.

### Pela linha de comando

```bash
mvn package
```

```bash
java -jar target/chess-1.0.jar
```

O `mvn package` roda **todos os testes** e gera um único `.jar` com tudo dentro (um *fat jar*, feito pelo `maven-shade-plugin`). Esse arquivo roda em qualquer computador com Java 21+.

### Outros pontos de entrada

| Classe | O que faz |
|---|---|
| `chess.ui.JanelaXadrez` | **O jogo**, com interface gráfica |
| `chess.Main` | Uma partida IA × IA no terminal, com o tabuleiro em texto |
| `chess.Torneio` | Várias partidas entre duas IAs, alternando as cores, com placar no final |
| `chess.Comparacao` | Compara quantas posições o Minimax e o Alfa-Beta analisam |

---

## 🎮 Como jogar

1. Escolha quem joga de **brancas** e de **pretas**: Humano ou uma das IAs.
2. Escolha o **nível** e o **relógio**, e clique em **Nova partida**.
3. Para mover, **clique na peça** (aparecem bolinhas nos lances possíveis) e depois **clique no destino**.

### Atalhos

| Tecla | Ação |
|---|---|
| **Ctrl+Z** | Desfazer (volta até a sua última vez de jogar) |
| **Ctrl+P** | Pausar / continuar |
| **← / →** | Lance anterior / próximo (no modo análise) |

---

## 🏗️ Arquitetura

O código é dividido em **camadas**, e cada uma só conhece as de baixo. As regras do xadrez não sabem que existe uma janela, e a IA não sabe que existe um relógio na tela.

```mermaid
flowchart TD
    UI["🖥️ chess.ui<br/>JanelaXadrez · PainelTabuleiro<br/>BarraAvaliacao · Sons"]
    APP["🎲 chess<br/>Partida · Relogio · Pgn"]
    JOG["👤 chess.jogadores<br/>Jogador · JogadorHumano"]
    IA["🧠 chess.ia<br/>IAAlfaBeta · Avaliadores<br/>Analisador · Zobrist"]
    MOD["♟️ chess.modelo<br/>Tabuleiro · GeradorLances<br/>Lance · Peca · NotacaoAlgebrica"]

    UI --> APP
    UI --> IA
    APP --> JOG
    IA --> JOG
    APP --> MOD
    JOG --> MOD
    IA --> MOD
```

### Pacotes e classes

<details>
<summary><b>♟️ <code>chess.modelo</code>: as regras do xadrez</b></summary>

| Classe | Responsabilidade |
|---|---|
| `Cor` | `BRANCO` / `PRETO`, a cor oposta e a direção do peão |
| `TipoPeca` | Peão, cavalo, bispo, torre, dama e rei, com valor (em centipeões) e letra |
| `Peca` | `record` com tipo + cor |
| `Lance` | `record` com origem, destino e promoção (opcional) |
| `Tabuleiro` | A posição: 64 casas, de quem é a vez, direitos de roque, *en passant* e contador dos 50 lances. **Imutável**: `aplicar(lance)` devolve um tabuleiro **novo** |
| `GeradorLances` | Gera os lances legais, detecta xeque e responde "esta casa está atacada?" |
| `NotacaoAlgebrica` | Converte um lance em `Cf3`, `exd5`, `O-O`, `e8=D+`, `Dxf7#`... em português ou inglês |

</details>

<details>
<summary><b>🎲 <code>chess</code>: a partida</b></summary>

| Classe | Responsabilidade |
|---|---|
| `Partida` | O "árbitro": alterna os turnos, verifica o fim de jogo, controla o relógio e a pausa, guarda o histórico e avisa a tela (padrão *Observer*) |
| `Relogio` | Dois cronômetros, com incremento e cópia, *thread-safe* |
| `Pgn` | Lê e escreve partidas no formato PGN |
| `Main`, `Torneio`, `Comparacao` | Programas de terminal para experimentos |

</details>

<details>
<summary><b>👤 <code>chess.jogadores</code>: quem joga</b></summary>

| Classe | Responsabilidade |
|---|---|
| `Jogador` | **Interface**: `escolherLance(tabuleiro)`, `nome()` e `informarTempo(ms)` (`default`) |
| `JogadorHumano` | Espera o clique do usuário numa `BlockingQueue` |
| `JogadorTerminal` | Lê o lance digitado no terminal (`e2e4`) |

</details>

<details>
<summary><b>🧠 <code>chess.ia</code>: a inteligência artificial</b></summary>

| Classe | Responsabilidade |
|---|---|
| `Avaliador` | **Interface**: "quão boa é esta posição para mim?" |
| `AvaliadorMaterial` | Só conta as peças |
| `AvaliadorEquilibrado` | Material + **tabelas de posição** (*piece-square tables*) |
| `AvaliadorAgressivo` | Equilibrado + bônus por cercar o rei inimigo e dar xeque |
| `AvaliadorDefensivo` | Equilibrado + bônus por proteger o próprio rei |
| `IAAleatoria` | Joga qualquer lance legal |
| `IAGananciosa` | Olha 1 lance à frente |
| `IAMinimax` | Minimax puro (didático) |
| `IAAlfaBeta` | **A IA principal**, com todas as otimizações descritas abaixo |
| `Analisador` | Negamax rápido, usado pela barra de avaliação |
| `Zobrist` | Transforma uma posição num número de 64 bits |

</details>

<details>
<summary><b>🖥️ <code>chess.ui</code>: a interface</b></summary>

| Classe | Responsabilidade |
|---|---|
| `JanelaXadrez` | A janela: menus, relógios, lista de lances, placar, PGN, pausa e preferências |
| `PainelTabuleiro` | Desenha o tabuleiro e as peças, anima os lances, trata os cliques e desenha a seta da dica |
| `BarraAvaliacao` | A barra branca e preta de "quem está ganhando" |
| `Sons` | Sintetiza e toca os efeitos sonoros |

</details>

### Padrões de projeto usados

| Padrão | Onde |
|---|---|
| **Strategy** | `Jogador` e `Avaliador`: a partida não sabe se quem joga é humano ou IA, e a IA não sabe qual personalidade está usando |
| **Template Method** | `AvaliadorEquilibrado.bonusPersonalidade()`, sobrescrito pelos avaliadores Agressivo e Defensivo |
| **Observer** | `Partida.Ouvinte`, que avisa a janela a cada lance |
| **Factory** | `criarJogador(tipo)` e `Tabuleiro.posicaoInicial()` / `deFen()` |
| **Fluent Interface** | `new IAAlfaBeta(...).silenciosa().comTempoPorLance(5000)` |
| **Objeto imutável** | `Tabuleiro`, `Lance`, `Peca` |

---

## ♟️ Como funciona o motor de regras

### Representação do tabuleiro

O tabuleiro é um **array de 64 posições**, onde `casa = linha × 8 + coluna`. Assim, `a1 = 0`, `h1 = 7`, `a8 = 56` e `h8 = 63`.

```
8 │ 56 57 58 59 60 61 62 63
7 │ 48 49 50 51 52 53 54 55
  │ ...
2 │  8  9 10 11 12 13 14 15
1 │  0  1  2  3  4  5  6  7
  └────────────────────────
     a  b  c  d  e  f  g  h
```

Os movimentos são calculados com **deslocamentos em coluna e linha**, e não somando números às casas. Isso evita o clássico bug do "cavalo que sai pela coluna h e reaparece na coluna a".

### Imutabilidade

`tabuleiro.aplicar(lance)` **nunca altera** o tabuleiro original: ele devolve uma cópia nova. Isso deixa várias coisas simples:
- a IA explora milhões de "e se?" sem precisar desfazer nada;
- **desfazer** é só rejogar os lances desde o início, sem os últimos;
- a tela e a IA podem ler o mesmo tabuleiro, em threads diferentes, sem risco.

### Lances legais em dois passos
1. **Pseudo-legais**: todos os movimentos que as peças conseguem fazer.
2. **Filtro de legalidade**: aplica cada um e descarta os que deixam o próprio rei em xeque.

Para saber se uma casa está atacada, o gerador olha **a partir da casa**, como se ela fosse cada tipo de peça: "se aqui houvesse um cavalo, ele alcançaria um cavalo inimigo?". É bem mais rápido do que gerar todos os lances do adversário.

---

## 🧠 Como a IA pensa

A IA principal (`IAAlfaBeta`) combina várias técnicas clássicas de motores de xadrez. Cada uma foi adicionada **numa etapa separada** do projeto, e dá para medir o ganho de cada uma.

### 1. Minimax

A IA imagina os próximos lances **dos dois lados**, como uma árvore:
- na **vez dela**, escolhe o lance com a **maior** nota;
- na vez do **adversário**, supõe que ele vai escolher a **menor** nota para ela, ou seja, a melhor resposta dele.

Nas "folhas" da árvore, um **avaliador** dá a nota da posição.

### 2. Poda alfa-beta

Se um lance já se mostrou pior do que outro analisado antes, não é preciso ver o resto dele: o galho é **cortado**. O resultado é **idêntico** ao do minimax, mas olhando uma fração das posições. A classe `Comparacao` mostra a diferença:

| Profundidade | Minimax | Alfa-Beta |
|---|---|---|
| 2 | ~400 posições | bem menos |
| 3 | ~9.000 | uma fração |
| 4 | ~200.000 | uma fração pequena |

*(Os números exatos variam com a posição. Rode `Comparacao` para ver no seu computador.)*

### 3. Ordenação de lances (MVV-LVA)

O alfa-beta corta **muito mais** quando os melhores lances são testados primeiro. Por isso, as capturas vêm na frente, ordenadas por ***Most Valuable Victim, Least Valuable Attacker***: um peão capturando uma dama é testado antes de uma dama capturando um peão.

### 4. Busca de quiescência

Parar a busca no meio de uma troca de peças dá notas erradas: a IA vê "capturei a dama!" e não vê que perde a própria dama no lance seguinte. Esse é o famoso **efeito horizonte**.

A quiescência resolve isso: ao chegar no limite de profundidade, a IA continua analisando **só capturas e promoções**, até a posição "acalmar".

### 5. Aprofundamento iterativo

Em vez de ir direto para a profundidade 4, a IA pensa **em camadas**: 1, depois 2, depois 3, depois 4...

- Ela **sempre tem uma resposta pronta**, a da última camada completa. Se o tempo acabar, ela joga essa.
- O melhor lance de cada camada é testado **primeiro** na próxima, o que gera muito mais cortes.

### 6. Tabela de transposição (hash de Zobrist)

Posições iguais aparecem por caminhos diferentes (`1.e4 Cf6 2.d4` e `1.d4 Cf6 2.e4`). A IA guarda o resultado de cada posição analisada numa tabela, indexada por um **hash de Zobrist** de 64 bits, e reaproveita o trabalho.

Cada entrada guarda a nota, a profundidade, o **tipo** da nota (exata, mínima ou máxima, por causa dos cortes do alfa-beta) e o **melhor lance**, que é testado primeiro da próxima vez. A tabela sobrevive de um lance para o outro.

### 7. Gerenciamento de tempo

Com relógio, a IA usa a regra **"tempo do lance = tempo restante ÷ 30"**. Durante a busca, ela confere o relógio a cada 1024 posições. Se o prazo acabar, uma exceção interna interrompe toda a recursão de uma vez, e ela joga o resultado da última camada completa.

### 8. Avaliação da posição

A nota é dada em **centipeões** (1 peão = 100):

| Peça | Valor |
|---|---|
| Peão | 100 |
| Cavalo | 320 |
| Bispo | 330 |
| Torre | 500 |
| Dama | 900 |

Além do material, o `AvaliadorEquilibrado` usa **tabelas de posição**: um cavalo no centro vale mais do que um cavalo no canto, um peão avançado vale mais do que um peão na casa inicial, e o rei prefere ficar protegido atrás dos peões. As tabelas são escritas do ponto de vista das brancas, e as pretas usam o **espelho** (`casa ^ 56`).

Mates recebem uma nota enorme, **descontada pela distância**: assim a IA prefere o mate **mais rápido** e, quando está perdendo, adia o mate o máximo possível.

### Níveis

| Nível | Profundidade | Observação |
|---|---|---|
| Fácil | 2 | Responde na hora |
| Médio | 3 | |
| Difícil | 4 | |
| **Mestre** | até 8 | Limitado pelo relógio, ou 5 segundos por lance sem relógio |

---

## 🎭 As personalidades

Todas as IAs usam o **mesmo algoritmo de busca**. O que muda é **o que elas valorizam**, ou seja, o avaliador. É isso que faz uma partida IA × IA ser interessante.

| Personalidade | Valoriza | Estilo |
|---|---|---|
| **Equilibrada** | Material + boa posição das peças | Sólida, "de manual" |
| **Agressiva** | Aproximar as peças do rei inimigo, dar xeques | Ataca, às vezes até demais |
| **Defensiva** | Peões e peças perto do próprio rei; odeia peças inimigas por perto | Fecha a posição e espera o erro |
| **Aleatória** | Nada | Ótima para testar as regras (e para ganhar confiança 😄) |

Para criar uma personalidade nova, basta estender o `AvaliadorEquilibrado` e sobrescrever **um** método:

```java
public class AvaliadorDosPeoes extends AvaliadorEquilibrado {
    @Override
    protected int bonusPersonalidade(Tabuleiro t, Cor minhaCor) {
        // Ex.: +10 por peão avançado além da 4ª fileira...
        return 0;
    }
}
```

---

## 🧵 Concorrência: várias threads trabalhando juntas

Durante uma partida, várias coisas acontecem **ao mesmo tempo**:

| Thread | Faz |
|---|---|
| **EDT** (a thread do Swing) | Desenha a tela, trata cliques, anima as peças e atualiza os relógios |
| **Partida** | Roda o `jogar()`: pede os lances e aplica as regras |
| **"Juiz"** | Dorme até o tempo do jogador acabar; se acabar, interrompe quem está pensando |
| **Dica** | Uma IA forte analisando a posição para sugerir um lance |
| **Avaliação** | Calcula a barra de "quem está ganhando" |

Ferramentas usadas para que elas não atrapalhem umas às outras:

- **`SwingUtilities.invokeLater`**: só a EDT mexe na tela.
- **`BlockingQueue`**: o `JogadorHumano` espera o clique sem gastar processador.
- **`volatile`** e **`CopyOnWriteArrayList`**: leitura segura do estado da partida pela tela.
- **`synchronized`**: o `Relogio` nunca é visto pela metade.
- **`wait()` / `notifyAll()`**: a partida "dorme" durante a pausa e acorda ao continuar.
- **Interrupção cooperativa**: cancelar uma análise velha, ou acordar o jogador quando o tempo acaba.
- **Imutabilidade**: um `Tabuleiro` pode ser lido por qualquer thread, sem trava nenhuma.

Também há cuidado com **condições de corrida**. Por exemplo, ao terminar um lance, o relógio é parado **antes** de o juiz ser dispensado, para que ele nunca declare derrota por tempo de um lance feito a tempo.

---

## 📄 PGN: o formato universal do xadrez

### Escrita

```
[Event "Partida casual"]
[Site "Chess (Java)"]
[Date "2026.12.08"]
[Round "-"]
[White "Você"]
[Black "Equilibrado (prof. 3)"]
[Result "1-0"]

1. e4 e5 2. Nf3 Nc6 3. Bc4 Nf6 4. Ng5 d5 5. exd5 Nxd5 6. Nxf7 Kxf7 ...
```

As 7 tags obrigatórias, os lances em notação algébrica em inglês, as linhas com no máximo 80 caracteres e o resultado no final, como manda o padrão.

### Leitura

O leitor aceita PGNs "do mundo real", como os exportados do Lichess:
- **comentários** `{ [%clk 0:03:00] }` e `;` até o fim da linha;
- **variantes**, inclusive umas dentro das outras: `(3. Bc4 (3. d4) Bc5)`;
- **anotações** `!`, `?!`, `$1`;
- roque escrito com **zeros** (`0-0`) e promoção **sem `=`** (`e8Q`);
- posição inicial personalizada pela tag **`[FEN]`**.

**O truque para interpretar `Nf3`:** em vez de reimplementar as regras para descobrir *qual* cavalo vai para f3, o leitor gera a notação de **cada lance legal** da posição e procura o que bate com o texto. Isso reaproveita todo o código que já existe, e um lance impossível no arquivo é detectado automaticamente.

---

## 🧪 Testes

```bash
mvn test
```

### Perft: a "prova real" das regras

O **perft** conta quantas posições existem após N lances, a partir de uma posição. Esses números são conhecidos e conferidos pela comunidade de xadrez computacional há décadas. Se a contagem bate, a geração de lances está correta, inclusive nos casos raros.

| Posição | Prof. 1 | Prof. 2 | Prof. 3 | Prof. 4 |
|---|---|---|---|---|
| Inicial | 20 | 400 | 8.902 | 197.281 |
| *Kiwipete* (roques, *en passant*, cravadas) | 48 | 2.039 | 97.862 | |
| Posição 3 (finais com *en passant* e xeques) | 14 | 191 | 2.812 | 43.238 |
| Promoções | 24 | 496 | 9.483 | |

Um único erro em qualquer regra (roque através de casa atacada, *en passant* que deixa o rei em xeque, promoção com captura...) muda esses números.

### Outros testes
- **`NotacaoAlgebricaTest`**: Mate do Pastor em inglês e em português, roque, captura de peão, desambiguação por coluna (`Nab3`) e por fileira (`R1a3`), promoção com xeque (`a8=Q+`).
- **`PgnTest`**: lê a **Partida da Ópera** (Morphy, Paris, 1858) inteira e confere o mate final; ignora comentários, variantes e anotações; aceita `0-0` e `a8Q`; rejeita lances impossíveis.

---

## 📁 Onde o programa guarda as coisas

| O quê | Onde |
|---|---|
| **Preferências** (jogadores, nível, relógio, som...) | `java.util.prefs`. No Windows, fica no Registro: `HKEY_CURRENT_USER\Software\JavaSoft\Prefs\chess\ui` |
| **Partida guardada ao fechar** | `~/.xadrez-java/partida-guardada.pgn` (no Windows: `C:\Users\<você>\.xadrez-java\`) |
| **Partidas salvas** | Onde você escolher, em `.pgn` |

A partida guardada é um **PGN normal**, com tags extras (`XBrancas`, `XNivel`, `XRelogioBrancas`...) para o jogo saber retomar. Qualquer outro programa de xadrez consegue abri-la e simplesmente ignora as tags que não conhece.

---

## 📚 O que eu aprendi

Este projeto foi construído em mais de 160 pequenos passos, cada um introduzindo um conceito novo:

**Java**
`enum` com campos e métodos · `record` · interfaces e métodos `default` · herança e `protected` · polimorfismo · classes internas e anônimas · lambdas e *method references* · `switch` com setas · *pattern matching* com `instanceof` · *text blocks* · *varargs* · genéricos · coleções (`List`, `Map`, `EnumMap`, `LinkedHashMap`) · *streams* · exceções (inclusive como controle de fluxo) · `try`/`finally` · regex · `java.time` · `java.nio.file` · `java.util.prefs` · bloco `static` · operações com bits (`^`, `&`, `<<`, `>>`)

**Algoritmos**
Geração de lances · *perft* · minimax · negamax · poda alfa-beta · MVV-LVA · quiescência · aprofundamento iterativo · tabela de transposição · hash de Zobrist · interpolação linear e *easing* · síntese de áudio (senoide, envelope, ruído) · sigmoide

**Engenharia**
Maven · JUnit 5 · *fat jar* · Git · separação em camadas · imutabilidade · padrões de projeto · refatoração · DRY · encapsulamento · programação defensiva

**Concorrência**
Threads · EDT · `volatile` · `synchronized` · `wait`/`notifyAll` · `BlockingQueue` · `CopyOnWriteArrayList` · interrupção cooperativa · condições de corrida

---

## 🗺️ Próximos passos

Ideias para continuar evoluindo:

- [ ] **Livro de aberturas**, para a IA variar as primeiras jogadas
- [ ] **Hash incremental** de Zobrist (atualizar com 2 XOR por lance, em vez de recalcular)
- [ ] ***Killer moves*** e ***history heuristic***, para ordenar melhor os lances quietos
- [ ] **Busca paralela**, usando todos os núcleos do processador
- [ ] **Exportar FEN** e salvar no PGN partidas que começaram de posições personalizadas
- [ ] **Protocolo UCI**, para a IA jogar dentro de outros programas de xadrez e contra outros motores
- [ ] **Medir a força em Elo** com torneios automáticos entre as versões
- [ ] Peças em imagem (SVG/PNG) e mais temas de tabuleiro

---

## 👤 Autor

Feito por **[Guilherme Melo Bezerra](https://github.com/guigui653)**, como projeto de estudo de Java, algoritmos e engenharia de software.

Se este projeto te ajudou ou te inspirou, deixe uma ⭐ no repositório!

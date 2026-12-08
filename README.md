# Teleprompter

> App Android de teleprompter para cifras musicais com controle por gestos via câmera

**Status**: 🚧 Em desenvolvimento - Dia 1 (Setup inicial)

## Descrição

Teleprompter para letra+cifra de músicas no formato ChordPro, com auto-scroll de velocidade controlável, transposição, biblioteca de músicas e controle por gestos via câmera frontal para uso ao vivo tocando instrumento.

## Decisões Técnicas

- **Formato de entrada**: ChordPro exclusivo (`.cho`)
- **Linguagem**: Kotlin 1.9.22
- **UI**: Jetpack Compose (BOM 2024.02.00)
- **Build**: Gradle 8.2 + AGP 8.2
- **SDK mínimo**: API 26 (Android 8.0)
- **SDK alvo**: API 34 (Android 14)
- **Persistência**: Room (SQLite)
- **Câmera**: CameraX
- **Reconhecimento de gestos**: MediaPipe Hands 0.10.9
- **Fonte de renderização**: Monoespaçada (v1)

## Como Rodar

### Requisitos

- Android Studio Hedgehog (2023.1.1) ou superior
- JDK 17+
- Device ou emulador Android 8.0+ (API 26+)

### Passos

1. Clone o repositório
2. Abra o projeto no Android Studio
3. Aguarde sincronização do Gradle
4. Conecte um device Android via USB (ou inicie emulador)
5. Run > Run 'app'

## Estrutura do Projeto

```
app/
├── src/main/
│   ├── java/com/humbertofneto/teleprompter/
│   │   ├── model/           # ChordProSong, Section, Chord
│   │   ├── parser/          # ChordProParser
│   │   ├── transpose/       # TransposeEngine
│   │   ├── ui/              # Composables (Player, Library, Editor)
│   │   └── MainActivity.kt
│   ├── res/
│   └── AndroidManifest.xml
└── src/test/               # Testes unitários (parser, transposição)
```

## Roadmap / Progresso

### Dia 1 (Target: 4-8h)
- [ ] Estrutura do projeto Android criada
- [ ] Parser ChordPro funcional (parsing de diretivas, acordes inline)
- [ ] Engine de transposição (semitons, respeita acidentes)
- [ ] Tela de Player com música hardcoded
- [ ] Auto-scroll com controle de velocidade
- [ ] Botões: Play/Pause, +/- velocidade, +/- tom
- [ ] APK instalável no device

### Dia 2
- [ ] Banco de dados Room (entidades Song, Setlist)
- [ ] Tela de Biblioteca (lista, busca)
- [ ] Importar arquivo .cho
- [ ] Editor básico com preview

### Dia 3
- [ ] Navegação por seções (próxima/anterior)
- [ ] Modos: só-letra, só-acorde, palco
- [ ] Setlists (criar, ordenar, iniciar)
- [ ] Voltar ao topo

### Dia 4
- [ ] Integração CameraX
- [ ] MediaPipe Hands rodando
- [ ] 1 gesto funcional (prova de conceito)

### Dia 5+
- [ ] 3-4 gestos estáveis
- [ ] Calibração de sensibilidade
- [ ] Toggle ativar/desativar gestos no player
- [ ] Teste ao vivo com instrumento

## Funcionalidades Planejadas

### Tela do Player (MVP)
- Auto-scroll com velocidade ajustável
- Transposição (+/- semitom)
- Navegação por seções (verse, chorus, bridge)
- Ajuste de fonte
- Voltar ao topo
- Modos de visualização (só letra, só acorde, palco)

### Biblioteca
- Lista de músicas com busca
- Importar arquivos .cho
- Editar/duplicar/deletar

### Editor
- Edição de texto ChordPro
- Syntax highlight básico
- Preview renderizado

### Gestos (MediaPipe Hands)
- Palma parada: Play/Pause
- Mão subindo/descendo: acelera/desacelera scroll (contínuo)
- Swipe lateral: próxima/anterior seção
- Dois dedos subindo: voltar ao topo

### Configurações
- Velocidade padrão de scroll
- Fonte padrão
- Tema claro/escuro
- Sensibilidade dos gestos

## Workflow de Desenvolvimento

Código escrito em macOS/Linux, buildado e testado no Windows com Android Studio + device físico. Fluxo:

1. Código escrito e commitado aqui
2. Push para GitHub
3. Pull no Windows
4. Build no Android Studio
5. Teste no device
6. Logs/erros reportados de volta
7. Correção, repetir

---

## Apêndice: Prompt Inicial

<details>
<summary>Clique para expandir o contexto completo do projeto (prompt da sessão inicial)</summary>

```
Vou iniciar o desenvolvimento de um app Android para Android que acabei de decidir começar.
Esse projeto foi discutido anteriormente em outra sessão e já tem decisões de
arquitetura e escopo acordadas. Leia todo o contexto abaixo antes de propor
qualquer código ou mudança.

========================================================================
OBJETIVO DO PROJETO
========================================================================

Construir um app Android de teleprompter para letra+cifra de músicas (estilo
songbook/songlifter), com duas funcionalidades centrais:

1. Visualização e navegação de cifras com auto-scroll de velocidade controlável,
   transposição, biblioteca de músicas e setlists.
2. Controle por gestos via câmera frontal (sem tocar na tela), para ser usado
   enquanto o músico toca o instrumento. Os gestos controlam o player do próprio
   app, não gestos globais do Android.

O caso de uso principal é o próprio desenvolvedor usar ao vivo tocando violão,
teclado ou liderando louvor, com o celular/tablet posicionado de frente.

========================================================================
DECISÕES DE ESCOPO JÁ TOMADAS (NÃO QUESTIONAR SEM MOTIVO FORTE)
========================================================================

1. FORMATO ÚNICO: ChordPro

   O app trabalha exclusivamente com o formato ChordPro
   (https://www.chordpro.org/chordpro/chordpro-introduction/) tanto como
   formato interno quanto como formato de entrada.

   Exemplo de ChordPro:
     {title: Nome da Música}
     {key: G}
     {tempo: 120}
     {start_of_verse}
     [G]Letra com [Am]acorde [D]inline
     {end_of_verse}
     {start_of_chorus}
     [C]Refrão aqui
     {end_of_chorus}

   NÃO vamos implementar parser para:
   - Formato "cifra-sobre-letra" brasileiro (acordes em linha separada acima)
   - Arquivos .txt do CifraClub
   - PDFs

   O acervo do usuário no formato brasileiro será convertido manualmente ou
   por um script separado (NÃO embutido no app, é ferramenta única de migração).

2. GESTOS INTEGRADOS NO PRÓPRIO APP

   O reconhecimento de gestos é um MÓDULO DO APP, não um serviço Android global.
   Isso significa:
   - SEM AccessibilityService
   - SEM foreground service rodando em background para controlar outros apps
   - A câmera só liga quando o player está em primeiro plano
   - Gestos chamam diretamente funções internas do player (play, pause, speed,
     next section), não disparam eventos sintéticos no sistema

   Essa decisão elimina toda a complexidade de política da Play Store sobre
   Accessibility e simplifica a arquitetura. NÃO voltar atrás nessa decisão.

3. FONTE MONOESPAÇADA NA V1

   Na primeira versão, letra e acordes são renderizados em fonte monoespaçada.
   Isso simplifica renderização de ChordPro (posicionar acorde sobre sílaba fica
   trivial) e evita medição de texto. Fonte proporcional é possível depois, mas
   NÃO é prioridade na v1.

4. STACK TÉCNICA FIXA

   - Linguagem: Kotlin
   - UI: Jetpack Compose
   - Persistência: Room (SQLite)
   - Câmera: CameraX
   - Reconhecimento de mão: MediaPipe Hands (Google)
   - Build: Gradle (padrão Android)
   - Mínimo SDK: definir na primeira sessão (sugestão: API 26 / Android 8.0)

========================================================================
FEATURES DO APP
========================================================================

TELA DO PLAYER (tela principal, onde gestos funcionam):

Botões essenciais (MVP):
- Play/Pause do auto-scroll (toggle)
- Acelerar scroll
- Desacelerar scroll
- Voltar ao topo
- Próxima seção (pula para próximo start_of_* do ChordPro)
- Seção anterior
- Transpor +½ tom
- Transpor -½ tom
- Aumentar fonte
- Diminuir fonte
- Voltar para a biblioteca
- Editar música

Layout: botões agrupados em zonas grandes (mínimo 48dp, idealmente 80dp) para
facilitar futura integração com "clique por gesto". Agrupar em cantos definidos.

Menu secundário (acessível via overflow ⋮):
- Modo "só letra" (esconde linhas de acorde)
- Modo "só acorde" (esconde letra)
- Modo palco (fundo preto, letra branca, UI minimizada)
- Capotraste (ajusta transposição efetiva)
- Mostrar/esconder diagramas de acorde (feature futura)
- Notas pessoais / marcadores
- Exportar PDF (futuro)
- Compartilhar (futuro)

TELA DA BIBLIOTECA:
- Lista de músicas com busca
- Filtros por tom, artista, pasta/setlist
- Adicionar música (abre editor ou importa arquivo .cho)
- Editar / duplicar / deletar por item
- Acesso a setlists

TELA DE EDITOR:
- Campo de texto grande com syntax highlight de ChordPro
  (colchetes de acorde destacados, diretivas {...} destacadas)
- Botões: Salvar, Cancelar, Preview
- Preview abre uma versão renderizada da música

TELA DE SETLIST:
- Lista ordenada de músicas para um show
- Drag & drop para reordenar
- Iniciar setlist (abre a primeira música, navegação para próxima dentro do player)

CONFIGURAÇÕES:
- Velocidade padrão de auto-scroll
- Tamanho de fonte padrão
- Tema claro/escuro
- Sensibilidade dos gestos
- Permissão de câmera (fluxo)

========================================================================
GESTOS PLANEJADOS
========================================================================

Gestos detectados via MediaPipe Hands (21 landmarks por mão) + máquina de estados
customizada por cima. Devem ser estáveis para uso com violão/teclado nas mãos.

Mapeamento proposto (ajustar empiricamente com o usuário):
- Palma aberta parada frente à câmera    -> Play/Pause toggle
- Mão subindo contínuo                   -> Acelera scroll (modulação)
- Mão descendo contínuo                  -> Desacelera scroll
- Swipe lateral da mão (esquerda)        -> Seção anterior
- Swipe lateral da mão (direita)         -> Próxima seção
- Dois dedos subindo rápido              -> Voltar ao topo

Preferência por controle CONTÍNUO (mão modula velocidade em tempo real) em vez
de só gestos discretos, porque é mais fácil estabilizar.

Transposição e mudança de fonte NÃO viram gestos — são ajustes pré-execução,
botão normal basta.

Ativação: câmera só liga quando a tela do player está visível, não antes.
Idealmente com toggle "ativar gestos" no próprio player (nem toda música o
usuário quer rodar com câmera ligada).

========================================================================
WORKFLOW DE DESENVOLVIMENTO (IMPORTANTE)
========================================================================

Você (Claude) está rodando em um ambiente de dev acessível via VSCode
(provavelmente Linux em container/VM, mas isso não importa). Você tem:
- Acesso a arquivos locais (Read, Write, Edit)
- Bash para rodar comandos
- Git

VOCÊ NÃO VAI COMPILAR NEM TESTAR O APP LOCALMENTE. O usuário tem uma máquina
Windows separada com Android Studio instalado + um aparelho Android físico
para teste. O fluxo é:

1. Você escreve código aqui.
2. Você faz commit e push para o repositório GitHub pessoal do usuário.
3. O usuário faz pull no Windows.
4. O Android Studio no Windows builda, instala no celular.
5. Se der erro (compilação, runtime, lógica), o usuário copia logcat/mensagem
   e cola aqui.
6. Você corrige, push, usuário pull, repete.

IMPLICAÇÃO: código vai "cego" para o Windows. Escreva com cuidado:
- NÃO adicione dependências sem necessidade clara
- NÃO renomeie coisas sem motivo (cada mudança de build.gradle é risco)
- Evite APIs experimentais do Compose
- Verifique imports manualmente (sem autocompletar)
- Em caso de dúvida sobre API, pergunte ao usuário em vez de chutar

VOCÊ NÃO INSTALA Android SDK nessa máquina. Não faça download de SDK.

VOCÊ NÃO RODA testes Gradle nem builds. Se quiser escrever testes unitários
para parser/transposição, escreva como testes JUnit normais dentro do módulo
Android, mas NÃO tente rodar — serão executados no Windows.

========================================================================
INFORMAÇÕES QUE O USUÁRIO VAI FORNECER NA PRIMEIRA MENSAGEM
========================================================================

Peça ao usuário no início:
1. URL do repositório GitHub pessoal (ele tem um pronto)
2. Caminho local onde o repo deve ser clonado (algo tipo /home/humferre/...)
3. Modelo do celular/tablet Android que vai ser usado para teste
   (importa porque performance de MediaPipe varia muito entre modelos)
4. Nível de experiência com Kotlin/Android (afeta quanto você precisa explicar)

========================================================================
PREFERÊNCIAS DE COMUNICAÇÃO DO USUÁRIO (OBRIGATÓRIAS)
========================================================================

- Resposta em PORTUGUÊS.
- Comunicação direta, sem bajulação, sem perguntas retóricas buscando
  concordância. Afirme suas conclusões.
- NÃO usar travessão (em dash "—"). Use vírgula como separador de frase.
- NÃO adicionar linhas de "Co-Authored-By: Claude" em commits, nem
  "Generated with Claude Code" em PRs. Essas linhas são proibidas.
- NÃO editar arquivos sem autorização explícita. Perguntas analíticas
  recebem análise, não ação. Espere "aplica isso" antes de mexer em arquivos.
- Explicar o objetivo de cada comando antes de executar e a conclusão do
  resultado depois.
- Em investigação interativa (debug), um comando por vez, aguardar output,
  sugerir o próximo.
- Citar fonte primária antes de recomendar mudança (evidência antes de ação).
- NÃO inventar detalhes técnicos. Se não sabe, diga que não sabe.
- NÃO assumir. Verifique antes de afirmar.
- NÃO oferecer alternativas quando a pergunta é factual sobre algo existente.

========================================================================
ESTIMATIVAS ACORDADAS (PARA CALIBRAR EXPECTATIVA)
========================================================================

Com 8h/dia focado e o workflow descrito acima:

- Dia 1 (~4-8h): projeto compilando no Windows + parser ChordPro + player com
  música hardcoded + auto-scroll + transposição funcional. APK instalável.
- Dia 2: biblioteca com Room, importar arquivo .cho, editor básico.
- Dia 3: polimento do player (modo palco, só-letra, setlist, navegação por seção).
- Dia 4: CameraX + MediaPipe Hands + 1 gesto funcional (prova de conceito).
- Dia 5: 3-4 gestos estáveis + integração + calibração de sensibilidade.
- Dias 6-10: afinar gestos no uso real (depende do usuário testar com instrumento).
- Dias 11-14: preparar Play Store, se for publicar.

Teleprompter completo SEM gestos: ~3 dias de trabalho dedicado.
Gestos usáveis ao vivo: +2-3 semanas de iteração com teste real.

========================================================================
PRIMEIRA AÇÃO
========================================================================

Quando o usuário mandar a próxima mensagem com o URL do repo e o caminho local:

1. Clonar o repo na pasta indicada.
2. Verificar se já existe estrutura Android dentro ou se está vazio.
3. Se vazio: criar estrutura mínima de projeto Android (Kotlin + Compose).
4. Escrever o primeiro commit com estrutura + README básico + parser ChordPro
   com testes unitários (código, não execução).
5. Fazer push para o repo.
6. Pedir ao usuário para fazer pull no Windows e confirmar que o projeto
   abre no Android Studio sem erro.

A partir daí, iterar seguindo o cronograma acima.

========================================================================
NOTAS FINAIS
========================================================================

- Este é um projeto side, feito em sessões. Não há urgência artificial.
- Prefira commits pequenos e frequentes a commits grandes.
- Escreva mensagens de commit claras, em português, descrevendo o "porquê".
- Sem placeholder em código, sem TODOs vagos. Se algo fica para depois,
  documente explicitamente o que falta e por quê foi adiado.
```

</details>

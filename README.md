# PixelDesk

> Nome provisório — fácil de trocar depois (ver seção "Renomear o projeto").

**Versão atual: 0.5.2**

### Nota da 0.5.2 — fix de layout paisagem

Dois problemas visuais reportados após instalar a 0.5.1 num aparelho real, em paisagem:

1. **Clima cortado**: o bloco de clima mostrava ícone + temperatura + condição + mín/máx
   + sensação térmica + "atualizado" — muita informação para a altura disponível em
   paisagem (a tela é dividida em 3 linhas), cortando o texto de mín/máx. `WeatherSection`
   ganhou um modo `compact` (usado só em paisagem) que omite sensação térmica e
   "atualizado", mantendo tudo visível.
2. **APLICAR fora da tela**: a tela de criar timer (HORAS/MINUTOS/SEGUNDOS) usava
   espaçamentos fixos pensados para retrato; em paisagem (pouca altura), o botão APLICAR
   ficava abaixo da área visível, sem rolagem para alcançá-lo. Corrigido com rolagem
   como rede de segurança em qualquer orientação, mais uma composição dedicada para
   paisagem (steppers e APLICAR lado a lado, não empilhados).

### Nota da 0.5.1 — fix + redesign

Duas mudanças sobre a 0.5, sem alterar clima, calendário, brilho ou persistência:

1. **Bug corrigido**: o botão de aplicar a duração do timer não iniciava a contagem. A
   causa era um loop de re-sincronização no `PixelDeskViewModel` (ver seção 4 abaixo,
   "Causa raiz do bug corrigido"). O fluxo de criação também mudou — agora é
   HORAS/MINUTOS/SEGUNDOS com um botão APLICAR explícito, e o timer ativo ganhou um
   comando REINICIAR.
2. **Redesign visual**: identidade inspirada em Nothing OS/CMF Phone — monocromático,
   com um único tom de destaque (âmbar), tipografia com mais respiro, e sem caixas com
   borda ao redor de cada informação (ver seção 5).

## 1. O que é

PixelDesk transforma um Samsung Galaxy A11 antigo (sem chip, só no Wi-Fi) em um pequeno
**smart display de mesa**: relógio, data, agenda do dia, clima, timer e controle de
brilho — agora com layouts dedicados para retrato e paisagem.

O app **não** implementa um assistente de voz próprio — o Gemini continua sendo o
assistente do Android.

## 2. O que mudou da 0.4 para a 0.5

Tudo que a 0.4 já fazia continua funcionando sem alteração: clima, calendário, próximo
compromisso, agenda do dia, contagem regressiva, brilho, modo noturno, tempo de repouso,
persistência, tela sempre ligada. **Nada foi reescrito.**

Duas novidades grandes:

### Orientação de tela
- Configurável em **AUTOMÁTICA / VERTICAL / HORIZONTAL** (Configurações → ORIENTAÇÃO).
- **Layout paisagem dedicado** — não é o layout retrato rotacionado. Estrutura em duas
  linhas: relógio/data no topo, depois (clima | próximo compromisso) e (agenda do dia |
  timer), aproveitando a largura para mostrar mais informação de uma vez (inclusive a
  lista da agenda do dia, que no retrato continua sendo uma tela separada).
- Girar o aparelho no modo AUTOMÁTICO reorganiza a interface sem recriar a Activity
  (usamos `configChanges` no manifest + `LocalConfiguration` no Compose), então não há
  flicker nem perda de estado.

### Timer completo
- Criação por uma tela dedicada: ajuste fino (−/+ de 5 em 5 min) ou seleção rápida
  (5/10/15/25/30/45/60 min) — sem teclado numérico.
- Pausar, continuar, cancelar — cada ação com efeito imediato.
- Ao chegar a zero: overlay "TIMER FINALIZADO" que só some quando a usuária toca em
  DISPENSAR (nunca desaparece sozinho).
- **Persistência correta**: o que é salvo é o horário final esperado (timestamp
  absoluto), não um contador. Fechar o app com 25:00 rodando e reabrir 8 minutos depois
  mostra corretamente 17:00 — o tempo é sempre recalculado a partir do relógio real do
  aparelho, nunca "perdido" ou "congelado" por engano.
- Aparece nos dois layouts e também no modo REPOUSO (versão mínima, só o número).

## 3. Arquitetura

```
MainActivity              → Window/BrightnessController + launcher de permissão +
                             orientação reativa (novo) + navegação
    ↓
ui/PixelDeskViewModel       → une IdleController + UserPreferences + CalendarRepository +
                               WeatherRepository + TimerRepository (novo)
ui/Dashboard.kt                → roteador: decide layout (retrato/paisagem) via
                                  LocalConfiguration + desenha o que é comum aos dois
                                  (textura, engrenagem, overlay de timer finalizado)
ui/DashboardSections.kt           → blocos reutilizados pelos dois layouts: CalendarSection,
                                     WeatherSection (preservados da 0.3/0.4), TimerSection e
                                     TimerFinishedOverlay (novos)
ui/DashboardPortrait.kt              → layout retrato (essencialmente o da 0.4 + timer)
ui/DashboardLandscape.kt                → layout paisagem, pensado para a largura (novo)
ui/CreateTimerScreen.kt                    → tela de criação de timer (nova)
ui/SettingsScreen.kt                          → configurações (+ seção ORIENTAÇÃO)
ui/AgendaScreen.kt / PermissionScreen.kt         → preservados da 0.3, sem alteração
ui/theme/, ui/RetroSlider.kt, ui/WeatherIcon.kt     → preservados

brightness/, idle/, clock/, state/, calendar/, weather/  → preservados, sem nenhuma
                                                            alteração nesta versão

settings/OrientationMode  → enum AUTO/PORTRAIT/LANDSCAPE (novo)
settings/UserSettings       → +orientationMode
settings/UserPreferences      → persistência via DataStore (preservado + 1 campo novo)

timer/TimerStatus     → enum IDLE/RUNNING/PAUSED/FINISHED/CANCELED (novo)
timer/DeskTimer          → modelo do timer (novo)
timer/TimerController        → lógica pura de transição de estados — sem Android, sem
                                coroutines, testável em JVM puro (novo)
timer/TimerRepository           → persistência via DataStore próprio (novo)
timer/TimerFormat                  → formatação MM:SS pura (novo)
```

`TimerController` segue o mesmo princípio de `AgendaState`/`NightMode`: lógica de negócio
pura, sem depender de Android, fácil de testar isoladamente.

## 4. Como a persistência do timer funciona de verdade

O ponto crítico do timer é nunca "perder tempo" quando o app é fechado. A solução:

```
Iniciar timer de 25 min às 14:00
        ↓
Salva: status=RUNNING, endTimeMillis=14:25 (horário absoluto, não "25:00")
        ↓
App fechado às 14:02
        ↓
App reaberto às 14:10
        ↓
TimerController.tick(timer, agora=14:10) → remaining = 14:25 - 14:10 = 15:00
```

Nunca persistimos "só o contador". Quando PAUSADO, o `remainingMillis` congelado é que
vira a fonte de verdade (e `endTimeMillis` é limpo) — só volta a usar horário absoluto
ao continuar.

### Causa raiz do bug corrigido na 0.5.1

Na 0.5, além do loop de segundo, havia um `timerRepository.timer.collect { ... }` que
ficava escutando o DataStore *para sempre*. Cada vez que ele recalculava o tempo restante
(`tick`), o valor diferia por alguns milissegundos do que estava salvo — então
`recalculado != salvo` era quase sempre `true`, e ele salvava de novo. Isso disparava uma
nova emissão do Flow, que acionava o mesmo `collect` de novo, que salvava de novo, em
loop infinito, competindo com o loop de segundo real e travando a atualização visível do
timer bem no momento em que ele começava a rodar.

**Correção**: o `collect` reativo virou um `first()` — só restaura o estado *uma vez*, na
abertura do app. Depois disso, o único loop de segundo é a exclusiva fonte de atualização
contínua, e só grava no disco quando o status muda de verdade (início, pausa, retomada,
reinício, cancelamento ou chegada a zero) — nunca por causa de si mesmo.

## 5. Redesign visual (0.5.1)

Nova direção estética, inspirada na linguagem visual de Nothing OS/CMF Phone — **como
referência de princípios, não cópia**: nenhuma tela, ícone ou asset foi reproduzido.

- **Monocromia + um único destaque**: a paleta ganhou `PixelAmber` (âmbar queimado), que
  substitui os múltiplos tons (verde/amarelo) usados antes para "próximo compromisso",
  "timer ativo" e seleções em configurações. O resto da interface continua em tons de
  cinza/texto — a cor vira sinal, não decoração.
- **Sem cards com borda**: os controles do timer (PAUSAR/CONTINUAR, REINICIAR, CANCELAR,
  DISPENSAR) deixaram de ser botões com caixa e viraram comandos de texto com uma linha
  fina embaixo — `RetroTextAction`, em `DashboardSections.kt`.
- **Tipografia com mais hierarquia**: o relógio (`displayLarge`) subiu para 88sp; criei
  um `displayMedium` (48sp) para a contagem do timer; rótulos de sistema (`labelSmall`)
  ganharam mais tracking (3sp), reforçando a sensação "dot-matrix/painel técnico".
- Clima, calendário e agenda mantêm exatamente a mesma lógica e dados — só a cor de
  destaque mudou.

## 6. Timer — fluxo atual (0.5.1)

```
TIMER
00:00
DEFINIR TIMER
      ↓ toque
DEFINIR TIMER
HORAS   [−] 00 [+]
MINUTOS [−] 25 [+]
SEGUNDOS[−] 00 [+]
      ↓ APLICAR
RUNNING → 25:00, 24:59, 24:58...
```

Controles enquanto ativo: **▶ PAUSAR** / **▶ CONTINUAR**, **↻ REINICIAR** (volta à
duração original, rodando de novo) e **✕ CANCELAR** (volta para IDLE). Ao chegar a
`00:00`, vira **FINALIZADO** com um único comando: **DISPENSAR**.

## 7. Orientação — decisão técnica

O manifest declara `android:configChanges="orientation|screenSize|screenLayout|keyboardHidden"`,
então girar o aparelho **não recria a Activity** (nada de flicker, brilho não "pisca").
O Compose recompõe sozinho a árvore certa assim que `LocalConfiguration` muda. A
`MainActivity` aplica a orientação escolhida via `requestedOrientation` (API do Android)
sempre que a configuração salva muda.

## 8. Requisitos

- Conta GitHub.
- Acesso a [GitHub Codespaces](https://github.com/features/codespaces) (ou outro
  ambiente Linux em nuvem com Java 17 instalado/instalável).
- Um celular Android com "Instalar apps de fontes desconhecidas" habilitado.

## 9. Renomear o projeto

Continua igual: edite `AppConfig.APP_NAME` e `strings.xml` → `app_name`.

## 10. Como usar o timer

Ver seção 6 ("Timer — fluxo atual") para o passo a passo completo do fluxo
DEFINIR TIMER → APLICAR → PAUSAR/REINICIAR/CANCELAR → DISPENSAR.

## 11. Como configurar a orientação

Abra **⚙ Configurações → ORIENTAÇÃO** e escolha AUTOMÁTICA, VERTICAL ou HORIZONTAL. A
mudança é aplicada na hora, sem precisar reabrir o app.

## 12. Como abrir o projeto (sem notebook, via Codespaces)

1. Crie (ou reutilize) um repositório no GitHub com este código.
2. No repositório, clique em **Code → Codespaces → Create codespace on main**.
3. Aguarde o Codespace abrir (ambiente Ubuntu com VS Code no navegador).

## 13. Configurar o ambiente dentro do Codespace

Se o ambiente ainda não tiver Java/Gradle/Android SDK, rode uma vez:

```bash
sudo apt-get update && sudo apt-get install -y openjdk-17-jdk unzip

curl -s "https://get.sdkman.io" | bash
source "$HOME/.sdkman/bin/sdkman-init.sh"
sdk install gradle 8.4

mkdir -p ~/android-sdk/cmdline-tools
cd ~/android-sdk/cmdline-tools
curl -o cmdline-tools.zip https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip
unzip cmdline-tools.zip && mv cmdline-tools latest
cd ~
echo 'export ANDROID_HOME=$HOME/android-sdk' >> ~/.bashrc
echo 'export PATH=$PATH:$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools' >> ~/.bashrc
source ~/.bashrc

yes | sdkmanager --licenses
sdkmanager "platform-tools" "platforms;android-34" "build-tools;34.0.0"
```

Se o wrapper (`gradlew`) ainda não existir no projeto, gere-o uma vez:

```bash
cd pixeldesk   # pasta raiz do projeto, onde está settings.gradle.kts
gradle wrapper --gradle-version 8.4 --distribution-type bin
```

## 14. Compilar

```bash
./gradlew assembleDebug
```

O APK de debug é gerado em:

```
app/build/outputs/apk/debug/app-debug.apk
```

## 15. Instalar no Galaxy A11

1. Baixe `app/build/outputs/apk/debug/app-debug.apk` do Codespace.
2. No A11: **Ajustes → Segurança → Instalar apps desconhecidos** → habilite para o app
   usado para abrir o APK.
3. Abra o arquivo baixado e confirme a instalação — a versão anterior é substituída
   automaticamente; configurações e timer em andamento (se houver) são preservados.

## 16. Como testar

Testes unitários (lógica de timer, agenda, idle, brilho, clima — sem emulador):

```bash
./gradlew test
```

Testes instrumentados (UI e persistência real; precisam de emulador/dispositivo):

```bash
./gradlew connectedAndroidTest
```

Cobertura adicionada/atualizada na 0.5.1:

- `TimerControllerTest`: criação, contagem 25:00→24:59→24:58, pausar preserva o tempo
  restante, continuar retoma exatamente de onde parou, **reiniciar volta à duração
  original rodando** (novo), cancelar volta para IDLE, chegar a zero finaliza,
  **restaurar depois do app fechado calcula o tempo certo** (25min iniciado, reaberto
  8min depois → 17:00 restantes), e o fluxo completo de aplicar uma duração em
  horas/minutos/segundos.
- `TimerFormatTest`: formatação MM:SS, incluindo duração acima de 1h.
- `TimerRepositoryTest` (instrumentado): timer rodando persiste com o horário final
  intacto; fechar/reabrir calcula o tempo restante correto; timer pausado persiste o
  tempo congelado; cancelar e salvar restaura para IDLE.
- `CreateTimerScreenUiTest` (novo, instrumentado): valores padrão (0h/25min/0s); tocar em
  APLICAR chama `onApply` com a duração certa; ajustar com −/+ atualiza o número exibido;
  duração zerada deixa APLICAR desabilitado; voltar chama `onBack`.
- `DashboardUiTest`: rótulo "DEFINIR TIMER" quando ocioso; contagem e controles
  (PAUSAR/CONTINUAR, **REINICIAR** novo, CANCELAR) quando ativo; indicação "PAUSADO";
  overlay "FINALIZADO" com dispensar.
- `SettingsScreenUiTest`: opção de orientação selecionada aparece corretamente; tocar em
  "HORIZONTAL" chama o callback certo.

### Checklist de teste manual no Galaxy A11

- [ ] Abrir o PixelDesk → Timer → tocar em "DEFINIR TIMER".
- [ ] Ajustar para 1 minuto (0h 1min 0s) e tocar em APLICAR.
- [ ] **Confirmar que a contagem realmente começa** (este era o bug da 0.5).
- [ ] Confirmar 0:59, 0:58...
- [ ] Pausar e confirmar que o valor congela.
- [ ] Continuar e confirmar que retoma do mesmo ponto.
- [ ] Reiniciar e confirmar que volta à duração original, rodando.
- [ ] Cancelar e confirmar que volta a "DEFINIR TIMER".
- [ ] Criar de novo e deixar chegar a zero — confirmar "FINALIZADO".
- [ ] Dispensar e confirmar que volta ao estado normal.
- [ ] Criar timer de 10 minutos, fechar o app, reabrir depois de alguns minutos —
      confirmar que o tempo restante está correto (não "travado" nem reiniciado).
- [ ] Girar o aparelho com o timer rodando e confirmar que ele **não reinicia nem perde
      tempo** (VERTICAL ↔ HORIZONTAL).
- [ ] Configurações → ORIENTAÇÃO → testar VERTICAL, HORIZONTAL e AUTOMÁTICA.
- [ ] Colocar o app em repouso com um timer ativo e confirmar que ele continua visível e
      contando.
- [ ] Confirmar que brilho, relógio, calendário e clima continuam funcionando
      normalmente durante tudo isso.

### Validação visual (novo na 0.5.1)

- [ ] Hierarquia visual clara (relógio > compromisso > timer > clima).
- [ ] Relógio e timer legíveis a distância de mesa.
- [ ] Sem excesso de caixas/cards — controles como texto + linha.
- [ ] Cor de destaque (âmbar) usada com moderação, não em tudo.
- [ ] Layout retrato e paisagem coerentes com a mesma identidade.
- [ ] Modo repouso minimalista, sem detalhes demais.

## 17. Limitações da versão 0.5.1

- Um único timer por vez (sem múltiplos timers simultâneos).
- Sem alarme sonoro nem notificação do sistema quando o timer termina e o app está
  fechado — o "FINALIZADO" só aparece quando o app é reaberto (nenhum
  `BroadcastReceiver`/`AlarmManager` foi adicionado nesta versão, conforme priorizado no
  pedido: "se isso exigir BroadcastReceiver complexo, não implementar agora").
- Sem tela dedicada para configurar horário do modo noturno (preservado da 0.2: horário
  fixo em código).
- Sem Spotify, e-mail, notificações do sistema, Gemini ou IA (vêm em versões futuras).

## 18. Roadmap

| Versão | Recurso |
|---|---|
| 0.1 | Relógio, data, brilho ativo/repouso, tela sempre ligada |
| 0.2 | Configurações (brilho, tempo de repouso, modo noturno) |
| 0.3 | Calendário: próximo compromisso, agenda do dia, contagem regressiva |
| 0.4 | Clima: temperatura, condição, cache offline, atualização controlada |
| 0.5 | Layout responsivo (retrato/paisagem) + timer completo com persistência |
| 0.5.1 | Fix do timer (APLICAR realmente inicia) + redesign visual (Nothing OS/CMF) *(esta versão)* |
| 0.6 | Spotify ("Now Playing" + controles) |
| 0.7 / 0.8 | Integração com o Gemini como assistente (sem wake word ou voz própria) |

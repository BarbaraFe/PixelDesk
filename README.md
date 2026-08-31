# PixelDesk

> Nome provisório — fácil de trocar depois (ver seção "Renomear o projeto").

**Versão atual: 0.5.1**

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

A cada segundo, um único loop (nunca vários concorrentes) recalcula o tempo restante em
memória para atualizar a tela; só grava no DataStore quando o status muda de verdade
(início, pausa, retomada, cancelamento, ou chegada a zero) — não a cada segundo.

## 5. Orientação — decisão técnica

O manifest declara `android:configChanges="orientation|screenSize|screenLayout|keyboardHidden"`,
então girar o aparelho **não recria a Activity** (nada de flicker, brilho não "pisca").
O Compose recompõe sozinho a árvore certa assim que `LocalConfiguration` muda. A
`MainActivity` aplica a orientação escolhida via `requestedOrientation` (API do Android)
sempre que a configuração salva muda.

## 6. Requisitos

- Conta GitHub.
- Acesso a [GitHub Codespaces](https://github.com/features/codespaces) (ou outro
  ambiente Linux em nuvem com Java 17 instalado/instalável).
- Um celular Android com "Instalar apps de fontes desconhecidas" habilitado.

## 7. Renomear o projeto

Continua igual: edite `AppConfig.APP_NAME` e `strings.xml` → `app_name`.

## 8. Como usar o timer

1. No dashboard (modo ATIVO), toque em **+ TIMER**.
2. Ajuste os minutos com **−**/**+** ou toque em um dos presets rápidos.
3. Toque em **INICIAR**.
4. No dashboard, toque em **❚❚ PAUSAR** para congelar, **▶ CONTINUAR** para retomar, ou
   **✕ CANCELAR** para descartar.
5. Ao chegar a zero, toque em **DISPENSAR** para limpar o timer finalizado.

## 9. Como configurar a orientação

Abra **⚙ Configurações → ORIENTAÇÃO** e escolha AUTOMÁTICA, VERTICAL ou HORIZONTAL. A
mudança é aplicada na hora, sem precisar reabrir o app.

## 10. Como abrir o projeto (sem notebook, via Codespaces)

1. Crie (ou reutilize) um repositório no GitHub com este código.
2. No repositório, clique em **Code → Codespaces → Create codespace on main**.
3. Aguarde o Codespace abrir (ambiente Ubuntu com VS Code no navegador).

## 11. Configurar o ambiente dentro do Codespace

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

## 12. Compilar

```bash
./gradlew assembleDebug
```

O APK de debug é gerado em:

```
app/build/outputs/apk/debug/app-debug.apk
```

## 13. Instalar no Galaxy A11

1. Baixe `app/build/outputs/apk/debug/app-debug.apk` do Codespace.
2. No A11: **Ajustes → Segurança → Instalar apps desconhecidos** → habilite para o app
   usado para abrir o APK.
3. Abra o arquivo baixado e confirme a instalação — a versão anterior é substituída
   automaticamente; configurações e timer em andamento (se houver) são preservados.

## 14. Como testar

Testes unitários (lógica de timer, agenda, idle, brilho, clima — sem emulador):

```bash
./gradlew test
```

Testes instrumentados (UI e persistência real; precisam de emulador/dispositivo):

```bash
./gradlew connectedAndroidTest
```

Cobertura adicionada na 0.5:

- `TimerControllerTest`: criação, contagem 25:00→24:59→24:58, pausar preserva o tempo
  restante, continuar retoma exatamente de onde parou, cancelar volta para IDLE, chegar a
  zero finaliza, **restaurar depois do app fechado calcula o tempo certo** (25min
  iniciado, reaberto 8min depois → 17:00 restantes).
- `TimerFormatTest`: formatação MM:SS, incluindo duração acima de 1h.
- `TimerRepositoryTest` (instrumentado): timer rodando persiste com o horário final
  intacto; fechar/reabrir calcula o tempo restante correto; timer pausado persiste o
  tempo congelado; cancelar e salvar restaura para IDLE.
- `DashboardUiTest`: botão "+ TIMER" quando ocioso; contagem e controles quando ativo;
  overlay "TIMER FINALIZADO" com dispensar.
- `SettingsScreenUiTest`: opção de orientação selecionada aparece corretamente; tocar em
  "HORIZONTAL" chama o callback certo.

### Checklist de teste manual no Galaxy A11

- [ ] Abrir o PixelDesk.
- [ ] Criar timer de 1 minuto e confirmar a contagem.
- [ ] Pausar e confirmar que o valor congela.
- [ ] Continuar e confirmar que retoma do mesmo ponto.
- [ ] Cancelar e confirmar que volta ao botão "+ TIMER".
- [ ] Criar de novo e deixar chegar a zero — confirmar "TIMER FINALIZADO".
- [ ] Dispensar e confirmar que volta ao estado normal.
- [ ] Criar timer de 10 minutos, fechar o app, reabrir depois de alguns minutos —
      confirmar que o tempo restante está correto (não "travado" nem reiniciado).
- [ ] Configurações → ORIENTAÇÃO → testar VERTICAL, HORIZONTAL e AUTOMÁTICA.
- [ ] Em AUTOMÁTICA, girar o aparelho fisicamente e confirmar que a tela reorganiza sem
      travar ou piscar.
- [ ] Colocar o app em repouso com um timer ativo e confirmar que ele continua visível.
- [ ] Confirmar que brilho, relógio, calendário e clima continuam funcionando
      normalmente durante tudo isso.

## 15. Limitações da versão 0.5

- Um único timer por vez (sem múltiplos timers simultâneos).
- Sem alarme sonoro nem notificação do sistema quando o timer termina e o app está
  fechado — o "TIMER FINALIZADO" só aparece quando o app é reaberto (nenhum
  `BroadcastReceiver`/`AlarmManager` foi adicionado nesta versão, conforme priorizado no
  pedido: "se isso exigir BroadcastReceiver complexo, não implementar agora").
- Sem tela dedicada para configurar horário do modo noturno (preservado da 0.2: horário
  fixo em código).
- Sem Spotify, e-mail, notificações do sistema, Gemini ou IA (vêm em versões futuras).

## 16. Roadmap

| Versão | Recurso |
|---|---|
| 0.1 | Relógio, data, brilho ativo/repouso, tela sempre ligada |
| 0.2 | Configurações (brilho, tempo de repouso, modo noturno) |
| 0.3 | Calendário: próximo compromisso, agenda do dia, contagem regressiva |
| 0.4 | Clima: temperatura, condição, cache offline, atualização controlada |
| 0.5 | Layout responsivo (retrato/paisagem) + timer completo com persistência *(esta versão)* |
| 0.6 | Spotify ("Now Playing" + controles) |
| 0.7 / 0.8 | Integração com o Gemini como assistente (sem wake word ou voz própria) |

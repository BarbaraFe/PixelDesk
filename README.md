# PixelDesk

> Nome provisório — fácil de trocar depois (ver seção "Renomear o projeto").

**Versão atual: 0.6**

## 1. O que é

PixelDesk transforma um Samsung Galaxy A11 antigo (sem chip, só no Wi-Fi) em um pequeno
**smart display de mesa**: relógio, data, agenda do dia, clima, timer, brilho adaptativo
— e agora um **media center**, mostrando e controlando o que está tocando no Android.

O app **não** implementa um assistente de voz próprio — o Gemini continua sendo o
assistente do Android. O PixelDesk **não é um novo Spotify** — não faz login, não toca
música sozinho, não tem catálogo. Ele só mostra e controla a reprodução que já está
acontecendo em outro app.

## 2. Media Center — como funciona

```
Gemini / Google Assistant
        ↓ comando de voz
Spotify (ou YouTube Music, ou qualquer player compatível)
        ↓ expõe uma MediaSession
Android MediaSessionManager
        ↓ callbacks (nunca polling)
PixelDesk
        ↓
visualização + controles (play/pause/próxima/anterior)
```

O PixelDesk lê **metadados e estado de reprodução** da sessão de mídia ativa do sistema
— título, artista, álbum, duração, posição, capa — e envia comandos de transporte
(play/pause/next/previous) para ela. Nunca acessa o áudio em si, nunca implementa OAuth
do Spotify, nunca busca músicas.

### Por que `NotificationListenerService`

A forma mais compatível de acessar `MediaSessionManager.getActiveSessions()` — funciona
com qualquer app que exponha uma MediaSession, não só Spotify — é ter um serviço que
estenda `NotificationListenerService` declarado no app. O PixelDesk **não lê nenhuma
notificação** (nenhum callback do serviço é sobrescrito); ele só precisa que esse acesso
especial esteja habilitado para a chamada ao `MediaSessionManager` funcionar. Isso é
diferente de uma permissão de runtime (como a do calendário): é um **acesso especial**
concedido manualmente em **Ajustes → Apps → Acesso especial → Acesso a notificações**,
sem diálogo do sistema — por isso o PixelDesk tem uma linha própria em Configurações
para abrir essa tela e explicar o que está pedindo.

## 3. O que mudou da 0.5.2 para a 0.6

Tudo que a 0.5.2 já fazia continua funcionando sem alteração: timer completo (com o fix
de persistência e o redesign visual), calendário, clima, brilho, orientação, modo
repouso. **Nada foi reescrito.**

Novidades:

- **Bloco de mídia** no modo ATIVO: capa (pixelada/dithered), título, artista, barra de
  progresso, controles ◀◀ ▶/Ⅱ ▶▶.
- **Hierarquia dinâmica**: quando há mídia tocando, ela ganha destaque logo após o
  relógio — as demais informações (compromisso, clima, timer) continuam visíveis, só
  cedem espaço (nunca desaparecem).
- **Layout paisagem dedicado para mídia**: capa grande à esquerda, controles à direita,
  faixa inferior compacta com clima/compromisso/timer — uma composição própria, não uma
  reaproveitação do layout sem mídia.
- **Modo repouso com mídia**: versão mínima (capa pequena + título/artista + posição em
  retrato; uma linha em paisagem).
- **Toque na capa/título abre o app de origem** (ex.: Spotify) — sem obrigar.
- **Artwork em pixel art**: reduzida para uma grade 16×16, com dithering ordenado
  (matriz de Bayer), pintada com as duas cores do sistema — reconhecível, mas na
  estética do PixelDesk, não a imagem original. Processada uma única vez por faixa nova
  (cache de 1 slot), nunca por frame.

## 4. Arquitetura

```
MainActivity              → Window/BrightnessController + launcher de permissão de
                             calendário + Intent de acesso a notificações + orientação +
                             navegação
    ↓
ui/PixelDeskViewModel       → une IdleController + UserPreferences + CalendarRepository +
                               WeatherRepository + TimerRepository + MediaRepository (novo)
ui/Dashboard.kt                → roteador: decide layout (retrato/paisagem) via
                                  LocalConfiguration + desenha o que é comum aos dois
ui/DashboardSections.kt           → CalendarSection, WeatherSection, TimerSection
                                     (preservados) — RetroTextAction reutilizado pela mídia
ui/MediaSection.kt                   → bloco de mídia completo/compacto, barra de
                                        progresso, artwork, placeholder (novo)
ui/DashboardPortrait.kt                 → layout retrato (+ mídia na hierarquia, rolável
                                           quando mídia ativa)
ui/DashboardLandscape.kt                   → layout paisagem (+ composição dedicada para
                                              quando há mídia)
ui/SettingsScreen.kt                          → configurações (+ seção MÍDIA)

brightness/, idle/, clock/, state/, calendar/, weather/, timer/, settings/ (exceto o novo
campo abaixo) → preservados, sem nenhuma alteração nesta versão

media/MediaPlaybackStatus  → enum NO_MEDIA/PAUSED/PLAYING/STOPPED (novo)
media/MediaPlaybackState     → modelo próprio — a UI nunca vê MediaController/
                                MediaMetadata/PlaybackState do Android diretamente (novo)
media/MediaFormat               → cálculo puro de posição ao vivo + formatação MM:SS,
                                   testável sem Android (novo)
media/MediaNotificationListenerService → serviço "vazio", só concede o acesso (novo)
media/MediaRepository              → único ponto de acesso à mídia do sistema; callbacks
                                      de MediaController.Callback, nunca polling (novo)
media/ArtworkProcessor                → dithering leve da capa, sem depender de UI (novo)
```

`MediaFormat.computeLivePosition` segue o mesmo princípio já usado no timer
(`TimerController`): a posição nunca é um contador que soma sozinho — é sempre
recalculada a partir de um timestamp absoluto (`positionUpdatedAtMillis`), então
funciona corretamente mesmo com a tela bloqueada, o app em background, ou a Activity
recriada.

## 5. Permissões e privacidade

Nenhuma `<uses-permission>` nova foi adicionada — acesso a notificações é um acesso
especial, não uma permissão de manifest. O PixelDesk:

- **Não acessa áudio, microfone nem câmera.**
- **Não lê o conteúdo de notificações** — o serviço existe só para habilitar a consulta
  de sessões de mídia; nenhum método de leitura de notificação é implementado.
- **Não implementa OAuth, login ou API própria do Spotify.**
- **Não envia nenhum dado a servidores externos** — tudo fica no aparelho.
- **Não faz analytics.**
- Se o acesso não for concedido, ou se qualquer chamada ao sistema falhar, o dashboard
  simplesmente não mostra o bloco de mídia — nunca quebra o app (`try/catch` ao redor de
  toda chamada ao `MediaSessionManager`).

## 6. Requisitos

- Conta GitHub.
- Acesso a [GitHub Codespaces](https://github.com/features/codespaces) (ou outro
  ambiente Linux em nuvem com Java 17 instalado/instalável).
- Um celular Android com "Instalar apps de fontes desconhecidas" habilitado.

## 7. Renomear o projeto

Continua igual: edite `AppConfig.APP_NAME` e `strings.xml` → `app_name`.

## 8. Como usar a mídia

1. Abra **⚙ Configurações → MÍDIA → ACESSO** e toque para conceder o acesso a
   notificações (abre a tela do sistema Android).
2. Toque no PixelDesk para habilitar o "PixelDesk Media" na lista.
3. Volte ao PixelDesk. Toque em qualquer app compatível (Spotify, YouTube Music) e toque
   em play — ou peça pelo Gemini/Google Assistant.
4. O bloco de mídia aparece automaticamente assim que a sessão fica ativa.
5. Toque em ◀◀/▶▶/Ⅱ para controlar; toque na capa ou no título para abrir o app de
   origem.

## 9. Como usar o timer / orientação

Ver seções 6/7 do histórico de versões anteriores (preservadas sem alteração): timer via
"DEFINIR TIMER" → HORAS/MINUTOS/SEGUNDOS → APLICAR; orientação em
Configurações → ORIENTAÇÃO.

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
   automaticamente; configurações, timer em andamento e acesso a notificações (se já
   concedido) são preservados.

## 14. Como testar

Testes unitários (lógica de mídia, timer, agenda, idle, brilho, clima — sem emulador):

```bash
./gradlew test
```

Testes instrumentados (UI e persistência real; precisam de emulador/dispositivo):

```bash
./gradlew connectedAndroidTest
```

Cobertura adicionada na 0.6:

- `MediaFormatTest`: formatação MM:SS; posição congelada quando PAUSADA; posição avança
  corretamente quando PLAYING (inclusive com velocidade de reprodução ≠ 1x); nunca
  ultrapassa a duração total; nunca fica negativa.
- `MediaPlaybackStateTest`: `isAvailable`/`isPlaying` para cada status; título ausente
  não quebra o modelo.
- `DashboardUiTest`: sem mídia não mostra nenhum controle; mídia tocando mostra
  título/artista/controles; título ausente mostra "MÍDIA DESCONHECIDA"; tocar em
  play/pause e no título chamam os callbacks certos.
- `SettingsScreenUiTest`: status de acesso de mídia aparece corretamente; tocar quando
  não autorizado chama o callback de pedir acesso.

**Nota sobre `MediaRepository`/`MediaNotificationListenerService`**: assim como
`CalendarManager` e `WeatherService` nas versões anteriores, essas classes dependem
diretamente do Android (`MediaSessionManager`, `MediaController`) e não têm teste
unitário JVM dedicado — os caminhos de detecção/callbacks reais são cobertos pelo
checklist manual abaixo.

### Checklist de teste manual no Galaxy A11

- [ ] Abrir o PixelDesk → confirmar dashboard normal (sem bloco de mídia).
- [ ] Conceder acesso a notificações em Configurações → MÍDIA.
- [ ] Abrir o Spotify e iniciar uma música.
- [ ] Voltar ao PixelDesk → confirmar que a mídia é detectada.
- [ ] Confirmar título, artista e capa (pixelada).
- [ ] Confirmar que a barra de progresso avança.
- [ ] Tocar em Ⅱ (pausar) → confirmar que pausa no Spotify.
- [ ] Tocar em ▶ → confirmar que retoma.
- [ ] Tocar em ▶▶ → confirmar próxima faixa.
- [ ] Tocar em ◀◀ → confirmar faixa anterior.
- [ ] Tocar na capa/título → confirmar que abre o Spotify.
- [ ] Girar o aparelho com música tocando → confirmar layout paisagem dedicado, sem
      parar a música nem perder o progresso.
- [ ] Entrar em repouso com música tocando → confirmar versão mínima visível.
- [ ] Tocar na tela → confirmar brilho ativo restaurado.
- [ ] Confirmar que o timer continua funcionando independente da mídia.
- [ ] Confirmar que o calendário continua funcionando independente da mídia.
- [ ] Confirmar que o clima continua funcionando independente da mídia.
- [ ] Pausar a música no próprio Spotify (fora do PixelDesk) → confirmar que o PixelDesk
      reflete a pausa.
- [ ] Fechar o Spotify por completo → confirmar que o dashboard volta ao normal (sem
      player vazio).
- [ ] Fechar e reabrir o PixelDesk com música tocando → confirmar detecção imediata.

## 15. Limitações da versão 0.6

- Sem histórico de faixas reproduzidas, sem fila, sem shuffle/repeat — só o que a própria
  MediaSession expõe (metadados + play/pause/next/previous).
- A qualidade da detecção depende do que cada app expõe via MediaSession; alguns players
  podem não fornecer capa, duração ou posição — o PixelDesk trata cada campo ausente
  individualmente, nunca quebra por isso.
- Sem múltiplas sessões simultâneas: se mais de um app estiver com sessão ativa, o
  PixelDesk mostra a primeira encontrada.
- Sem Spotify OAuth, Web API, playlists, busca, streaming ou recomendações — e não estão
  planejados, por design (ver seção 1).
- Sem e-mail, Gemini ou IA própria (vêm em versões futuras).

## 16. Roadmap

| Versão | Recurso |
|---|---|
| 0.1 | Relógio, data, brilho ativo/repouso, tela sempre ligada |
| 0.2 | Configurações (brilho, tempo de repouso, modo noturno) |
| 0.3 | Calendário: próximo compromisso, agenda do dia, contagem regressiva |
| 0.4 | Clima: temperatura, condição, cache offline, atualização controlada |
| 0.5 / 0.5.1 / 0.5.2 | Layout responsivo, timer completo, redesign visual |
| 0.6 | Media Center: MediaSession, controles, artwork pixelada *(esta versão)* |
| 0.7 / 0.8 | Integração com o Gemini como assistente (sem wake word ou voz própria) |

# PixelDesk

**1.0.0-rc2 · versão candidata validada no Samsung Galaxy A11 pela mantenedora**

PixelDesk é um projeto Android pessoal que transforma um celular antigo em um smart display de mesa, combinando uma estética retrofuturista com práticas de qualidade de software e integração contínua.

### Painel e tarefas

O ponto laranja percorre a órbita do relógio uma vez por hora e marca os minutos.
O painel fica fixo em ambas as orientações. A faixa de mídia fica no rodapé.
Toque na agenda para ver os demais eventos. Use as setas para trocar de página.
Em Configurações, escolha o fundo, ative/desative o mascote P.I.X. e o modo imersivo em Aparência; escolha as fontes da agenda em Calendários. O gesto da borda exibe temporariamente as barras do Android.
O app lê calendários disponíveis no Android e guarda a seleção localmente.
Cadastre categorias em Categorias. Ao renomear uma categoria, as tarefas são
atualizadas. Ao removê-la, as tarefas ficam sem categoria.

Toque em TAREFAS para abrir a semana, nas setas para mudar de
semana e no dia para selecionar a data. Use + Tarefa para cadastrar uma atividade
com categoria opcional e repetição semanal. Toque no título dentro da semana
para editar ou excluir. A conclusão vale só para a data marcada. A edição e a
exclusão de uma série valem para todas as ocorrências. Os dados ficam no aparelho,
separados do calendário. Desinstalar o app pode apagar as tarefas.

### GitHub Actions

O fluxo compila o APK debug e o APK de testes, executa os testes JVM, o Android Lint
e uma seleção de testes instrumentados no emulador. O artefato PixelDesk-debug só é
publicado após todas essas etapas passarem. Baixe-o em Artifacts na execução aprovada. Antes
de gerar o APK, configure a variável de repositório SPOTIFY_CLIENT_ID em
Settings → Secrets and variables → Actions → Variables. Use apenas o Client ID
público. O endereço de retorno padrão é `pixeldesk://spotify/callback`.
Sem a variável, use Configurações → Spotify → Client ID do Spotify → Salvar ID no aparelho.
Em seguida toque em Conectar Spotify. Nunca informe o Client Secret.
O APK debug usa assinatura de teste e pode ser incompatível com a instalação atual.
Para atualizar preservando dados, gere o APK com a mesma chave da versão instalada.
Nos PRs para main, nos pushes em main e na execução manual, o CI testa relógio, tarefas,
mídia e configurações em um emulador, além do painel claro/escuro em retrato e paisagem.
O artefato `testes-android` contém os relatórios de execução e os logs do emulador;
`PixelDesk-telas` contém as quatro capturas com dados simulados. A integração real
com o Spotify e o comportamento no Galaxy A11 são validados manualmente; a mantenedora
confirmou a aprovação da RC2 no aparelho. Os testes em emulador não substituem essa validação.

## 1. O que é

PixelDesk transforma um Samsung Galaxy A11 antigo (sem chip, só no Wi-Fi) em um pequeno
**smart display de mesa**: relógio, data, agenda do dia, clima, timer, brilho adaptativo
e um media center que mostra e controla o que está tocando no Spotify.

O PixelDesk **não é um novo Spotify** — não faz busca, não tem
playlists, não toca música sozinho. Ele só mostra e controla, via Spotify Web API, a
reprodução que já está acontecendo na conta conectada.

## 2. Histórico — 0.6 FIX

A 0.6 original tentou mostrar a mídia usando `NotificationListenerService` (acesso a
notificações do Android) para ler qualquer player via `MediaSessionManager`. **Esse
componente causou problemas de instalação no Galaxy A11** — o APK só voltou a instalar
depois de removê-lo do manifest. Esta versão:

1. **Remove por completo** essa abordagem (nenhum `NotificationListenerService`,
   `MediaNotificationListenerService` ou `BIND_NOTIFICATION_LISTENER_SERVICE` existe mais
   no projeto — confirmado na seção 4 abaixo).
2. Substitui por integração direta com a **Spotify Web API**, usando OAuth
   *Authorization Code with PKCE* — sem Client Secret no APK, tokens sempre
   criptografados.
3. Corrige cortes de layout em paisagem, redesenha os controles do timer sem caixas, e
   prepara o relógio para a matriz de pixels da seção 8.

## 3. Como o Media Center funciona agora

```
Spotify (reprodução na conta conectada)
        ↕ Spotify Web API (estado e comandos de reprodução)
SpotifyMediaProvider
        ↕
MediaRepository
        ↕
PixelDesk UI
```

O PixelDesk lê **metadados e estado de reprodução** direto da conta Spotify conectada —
título, artista, álbum, duração, progresso, capa (por URL) — e envia comandos de
transporte. Nunca acessa notificações, nunca acessa áudio, nunca implementa scraping ou
API privada.

## 4. Auditoria — NotificationListenerService removido

Conferido explicitamente nesta versão, no projeto inteiro:

| Componente | Presente? |
|---|---|
| `NotificationListenerService` | **Não** |
| `MediaNotificationListenerService` | **Não** (arquivo excluído) |
| `android.permission.BIND_NOTIFICATION_LISTENER_SERVICE` | **Não** |
| `android.service.notification.NotificationListenerService` (intent-filter) | **Não** |
| `MediaSessionManager` / `StatusBarNotification` | **Não** |

O `AndroidManifest.xml` final não declara nenhum `<service>` — só a `<activity>` única do
app (`MainActivity`), com um `<intent-filter>` novo para receber o retorno do login do
Spotify (deep link `pixeldesk://spotify/callback`), e as permissões normais já existentes
desde versões anteriores (`READ_CALENDAR`, `INTERNET`, `ACCESS_NETWORK_STATE`).

## 5. Autenticação Spotify — Authorization Code with PKCE

```
PixelDesk gera code_verifier (aleatório)
        ↓
code_challenge = BASE64URL(SHA-256(code_verifier))
        ↓
Abre o navegador em accounts.spotify.com/authorize (com o code_challenge)
        ↓
Usuária faz login no Spotify (fora do app)
        ↓
Spotify redireciona para pixeldesk://spotify/callback?code=...&state=...
        ↓
PixelDesk troca code + code_verifier por access_token + refresh_token
        ↓
Tokens salvos em EncryptedSharedPreferences (nunca texto simples)
```

**Por que PKCE, e não o fluxo tradicional com Client Secret**: o PixelDesk é um app
móvel público — qualquer Client Secret embutido no APK poderia ser extraído por
engenharia reversa. PKCE existe exatamente para eliminar essa necessidade: o
`code_verifier` é gerado e usado uma única vez, por sessão de login, e nunca sai do
aparelho até o passo de troca (feito direto com o Spotify via HTTPS).

**Scopes usados** (mínimo necessário):
- `user-read-playback-state` e `user-read-currently-playing` — ler o que está tocando.
- `user-modify-playback-state` — os controles (play/pause/next/previous).

**Segurança dos tokens**: `SpotifyTokenRepository` usa
`androidx.security:security-crypto` (`EncryptedSharedPreferences`) — nunca DataStore
comum (não criptografado), nunca log, nunca aparecem em mensagem de erro.

## 6. Configurar seu próprio app Spotify

1. Acesse [developer.spotify.com/dashboard](https://developer.spotify.com/dashboard) e
   crie um app.
2. Em **Redirect URIs**, cadastre exatamente: `pixeldesk://spotify/callback`
3. Copie o **Client ID** (não existe Client Secret a configurar — PKCE não usa nenhum).
4. Na raiz do projeto, copie `local.properties.example` para `local.properties` e
   preencha:
   ```properties
   SPOTIFY_CLIENT_ID=seu_client_id_aqui
   SPOTIFY_REDIRECT_URI=pixeldesk://spotify/callback
   ```
5. `local.properties` já está no `.gitignore` — nunca é commitado.

Como alternativa, informe o Client ID público em Configurações no aparelho.

## 7. Atualização de mídia

O painel consulta o estado ao entrar em primeiro plano e ao conectar. Quando a
resposta não traz título ou volta com 403, tenta também /me/player/currently-playing.
O intervalo normal é de oito segundos com faixa e dez sem faixa. A tela distingue
uma conta conectada sem reprodução de falha de rede, acesso negado e limite de
requisições. Ao receber 429, respeita Retry-After. O polling para em segundo plano.

## 8. Relógio

PixelClock desenha quatro dígitos de 5 × 7 células com dois pontos em âmbar.
A largura disponível define a escala. O horário completo continua acessível ao
leitor de tela. Não é necessário instalar fontes.

## 9. O que mudou da 0.6 para a 0.6 FIX

Preservado sem alteração: relógio, data, calendário, próximo compromisso, agenda, clima
(cache, offline, atualização), timer completo (definir/aplicar/pausar/continuar/
reiniciar/cancelar/finalizar/persistir/restaurar), brilho, modo ativo/repouso,
orientação, tela sempre ligada.

Alterado:

- **Mídia**: `MediaSessionManager`/`NotificationListenerService` → Spotify Web API (OAuth
  PKCE). Ver seções 2–7.
- **Artwork**: agora carregada por URL via Coil (antes vinha como `Bitmap` da
  MediaSession) — cache e crossfade prontos da biblioteca; a transformação pixel-art da
  capa foi propositalmente adiada (prioridade era estabilidade, não estética, nesta
  correção).
- **Layout paisagem**: o bloco de clima em modo compacto e a tela de criar timer ganharam
  ajustes de espaçamento para nada ficar cortado (herdado da 0.5.2, preservado aqui).
- **Timer** mantém a tipografia legível do sistema. Só o relógio usa dígitos pixelados.
- **Configurações**: seção MÍDIA (acesso a notificações) → seção SPOTIFY
  (conectar/desconectar).

## 10. Arquitetura

```
MainActivity              → Window/BrightnessController + launcher de permissão de
                             calendário + deep link do Spotify (onNewIntent) + orientação
    ↓
ui/PixelDeskViewModel       → une IdleController + UserPreferences + CalendarRepository +
                               WeatherRepository + TimerRepository + SpotifyAuthManager +
                               MediaRepository(SpotifyMediaProvider)
ui/Dashboard.kt, DashboardPortrait.kt, DashboardLandscape.kt → painel responsivo
ui/PixelClock.kt                  → relógio desenhado em matriz de pixels
ui/MediaSection.kt                → bloco de mídia (Coil para capa por URL)
ui/Planner.kt, planner/DeskTask.kt → planner semanal, categorias e recorrência
ui/SettingsScreen.kt              → aparência, calendários e Spotify
ui/theme/                         → temas claro/escuro e tipografia

brightness/, idle/, clock/, state/, calendar/, weather/, timer/, settings/ → preservados,
                                                                              sem alteração

media/MediaPlaybackStatus  → NO_MEDIA/LOADING/PLAYING/PAUSED/ERROR (ERROR e LOADING são
                              novos — refletem uma fonte baseada em rede, não mais uma
                              MediaSession local)
media/MediaPlaybackState     → artworkUrl (era Bitmap); progressMillis/progressUpdatedAtMillis
                                (renomeados de position*)
media/MediaProvider             → interface (nova) — abstrai a fonte de mídia
media/MediaRepository              → agora só delega a um MediaProvider (bem mais simples)
media/MediaFormat                     → cálculo de posição ao vivo (preservado, campos renomeados)

spotify/SpotifyAuthState    → NOT_CONNECTED/CONNECTING/CONNECTED/TOKEN_EXPIRED/ERROR (novo)
spotify/SpotifyPkce           → geração pura de code_verifier/code_challenge/URL (novo,
                                 testável em JVM puro)
spotify/SpotifyConfig            → lê Client ID/Redirect URI do BuildConfig (novo)
spotify/SpotifyTokenRepository      → tokens em EncryptedSharedPreferences (novo)
spotify/SpotifyApiService              → HTTP cru: token exchange, /me/player, controles (novo)
spotify/SpotifyAuthManager                → orquestra o fluxo PKCE completo (novo)
spotify/SpotifyMediaProvider                 → implementa MediaProvider, faz o polling (novo)
```

`SpotifyPkce` segue o mesmo princípio de `AgendaState`/`TimerController`: lógica pura,
sem Android, testável isoladamente — inclusive a parte mais sensível (geração de
segredo/challenge) tem cobertura direta.

## 11. Permissões e privacidade

Nenhuma `<uses-permission>` nova nesta correção (as existentes — calendário, internet —
já vinham de versões anteriores). O PixelDesk:

- **Não lê notificações** — o mecanismo que fazia isso foi removido por completo.
- **Não acessa áudio, microfone nem câmera.**
- Só acessa, do Spotify, o que a usuária autorizou explicitamente no OAuth (estado de
  reprodução, metadados, capa, controles de transporte) — nunca histórico completo,
  playlists ou dados de outras contas.
- **Não envia dados a servidores próprios** — consulta os serviços externos necessários
  (Spotify e Open-Meteo). O clima usa a cidade escolhida nas configurações, sem solicitar
  a localização do aparelho.
- **Não faz analytics.**
- Se a conexão falhar ou expirar, o dashboard volta ao normal — nunca quebra.

## 12. Requisitos

- Android 7.0 (API 24) ou superior para instalar o app; a RC2 foi validada no Galaxy A11.
- Para compilar: Java 17, Android SDK 34 e o Gradle Wrapper do projeto. É possível usar
  Android Studio, [GitHub Codespaces](https://github.com/features/codespaces) ou outro ambiente compatível.
- Para instalar o APK fora da loja, autorize a instalação de apps desconhecidos para o aplicativo
  que abrirá o arquivo.
- Para conectar o Spotify, configure seu app no Developer Dashboard (ver seção 6).

## 13. Renomear o projeto

Continua igual: edite `AppConfig.APP_NAME` e `strings.xml` → `app_name`.

## 14. Como usar

**Spotify**: Configurações → SPOTIFY → CONECTAR SPOTIFY → faça login no navegador →
volta automaticamente ao PixelDesk. Toque em ◀◀/▶▶/Ⅱ para controlar; toque na
capa/título para abrir o Spotify.

**Timer / Orientação**: sem mudanças — ver o fluxo DEFINIR TIMER → HORAS/MINUTOS/
SEGUNDOS → APLICAR, e Configurações → ORIENTAÇÃO.

## 15. Como abrir o projeto (sem notebook, via Codespaces)

1. Crie (ou reutilize) um repositório no GitHub com este código.
2. No repositório, clique em **Code → Codespaces → Create codespace on main**.
3. Aguarde o Codespace abrir (ambiente Ubuntu com VS Code no navegador).

## 16. Configurar o ambiente dentro do Codespace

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

**Antes de compilar**: configure `local.properties` com seu Client ID do Spotify (seção
6) — sem isso o app ainda compila, configure o Client ID no aparelho antes de conectar.

## 17. Compilar

```bash
./gradlew clean
./gradlew test
./gradlew assembleDebug
```

O APK de debug é gerado em:

```
app/build/outputs/apk/debug/app-debug.apk
```

## 18. Instalar no Galaxy A11

1. Baixe `app/build/outputs/apk/debug/app-debug.apk` do Codespace.
2. No A11: **Ajustes → Segurança → Instalar apps desconhecidos** → habilite para o app
   usado para abrir o APK.
3. Abra o arquivo baixado e confirme a instalação. A atualização mantém os dados locais
   quando o APK usa o mesmo identificador e a mesma chave de assinatura da instalação anterior.
   Se as assinaturas forem diferentes, não desinstale sem avaliar a perda de dados.
   Uma conexão Spotify feita na 0.6 original pode exigir nova autenticação.

## 19. Como testar

```bash
./gradlew test                    # SpotifyPkceTest, MediaFormatTest, TimerControllerTest, etc.
./gradlew connectedAndroidTest    # UI (precisa de emulador/dispositivo)
```

Cobertura adicionada/ajustada na 0.6 FIX:

- `SpotifyPkceTest`: tamanho/alfabeto do `code_verifier`, determinismo do
  `code_challenge`, ausência de padding Base64, URL de autorização contém os parâmetros
  certos e **nunca** `client_secret`, entropia do `state`.
- `MediaFormatTest`/`MediaPlaybackStateTest`: atualizados para os campos renomeados
  (`progressMillis`/`progressUpdatedAtMillis`) e os novos estados LOADING/ERROR.
- `DashboardUiTest`: além dos testes já existentes de mídia, cobre os estados
  "CARREGANDO..." e "MÍDIA TEMPORARIAMENTE INDISPONÍVEL" sem quebrar o resto do
  dashboard.
- `SettingsScreenUiTest`: seção SPOTIFY em cada estado (conectado, não conectado, sessão
  expirada), conectar/desconectar.

Na versão candidata, `SpotifyPlaybackTest` verifica a leitura de uma resposta simulada,
a consulta alternativa e o tratamento de respostas vazias, 401 e 429. `DeskTaskTest`
verifica as datas de recorrência e conclusão. `PixelClockTest` cobre a largura em tela estreita.
A autenticação e os controles são validados com a conta real em testes manuais; a mantenedora confirmou a validação da RC2 no Galaxy A11.

### Checklist de regressão manual no Galaxy A11

Use o roteiro abaixo para validar futuras alterações no aparelho real. A RC2 foi aprovada pela mantenedora.

- [ ] Girar em modo ativo e em repouso com fonte normal e ampliada. Conferir os quatro dígitos e acesso aos controles.
- [ ] Criar tarefa semanal, concluir hoje e validar a próxima semana após reabrir o app. Editar e excluir a série.
- [ ] Conectar sem faixa ativa, começar pelo outro dispositivo na mesma conta e conferir capa, artista e progresso.
- [ ] Testar pausa, retomada e troca de faixa. Desconectar e verificar que o painel some.
- [ ] Desligar e religar o Wi-Fi, sair e voltar ao app, validar recuperação da reprodução.

- [ ] Instalar o APK — **confirmar que instala normalmente** (era o problema da 0.6
      original).
- [ ] Abrir o PixelDesk → confirmar dashboard normal.
- [ ] Configurações → SPOTIFY → CONECTAR SPOTIFY → fazer login → confirmar volta
      automática ao PixelDesk.
- [ ] Abrir o Spotify, tocar uma música, voltar ao PixelDesk → confirmar detecção,
      título, artista, capa, progresso.
- [ ] Tocar em Ⅱ/▶/▶▶/◀◀ → confirmar que os comandos chegam ao Spotify.
- [ ] Tocar na capa/título → confirmar que abre o Spotify.
- [ ] Girar o aparelho → confirmar layout horizontal sem nenhum elemento cortado.
- [ ] Voltar para vertical → confirmar layout normal.
- [ ] Entrar em repouso com música tocando → confirmar versão mínima.
- [ ] Desconectar a internet → confirmar que o app não quebra (mostra estado de erro,
      dashboard continua funcionando).
- [ ] Confirmar timer, calendário, clima e brilho funcionando normalmente durante tudo
      isso.
- [ ] Configurações → SPOTIFY → DESCONECTAR → confirmar volta a "NÃO CONECTADO".

## 20. Limitações

- A transformação pixel-art/dithered da artwork foi **propositalmente adiada** —
  prioridade desta correção era estabilidade, não estética (a capa aparece normal,
  levemente dessaturada).
- Sem múltiplas contas Spotify simultâneas.
- Requer Spotify Premium para os controles de reprodução funcionarem em todos os
  dispositivos (limitação da própria Web API, não do PixelDesk) — quando um comando não
  é aceito, o painel mostra uma mensagem temporária.
- Sem OAuth automático se o Client ID não for configurado (ver seção 6) — nesse caso a
  seção SPOTIFY mostra "ERRO AO CONECTAR".

## 21. Roadmap

| Versão | Recurso |
|---|---|
| 0.1 – 0.5.2 | Relógio, calendário, clima, timer, layout responsivo, redesign visual |
| 0.6 | Media Center (versão original, com NotificationListenerService — descontinuada) |
| 0.6 FIX | Spotify Web API (OAuth PKCE), remoção do NotificationListenerService, fix de layout, fonte pixelada  |
| 1.0.0-rc2 (atual) | Planner semanal, categorias, calendário selecionável, painel fixo em retrato e paisagem, temas claro/escuro, mascote opcional, modo imersivo, relógio em matriz de pixels, revisão do Spotify e CI |


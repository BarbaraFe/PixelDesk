# PixelDesk

> Nome provisório — fácil de trocar depois (ver seção "Renomear o projeto").

**Versão atual: 0.2**

## 1. O que é

PixelDesk transforma um Samsung Galaxy A11 antigo (sem chip, só no Wi-Fi) em um pequeno
**smart display de mesa**: um painel sempre ligado com relógio, data, controle de brilho
e, no futuro, agenda, clima, timer, Spotify e integração com o Gemini.

O app **não** implementa um assistente de voz próprio — o Gemini continua sendo o
assistente do Android. O PixelDesk é só a interface visual e o controlador de
comportamento da tela.

## 2. Objetivo

Ter um dispositivo dedicado de mesa, com aparência de e-reader/terminal retrô/relógio
digital antigo, confortável para ficar ligado e visível por várias horas.

## 3. O que mudou da 0.1 para a 0.2

A 0.1 já implementava tela sempre ligada, relógio, data, controle de brilho, modo
ativo/repouso, detecção de toque e a interface retrô inicial — **tudo isso continua
funcionando exatamente como antes**, sem alteração de comportamento numa instalação
nova (os valores padrão são os mesmos).

Novidades da 0.2:

- **Tela de configurações**, acessível por um ícone de engrenagem (⚙) discreto no canto
  superior direito, visível apenas no modo ATIVO.
- **Brilho ativo configurável** (10%–100%, era fixo em 100%).
- **Brilho de repouso configurável** (1%–30%, era fixo em 8%).
- **Tempo de inatividade configurável** (15s / 30s / 1min / 2min / 5min / 10min, era fixo
  em 30s).
- **Persistência** de tudo isso via DataStore Preferences — sobrevive a fechar o app,
  recriar a Activity e reiniciar o aparelho.
- **Modo noturno**: quando ligado, reduz o brilho ativo e o de repouso pela metade entre
  22:00 e 07:00 (horário fixo nesta versão, pensado para ser fácil de ajustar depois).
- Pequenos ajustes visuais: linha divisória fina entre o relógio e o bloco de status no
  modo ATIVO, reforçando a diferença para o modo REPOUSO (que continua minimalista).

## 4. Arquitetura

```
MainActivity              → cria a Window/BrightnessController, desenha Dashboard ou SettingsScreen
ui/PixelDeskViewModel     → une IdleController + UserPreferences + modo noturno num único estado de UI
ui/Dashboard.kt           → tela principal (modo ATIVO e modo REPOUSO)
ui/SettingsScreen.kt      → tela de configurações (nova na 0.2)
ui/RetroSlider.kt         → slider de blocos desenhado à mão (nova na 0.2)
ui/theme/                 → paleta, tipografia, tema Compose (preservado da 0.1)

brightness/BrightnessController → brilho no nível da Window (preservado, sem alteração)
idle/IdleController              → estado ATIVO/REPOUSO por inatividade (preservado; ganhou
                                    tempo de repouso configurável em runtime)
clock/ClockState                 → hora/data local reativas (preservado)
state/DeviceState                → enum ATIVO / REPOUSO (preservado)
config/AppConfig                 → valores padrão e limites (antes eram fixos)

settings/UserSettings            → modelo de dados das preferências (novo)
settings/UserPreferences         → persistência via DataStore Preferences (novo)
settings/NightMode               → janela de horário noturno + fatores de brilho (novo)
```

`IdleController` e `BrightnessController` continuam sem conhecer Compose, Android ou de
onde vem a configuração — por isso seguem fáceis de testar isoladamente.

## 5. Requisitos

- Conta GitHub.
- Acesso a [GitHub Codespaces](https://github.com/features/codespaces) (ou outro ambiente
  Linux em nuvem com Java 17 instalado/instalável).
- Um celular Android com "Instalar apps de fontes desconhecidas" habilitado.

Não é necessário Android Studio local — o projeto é 100% Gradle.

## 6. Renomear o projeto

Continua igual à 0.1: edite `AppConfig.APP_NAME` (texto na tela) e `strings.xml` →
`app_name` (nome do ícone/launcher). Alterar `applicationId`/pacote é opcional.

## 7. Como usar as configurações

Toque no ícone ⚙ no canto superior direito (só aparece no modo ATIVO) para abrir a tela
de configurações:

- **BRILHO ATIVO** / **BRILHO REPOUSO**: arraste o dedo sobre a barra de blocos para
  ajustar. A mudança é aplicada imediatamente.
- **TEMPO DE REPOUSO**: toque no valor para avançar para a próxima opção
  (15s → 30s → 1min → 2min → 5min → 10min → volta para 15s).
- **MODO NOTURNO**: toque para alternar entre LIGADO e DESLIGADO.

Toque em "← CONFIGURAÇÕES" para voltar ao painel principal.

Todas as alterações são salvas automaticamente — não há botão "salvar".

## 8. Como abrir o projeto (sem notebook, via Codespaces)

1. Crie (ou reutilize) um repositório no GitHub com este código.
2. No repositório, clique em **Code → Codespaces → Create codespace on main**.
3. Aguarde o Codespace abrir (ambiente Ubuntu com VS Code no navegador).

## 9. Configurar o ambiente dentro do Codespace

Se o ambiente ainda não tiver Java/Gradle/Android SDK (primeira vez), rode uma vez:

```bash
# Java 17
sudo apt-get update && sudo apt-get install -y openjdk-17-jdk unzip

# Gradle via SDKMAN
curl -s "https://get.sdkman.io" | bash
source "$HOME/.sdkman/bin/sdkman-init.sh"
sdk install gradle 8.4

# Android command-line tools (SDK)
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

Se o wrapper (`gradlew`) ainda não existir no projeto, gere-o uma vez (precisa de
internet, que o Codespace tem):

```bash
cd pixeldesk  
gradle wrapper --gradle-version 8.4 --distribution-type bin
```

A partir daí, use sempre `./gradlew`.

## 10. Compilar

```bash
./gradlew assembleDebug
```

O APK de debug é gerado em:

```
app/build/outputs/apk/debug/app-debug.apk
```

## 11. Baixar o APK e instalar no Galaxy A11

Igual à 0.1:

1. No Codespace, baixe `app/build/outputs/apk/debug/app-debug.apk`.
2. No A11, habilite **Ajustes → Segurança → Instalar apps desconhecidos**.
3. Abra o arquivo baixado e confirme a instalação.
4. Abra o app **PixelDesk**. A versão anterior é substituída automaticamente e as
   configurações antigas são preservadas.

## 12. Como testar

Testes unitários (lógica de `IdleController`, `AppConfig` e `NightMode`, sem emulador):

```bash
./gradlew test
```

Testes instrumentados (`Dashboard`, `SettingsScreen` e persistência real do
`UserPreferences`; precisam de emulador ou dispositivo conectado):

```bash
./gradlew connectedAndroidTest
```

Cobertura adicionada na 0.2:

- `IdleControllerTest`: alteração imediata do tempo ATIVO e nenhuma alteração em REPOUSO.
- `BrightnessConfigTest`: valores padrão e limites.
- `NightModeTest`: janela 22:00–07:00.
- `UserPreferencesTest`: salvamento e persistência entre sessões.
- `SettingsScreenUiTest`: valores exibidos e callbacks dos controles.
- `DashboardUiTest`: engrenagem no modo ATIVO e ausência no modo REPOUSO.

## 13. Calendário na versão 0.3

- Na primeira abertura, o app solicita a permissão de leitura do calendário do Android.
- A agenda mostra eventos de hoje, incluindo eventos recorrentes e compromissos de dia inteiro.
- O Dashboard exibe o evento em andamento ou o próximo compromisso e abre a agenda completa ao tocar em `ABRIR AGENDA`.
- A integração lê apenas o Calendar Provider local; o Google Agenda precisa estar sincronizado no aparelho.

## 14. Limitações da versão 0.3

- Sem integração direta com a API do Google Agenda, clima, Spotify ou Gemini.
- Modo noturno usa fator e horário fixos em código.
- Sem serviço em background: funciona com o app aberto em primeiro plano.

## 15. Roadmap

| Versão | Recurso |
|---|---|
| 0.1 | Relógio, data, brilho ativo/repouso, tela sempre ligada |
| 0.2 | Configurações de brilho, tempo até repouso e modo noturno *(esta versão)* |
| 0.3 | Google Agenda *(esta versão)* |
| 0.4 | Clima |
| 0.5 | Timer |
| 0.6 | Spotify |
| 0.7 / 0.8 | Integração com o Gemini como assistente |

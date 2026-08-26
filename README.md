# PixelDesk

> Nome provisório — fácil de trocar depois (ver seção "Renomear o projeto" abaixo).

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

## 3. Arquitetura

```
MainActivity          → conecta tudo, não tem lógica de negócio
    ↓
ui/Dashboard.kt        → UI (modo ATIVO e modo REPOUSO)
ui/theme/               → paleta, tipografia, tema Compose

brightness/BrightnessController → brilho no nível da Window (não altera o brilho global)
idle/IdleController              → estado ATIVO/REPOUSO por inatividade (testável isoladamente)
clock/ClockState                 → hora/data local reativas
state/DeviceState                → enum ATIVO / REPOUSO
config/AppConfig                 → constantes centrais (nome do app, tempos, brilhos)
```

`IdleController` e `BrightnessController` não conhecem Compose nem UI — por isso dá para
testá-los sem instrumentação (ver seção Testes).

## 4. Requisitos

- Conta GitHub.
- Acesso a [GitHub Codespaces](https://github.com/features/codespaces) (ou outro ambiente
  Linux em nuvem com Java 17 instalado/instalável).
- Um celular Android com "Instalar apps de fontes desconhecidas" habilitado, para
  instalar o APK depois.

Não é necessário Android Studio local — o projeto é 100% Gradle.

## 5. Renomear o projeto

Se decidir trocar o nome "PixelDesk" por outro nome, os únicos lugares a editar são:

- `AppConfig.APP_NAME` (texto mostrado na tela).
- `strings.xml` → `app_name` (nome do ícone/launcher).
- Opcionalmente `applicationId`/`namespace` no `app/build.gradle.kts` e no
  `package` dos arquivos `.kt`, se quiser mudar o identificador do pacote também
  (não é obrigatório).

## 6. Como abrir o projeto (sem notebook, via Codespaces)

1. Crie um repositório novo no GitHub (ex.: `pixeldesk`).
2. Faça upload de todos os arquivos deste projeto para o repositório (pela interface web
   do GitHub: "Add file" → "Upload files", ou via `git` se preferir).
3. No repositório, clique em **Code → Codespaces → Create codespace on main**.
4. Aguarde o Codespace abrir (ambiente Ubuntu com VS Code no navegador).

## 7. Configurar o ambiente dentro do Codespace

O Codespace padrão não vem com Android SDK/Gradle prontos. Rode isto no terminal do
Codespace (uma vez só):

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

Este projeto **não inclui** o wrapper binário do Gradle (`gradlew`/`gradlew.bat` e
`gradle-wrapper.jar`), pois eles não podem ser gerados sem acesso à internet no ambiente
onde este código foi escrito. Gere-os uma única vez dentro do Codespace (que tem
internet):

```bash
cd pixeldesk   # pasta raiz do projeto, onde está settings.gradle.kts
gradle wrapper --gradle-version 8.4 --distribution-type bin
```

Isso cria `gradlew`, `gradlew.bat` e `gradle/wrapper/gradle-wrapper.jar` de verdade. A
partir daí, use sempre `./gradlew` (o wrapper garante a mesma versão do Gradle para
qualquer pessoa que abrir o projeto depois).

## 8. Compilar

```bash
./gradlew assembleDebug
```

O APK de debug é gerado em:

```
app/build/outputs/apk/debug/app-debug.apk
```

## 9. Baixar o APK pelo celular

Opções mais simples a partir do Codespace:

- **Pela interface web do Codespace**: na aba "Explorer", clique com o botão direito em
  `app/build/outputs/apk/debug/app-debug.apk` → "Download".
- **Enviando para o próprio repositório** (temporariamente) e baixando pelo app do
  GitHub no celular.
- **Por um serviço de transferência** (ex.: enviar por e-mail para si mesma, ou usar um
  link temporário de compartilhamento de arquivos).

## 10. Instalar no Galaxy A11

1. No A11: **Ajustes → Segurança → Instalar apps desconhecidos** → habilite para o app
   usado para abrir o APK (ex.: "Meus Arquivos" ou o navegador).
2. Abra o arquivo `app-debug.apk` baixado no aparelho.
3. Confirme a instalação.
4. Abra o app **PixelDesk**.

## 11. Como testar

Testes unitários (lógica de `IdleController` e `AppConfig`, sem precisar de emulador):

```bash
./gradlew test
```

Testes instrumentados de UI (precisam de um emulador ou dispositivo conectado):

```bash
./gradlew connectedAndroidTest
```

Cobertura dos testes unitários (`IdleControllerTest`):

- estado inicial é `ATIVO`;
- 30s sem interação → `REPOUSO`;
- interação → volta para `ATIVO`;
- interação reinicia o contador de inatividade.

E (`BrightnessConfigTest`):

- brilho ativo = 100%;
- brilho de repouso ≈ 8%;
- tempo até repouso = 30s.

Teste instrumentado (`DashboardUiTest`) verifica que os textos certos aparecem em cada
modo.

## 12. Limitações da versão 0.1

- Sem integração com Google Agenda, clima, Spotify ou Gemini (vêm em versões futuras).
- Sem tela de configurações — os valores de brilho/tempo ficam fixos em `AppConfig.kt`.
- Sem modo noturno separado.
- Sem persistência de preferências entre sessões (não há nenhuma preferência ainda).
- Sem serviço em background: o comportamento só funciona com o app aberto em primeiro
  plano, como pedido para esta versão.

## 13. Roadmap

| Versão | Recurso |
|---|---|
| 0.1 | Relógio, data, brilho ativo/repouso, tela sempre ligada *(esta versão)* |
| 0.2 | Tela de configurações (brilho ativo/repouso, tempo até repouso, modo noturno) |
| 0.3 | Google Agenda (próximo compromisso + agenda do dia) |
| 0.4 | Clima |
| 0.5 | Timer |
| 0.6 | Spotify ("Now Playing" + controles) |
| 0.7 / 0.8 | Integração com o Gemini como assistente (sem wake word ou voz própria) |

### Sugestão de como evoluir cada etapa

- **0.2**: criar um `SettingsRepository` simples (ex.: `DataStore`) e uma tela Compose
  nova; `AppConfig` deixa de ser `object` com constantes fixas e passa a ler valores
  salvos, mantendo os mesmos nomes para não quebrar o resto do app.
- **0.3–0.6**: cada recurso deve virar um módulo próprio (`calendar/`, `weather/`,
  `timer/`, `spotify/`), expondo um `StateFlow` de dados prontos para a UI — seguindo o
  mesmo padrão de `IdleController`/`ClockState` já usado na 0.1.
- **0.7/0.8**: não implementar reconhecimento de voz ou wake word próprios. O objetivo é,
  no máximo, o dashboard refletir estados relevantes (ex.: próximo evento) que o Gemini
  também possa consultar — isso deve ser investigado como um passo separado, não faz
  parte do escopo atual.

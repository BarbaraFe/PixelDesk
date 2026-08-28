# PixelDesk

> Nome provisório — fácil de trocar depois (ver seção "Renomear o projeto").

**Versão atual: 0.3.1**

### Nota da 0.3.1

Refinamento incremental sobre a 0.3: o botão/texto "TOQUE PARA INTERAGIR" foi removido
da interface (redundante — o toque físico na tela já é a interação real). Nenhuma outra
funcionalidade mudou.

## 1. O que é

PixelDesk transforma um Samsung Galaxy A11 antigo (sem chip, só no Wi-Fi) em um pequeno
**smart display de mesa**: um painel sempre ligado com relógio, data, agenda do dia e
controle de brilho — e, no futuro, clima, timer, Spotify e integração com o Gemini.

O app **não** implementa um assistente de voz próprio — o Gemini continua sendo o
assistente do Android. O PixelDesk é a interface visual e o controlador de comportamento
da tela.

## 2. Objetivo

Ter um dispositivo dedicado de mesa, com aparência de e-reader/terminal retrô/relógio
digital antigo, confortável para ficar ligado e visível por várias horas — agora também
funcionando como painel de compromissos.

## 3. Sobre o calendário — importante

**O PixelDesk não acessa a conta Google diretamente nem usa uma API própria do Google
Calendar.** Ele lê o calendário já sincronizado no aparelho através do **Calendar
Provider do Android**:

```
Google Calendar (ou qualquer outro app de calendário)
        ↓ sincroniza
Android Calendar Provider (armazenamento local do sistema)
        ↓ leitura local
PixelDesk
```

Isso significa: sem backend próprio, sem enviar dados para servidores externos, e os
eventos aparecem no PixelDesk exatamente como já estão configurados no Google Calendar
do celular (incluindo recorrências — "toda segunda", etc. — que o próprio Android já
expande para nós).

## 4. O que mudou da 0.2 para a 0.3

Tudo que a 0.2 já fazia continua funcionando sem alteração: brilho ativo/repouso
configurável, tempo de repouso, modo noturno, persistência via DataStore, tela sempre
ligada, relógio, data. **A única mudança visual em cima disso**: o bloco de status
"PIXELDESK / ● ATIVO / BRILHO %" do modo ATIVO deu lugar ao bloco de agenda — os novos
mockups da 0.3 não pedem mais aquele texto na tela (o brilho continua sendo calculado e
aplicado exatamente igual, só não tem mais uma linha própria mostrando o valor).

Novidades:

- **Permissão de calendário**: pedida de forma clara no primeiro uso, com opção de
  recusar sem quebrar o app.
- **Próximo compromisso** em destaque, com contagem regressiva ("COMEÇA EM 00:12:34").
- **Evento em andamento**: quando o horário atual está dentro do evento, vira
  "EM ANDAMENTO" com contagem até o fim.
- **Agenda do dia completa**, aberta ao tocar no bloco de compromisso.
- **Eventos de dia inteiro** tratados separadamente (bullets, sem horário).
- **"Sem compromissos"** e **"calendário indisponível"** como estados dedicados.
- **Modo repouso** ganhou uma linha mínima ("DAILY QA / EM 12 MIN" ou "AGENDA LIVRE").
- Atualização periódica da agenda (a cada 5 minutos, mais ao voltar ao app) — sem
  polling agressivo.

## 5. Arquitetura

```
MainActivity              → Window/BrightnessController + launcher de permissão + navegação
    ↓
ui/PixelDeskViewModel       → une IdleController + UserPreferences + modo noturno + CalendarRepository
ui/Dashboard.kt               → relógio, data e bloco de agenda (modo ATIVO e REPOUSO)
ui/AgendaScreen.kt              → agenda completa do dia (nova na 0.3)
ui/PermissionScreen.kt           → pedido de acesso ao calendário no primeiro uso (nova na 0.3)
ui/SettingsScreen.kt              → configurações (+ status do calendário na 0.3)
ui/RetroSlider.kt                   → slider de blocos (preservado da 0.2)
ui/theme/                             → paleta, tipografia (preservado)

brightness/BrightnessController → brilho na Window (preservado, sem alteração)
idle/IdleController               → estado ATIVO/REPOUSO (preservado, sem alteração)
clock/ClockState                    → hora/data formatadas (preservado) + millis crus (novo,
                                       usado só para calcular contagens regressivas)
state/DeviceState                     → enum ATIVO / REPOUSO (preservado)
config/AppConfig                       → valores padrão e limites (preservado)

settings/UserSettings    → +calendarPermissionRequested (novo campo)
settings/UserPreferences   → persistência via DataStore (preservado + 1 campo novo)
settings/NightMode           → janela noturna (preservado, sem alteração)

calendar/CalendarEvent   → modelo próprio de evento (novo)
calendar/CalendarManager   → consulta o Calendar Provider via CalendarContract.Instances (novo)
calendar/CalendarRepository → único ponto de acesso ao calendário para o resto do app (novo)
calendar/AgendaState          → lógica pura: próximo evento, em andamento, ordenação,
                                 formatação de contagem — sem nenhuma dependência de
                                 Android, testável em JVM puro (novo)
```

A UI nunca fala com `ContentResolver` ou `CalendarContract` diretamente — só com
`CalendarRepository`, que por sua vez usa `CalendarManager` para a consulta de baixo
nível.

## 6. Permissão e privacidade

- É pedida **apenas** `READ_CALENDAR` — leitura, nunca escrita. O PixelDesk não cria,
  edita nem apaga nenhum evento.
- Nenhuma outra permissão nova é solicitada (sem contatos, localização, microfone,
  câmera, SMS, telefone, arquivos ou notificações).
- Só são lidos: título, horário de início/fim, se é dia inteiro, e o nome do calendário
  de origem. Participantes, descrição completa e anexos nunca são lidos.
- Se a usuária recusar, o app continua funcionando normalmente — o dashboard mostra
  "CALENDÁRIO INDISPONÍVEL" e o relógio/brilho/repouso seguem intactos. É possível pedir
  a permissão de novo a qualquer momento pela tela de Configurações.
- Nenhum dado do calendário sai do aparelho — não há envio para servidores externos.

## 7. Requisitos

- Conta GitHub.
- Acesso a [GitHub Codespaces](https://github.com/features/codespaces) (ou outro
  ambiente Linux em nuvem com Java 17 instalado/instalável).
- Um celular Android com "Instalar apps de fontes desconhecidas" habilitado, e com pelo
  menos uma conta com calendário sincronizado (para ter o que mostrar).

## 8. Renomear o projeto

Continua igual: edite `AppConfig.APP_NAME` e `strings.xml` → `app_name`.

## 9. Como usar o calendário

1. Na primeira abertura, o PixelDesk pergunta se pode acessar o calendário. Toque em
   **PERMITIR** (abre o diálogo do sistema) ou **AGORA NÃO** (pula, sem perguntar de
   novo automaticamente).
2. Com a permissão concedida, o dashboard passa a mostrar o próximo compromisso do dia
   com contagem regressiva, ou "EM ANDAMENTO" se um evento estiver rolando agora.
3. Toque no bloco de compromisso para ver a agenda completa do dia.
4. Se recusou a permissão antes e mudou de ideia: abra **⚙ Configurações → CALENDÁRIO →
   ACESSO** e toque para pedir de novo.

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

Se o wrapper (`gradlew`) ainda não existir no projeto, gere-o uma vez (precisa de
internet, que o Codespace tem):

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
   automaticamente, preferências e permissão de calendário (se já concedida) continuam
   valendo.

## 14. Como testar

Testes unitários (lógica de agenda, idle, brilho, modo noturno — sem emulador):

```bash
./gradlew test
```

Testes instrumentados (UI e persistência real; precisam de emulador/dispositivo):

```bash
./gradlew connectedAndroidTest
```

Cobertura adicionada na 0.3 (requisito 29):

- `AgendaStateTest`: agenda vazia, próximo evento com contagem correta, evento em
  andamento com contagem até o fim, evento terminado não aparece mais, ordenação
  cronológica, evento de dia inteiro tratado à parte, eventos simultâneos não quebram o
  app.
- `CalendarEventTest`: limites exatos de `isOngoing`/`isUpcoming`/`isFinished`.
- `AgendaScreenUiTest` / `PermissionScreenUiTest` / `DashboardUiTest` (instrumentados):
  estados visuais corretos e navegação entre telas.

### Checklist de teste manual no Galaxy A11 (requisito 30)

- [ ] Abrir o PixelDesk.
- [ ] Permitir acesso ao calendário.
- [ ] Confirmar que os eventos de hoje aparecem.
- [ ] Confirmar o próximo compromisso em destaque.
- [ ] Confirmar horário de início/fim exibido.
- [ ] Confirmar que a contagem regressiva anda a cada segundo.
- [ ] Chegar no horário de uma reunião e confirmar que vira "EM ANDAMENTO".
- [ ] Confirmar contagem regressiva até o término.
- [ ] Tocar no bloco de agenda e confirmar a lista completa do dia.
- [ ] Confirmar que eventos de dia inteiro aparecem como bullets, sem horário.
- [ ] Testar um dia sem compromissos (ou mover o relógio) → "SEM MAIS COMPROMISSOS".
- [ ] Negar a permissão e confirmar que o app continua funcionando normalmente.
- [ ] Conceder a permissão depois, pela tela de Configurações.
- [ ] Colocar o app em repouso e confirmar que o próximo compromisso resumido continua
      visível.
- [ ] Confirmar que o relógio continua funcionando no repouso.
- [ ] Confirmar que o brilho ativo/repouso/modo noturno continuam exatamente como na 0.2.
- [ ] Confirmar que a tela continua sempre ligada.

## 15. Limitações da versão 0.3

- Todos os calendários visíveis do aparelho são considerados juntos — ainda não há como
  escolher só alguns (o campo "CALENDÁRIOS: TODOS" nas configurações já está preparado
  para isso numa versão futura).
- Eventos com status "cancelado" (mas não excluídos) podem ainda aparecer — só eventos
  marcados como excluídos são filtrados nesta versão.
- Eventos de dia inteiro usam a data em UTC como o Android as armazena; em fusos muito
  distantes de UTC isso pode, em casos raros, deslocar um evento de dia inteiro para o
  dia adjacente na exibição. Não afeta eventos com horário.
- Sem clima, Spotify, e-mail, notificações ou Gemini (vêm em versões futuras).
- Sem serviço em background: a agenda só atualiza com o app aberto em primeiro plano.

## 16. Roadmap

| Versão | Recurso |
|---|---|
| 0.1 | Relógio, data, brilho ativo/repouso, tela sempre ligada |
| 0.2 | Configurações (brilho, tempo de repouso, modo noturno) |
| 0.3 | Calendário: próximo compromisso, agenda do dia, contagem regressiva *(esta versão)* |
| 0.4 | Clima |
| 0.5 | Timer |
| 0.6 | Spotify ("Now Playing" + controles) |
| 0.7 / 0.8 | Integração com o Gemini como assistente (sem wake word ou voz própria) |

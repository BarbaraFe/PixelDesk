# PixelDesk

> Nome provisório — fácil de trocar depois (ver seção "Renomear o projeto").

**Versão atual: 0.4**

## 1. O que é

PixelDesk transforma um Samsung Galaxy A11 antigo (sem chip, só no Wi-Fi) em um pequeno
**smart display de mesa**: um painel sempre ligado com relógio, data, agenda do dia,
clima e controle de brilho — e, no futuro, timer, Spotify e integração com o Gemini.

O app **não** implementa um assistente de voz próprio — o Gemini continua sendo o
assistente do Android. O PixelDesk é a interface visual e o controlador de comportamento
da tela.

## 2. Objetivo

Ter um dispositivo dedicado de mesa, com aparência de e-reader/terminal retrô/relógio
digital antigo, confortável para ficar ligado e visível por várias horas — funcionando
como painel de compromissos e clima.

## 3. Fonte dos dados

**Calendário**: o PixelDesk lê o calendário já sincronizado no aparelho pelo **Calendar
Provider do Android** — não acessa a conta Google diretamente nem usa uma API própria do
Google Calendar.

**Clima**: usa a API pública da **[Open-Meteo](https://open-meteo.com)**.

```
Cidade configurada (ex.: "Contagem, MG")
        ↓ geocodificação (uma vez, cacheada)
Coordenadas
        ↓ consulta de clima (a cada 30 min, por padrão)
Temperatura, condição, mín/máx do dia
```

Por que Open-Meteo: é gratuita, **sem chave de API, sem cadastro, sem cartão de
crédito**, com limite de 10.000 chamadas/dia para uso não comercial — muito acima do que
o PixelDesk precisa com atualização a cada 30 minutos (menos de 50 chamadas/dia). Não há
nenhum segredo para gerenciar ou vazar, e nenhum backend próprio é necessário. Os dados
seguem a licença CC BY 4.0 (é preciso creditar a fonte — feito aqui, e também poderia
constar em uma futura tela "Sobre").

Limitação conhecida: é uma API de modelo meteorológico (não estações de observação
validadas), sem SLA formal no plano gratuito. Para um painel de mesa pessoal, isso é
mais do que suficiente.

## 4. O que mudou da 0.3 para a 0.4

Tudo que a 0.3 já fazia continua funcionando sem alteração: calendário, próximo
compromisso, agenda do dia, contagem regressiva, brilho ativo/repouso, modo noturno,
tempo de repouso, persistência, tela sempre ligada. **Nada foi reescrito** — o clima foi
encaixado como um terceiro bloco no dashboard, seguindo a prioridade visual pedida:
1º horário, 2º próximo compromisso, 3º clima.

Novidades:

- **Bloco de clima** no modo ATIVO: temperatura, condição, mín/máx do dia, sensação
  térmica (quando disponível), horário da última atualização.
- **Ícone de clima em pixel art** (grade 8×8 desenhada em Canvas) — nada de emoji.
- **Atualização manual**: tocar no bloco de clima atualiza na hora; fica desabilitado
  enquanto uma atualização já está em andamento.
- **Cache local**: o último clima válido é salvo e reaparece (com aviso "SEM CONEXÃO")
  se a internet cair — o dashboard nunca fica sem nada.
- **Estados dedicados**: carregando, local não configurado, indisponível (sem cache).
- **Modo repouso** ganhou uma versão mínima do clima (só temperatura + condição).
- **Configurações** ganharam a seção CLIMA (cidade + intervalo de atualização) e as
  seções existentes foram organizadas sob os cabeçalhos DISPLAY / CLIMA / CALENDÁRIO.

## 5. Localização — decisão de privacidade

O PixelDesk usa **cidade configurada manualmente**, não a localização do aparelho.
Nenhuma permissão de localização é solicitada — nem aproximada, nem precisa. É a opção
mais simples e mais privada: zero GPS, zero rastreamento, e o comportamento é 100%
previsível (o clima mostrado é sempre o da cidade que você digitou).

## 6. Arquitetura

```
MainActivity              → Window/BrightnessController + launcher de permissão + navegação
    ↓
ui/PixelDeskViewModel       → une IdleController + UserPreferences + CalendarRepository + WeatherRepository
ui/Dashboard.kt               → relógio, data, agenda e clima (modo ATIVO e REPOUSO)
ui/WeatherIcon.kt                → ícone de clima em pixel art (novo na 0.4)
ui/SettingsScreen.kt              → configurações (+ seção CLIMA na 0.4)
ui/AgendaScreen.kt / PermissionScreen.kt → preservados da 0.3, sem alteração
ui/theme/, ui/RetroSlider.kt              → preservados

brightness/BrightnessController → brilho na Window (preservado, sem alteração)
idle/IdleController               → estado ATIVO/REPOUSO (preservado, sem alteração)
clock/ClockState                    → hora/data (preservado, sem alteração)
state/DeviceState                     → enum ATIVO / REPOUSO (preservado)
config/AppConfig                       → valores padrão e limites (+ defaults de clima)

settings/UserSettings    → +cidade, +coordenadas resolvidas, +intervalo de atualização
settings/UserPreferences   → persistência via DataStore (preservado + campos novos)
settings/NightMode           → preservado, sem alteração

calendar/                → preservado da 0.3, sem nenhuma alteração nesta versão

weather/WeatherCondition   → mapeia código WMO da API para rótulo em português (novo)
weather/WeatherData          → modelo próprio de clima (novo)
weather/WeatherService         → chamadas HTTP cruas à Open-Meteo, sem lib nova (novo)
weather/WeatherCache             → DataStore próprio, só o último clima válido (novo)
weather/WeatherRepository          → único ponto de acesso ao clima para o resto do app (novo)
weather/WeatherUiState               → estado pronto para a UI (novo)
weather/WeatherFormat                  → formatação pura, testável (novo)
```

A UI nunca fala com `HttpURLConnection`/`WeatherCache` diretamente — só com
`WeatherRepository`. O código do clima nunca importa nada de `calendar/` (requisito 24:
"o ContentResolver do calendário não deve ser misturado com o código do clima").

## 7. Sem dependências novas

Todo o clima foi implementado com o que já vinha na plataforma Android: `java.net.HttpURLConnection`
para as chamadas HTTP e `org.json` para o parsing — nenhuma biblioteca nova (Retrofit,
OkHttp, Gson, etc.) foi adicionada ao `build.gradle.kts`.

## 8. Permissões e privacidade

Duas permissões novas, ambas **normais** (concedidas na instalação, sem diálogo em
runtime):

- `INTERNET`: para consultar a Open-Meteo.
- `ACCESS_NETWORK_STATE`: só para checar se há conexão antes de tentar a chamada de
  rede — evita esperar um timeout à toa quando o Wi-Fi está desligado.

Nenhuma permissão de localização é pedida. O clima nunca:
- rastreia localização continuamente (não há GPS envolvido);
- envia a cidade configurada para um servidor próprio (só para a Open-Meteo, como parte
  da própria consulta de clima);
- guarda histórico de localização — só a cidade atual e as coordenadas já resolvidas
  para ela.

## 9. Frequência de atualização

O clima **nunca** é consultado a cada segundo (isso é proibido pelo requisito 5). Ele é
atualizado:
- ao abrir o app;
- quando o app volta ao foreground;
- a cada intervalo configurado (padrão: 30 minutos; opções: 15min/30min/1h/2h);
- quando a cidade configurada muda;
- manualmente, ao tocar no bloco de clima.

A geocodificação (nome da cidade → coordenadas) só acontece uma vez por cidade — as
coordenadas resolvidas ficam salvas nas preferências, então atualizações periódicas
fazem só uma chamada HTTP (a de clima), não duas.

## 10. Requisitos

- Conta GitHub.
- Acesso a [GitHub Codespaces](https://github.com/features/codespaces) (ou outro
  ambiente Linux em nuvem com Java 17 instalado/instalável).
- Um celular Android com "Instalar apps de fontes desconhecidas" habilitado, e conectado
  ao Wi-Fi para o clima funcionar (fora do Wi-Fi, o último clima em cache continua
  aparecendo).

## 11. Renomear o projeto

Continua igual: edite `AppConfig.APP_NAME` e `strings.xml` → `app_name`.

## 12. Como configurar o clima

1. Abra **⚙ Configurações**.
2. Em **CLIMA → LOCAL**, digite a cidade (ex.: "Contagem, MG" ou "São Paulo") e toque em
   "concluído" no teclado para confirmar.
3. Em **CLIMA → ATUALIZAÇÃO**, toque para alternar entre os intervalos disponíveis.
4. Volte ao dashboard — o clima é buscado automaticamente assim que a cidade é salva.

Para atualizar na hora, toque no bloco de clima no dashboard.

## 13. Como abrir o projeto (sem notebook, via Codespaces)

1. Crie (ou reutilize) um repositório no GitHub com este código.
2. No repositório, clique em **Code → Codespaces → Create codespace on main**.
3. Aguarde o Codespace abrir (ambiente Ubuntu com VS Code no navegador).

## 14. Configurar o ambiente dentro do Codespace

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

## 15. Compilar

```bash
./gradlew assembleDebug
```

O APK de debug é gerado em:

```
app/build/outputs/apk/debug/app-debug.apk
```

## 16. Instalar no Galaxy A11

1. Baixe `app/build/outputs/apk/debug/app-debug.apk` do Codespace.
2. No A11: **Ajustes → Segurança → Instalar apps desconhecidos** → habilite para o app
   usado para abrir o APK.
3. Abra o arquivo baixado e confirme a instalação — a versão anterior é substituída
   automaticamente; configurações, permissão de calendário e cidade do clima (se já
   configuradas) continuam valendo.

## 17. Como testar

Testes unitários (lógica de clima, agenda, idle, brilho — sem emulador):

```bash
./gradlew test
```

Testes instrumentados (UI e persistência real; precisam de emulador/dispositivo):

```bash
./gradlew connectedAndroidTest
```

Cobertura adicionada na 0.4 (requisito 30):

- `WeatherConditionTest`: cada código WMO mapeia para a condição certa (ex.: código 3 →
  NUBLADO).
- `WeatherFormatTest`: `23.4` vira `"23°C"`; formatação de "há quanto tempo" (cache).
- `WeatherCacheTest` (instrumentado): clima salvo é lido de volta; persiste entre
  instâncias diferentes (equivalente a fechar/reabrir o app); campos opcionais nulos são
  preservados.
- `DashboardUiTest`: os quatro estados do bloco de clima (carregando, não configurado,
  indisponível, pronto) aparecem corretamente; toque atualiza; bloco fica desabilitado
  durante o carregamento.
- `SettingsScreenUiTest`: cidade e intervalo configurados aparecem na tela; tocar no
  intervalo avança para a próxima opção.

**Nota sobre `WeatherService`/`WeatherRepository`**: assim como `CalendarManager` na 0.3,
essas classes dependem diretamente do Android (`HttpURLConnection`, `ConnectivityManager`)
e não têm teste unitário JVM dedicado — o projeto não usa Robolectric/mocking de rede.
Os caminhos online/offline/erro dessas classes são cobertos pelo checklist manual abaixo.

### Checklist de teste manual no Galaxy A11 (requisito 31)

- [ ] Abrir o PixelDesk.
- [ ] Configurar a cidade em Configurações → CLIMA → LOCAL.
- [ ] Confirmar que a temperatura aparece.
- [ ] Confirmar a condição climática (ex.: NUBLADO).
- [ ] Confirmar a sensação térmica (se a API retornar o dado).
- [ ] Confirmar mínima/máxima do dia.
- [ ] Confirmar o horário "ATUALIZADO HH:mm".
- [ ] Tocar no bloco de clima e confirmar que mostra "ATUALIZANDO..." e depois atualiza.
- [ ] Desativar o Wi-Fi do aparelho.
- [ ] Tocar no clima de novo e confirmar que o último clima válido continua aparecendo,
      com "SEM CONEXÃO".
- [ ] Reativar o Wi-Fi e confirmar que uma nova atualização funciona normalmente.
- [ ] Colocar o app em repouso e confirmar a versão reduzida do clima (só temp+condição).
- [ ] Confirmar que o relógio continua funcionando.
- [ ] Confirmar que o calendário continua funcionando normalmente.
- [ ] Provocar um erro no clima (ex.: cidade inválida) e confirmar que o calendário e o
      relógio **não** são afetados.
- [ ] Fechar e abrir o aplicativo — confirmar que a cidade configurada persiste.

## 18. Limitações da versão 0.4

- Só Celsius nesta versão — a estrutura já separa a formatação (`formatTemperature`) em
  um único lugar, então adicionar Fahrenheit depois é uma mudança pequena e localizada.
- Sem seleção de múltiplas cidades ou previsão estendida (só o dia atual).
- A checagem de conectividade (`ACCESS_NETWORK_STATE`) é uma otimização, não uma garantia
  — mesmo que ela indique "online" incorretamente, a chamada HTTP real tem timeout de 10s
  e cai no cache normalmente se falhar.
- Sem Spotify, e-mail, notificações, Gemini ou timer (vêm em versões futuras).
- Sem serviço em background: o clima só atualiza com o app aberto em primeiro plano.

## 19. Roadmap

| Versão | Recurso |
|---|---|
| 0.1 | Relógio, data, brilho ativo/repouso, tela sempre ligada |
| 0.2 | Configurações (brilho, tempo de repouso, modo noturno) |
| 0.3 | Calendário: próximo compromisso, agenda do dia, contagem regressiva |
| 0.4 | Clima: temperatura, condição, cache offline, atualização controlada *(esta versão)* |
| 0.5 | Timer |
| 0.6 | Spotify ("Now Playing" + controles) |
| 0.7 / 0.8 | Integração com o Gemini como assistente (sem wake word ou voz própria) |

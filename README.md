# YT Auto — YouTube (WebView) on Android Auto / no Android Auto

[🇺🇸 English](#-english) · [🇧🇷 Português](#-português)

## 🇺🇸 English

Personal use / sideload only. Not publishable on the Play Store.

### Build
1. Open the folder in **Android Studio** (Ladybug or newer) and wait for Gradle sync.
2. **Build → Build App Bundle(s)/APK(s) → Build APK(s)**
   (or from a terminal: `./gradlew assembleRelease` → `app/build/outputs/apk/release/app-release.apk`).
   The release build is signed with the debug key, ready to install.

**Or, with no Android Studio:** push to GitHub. The **Build APK** workflow (GitHub Actions)
builds it in the cloud. Download the **YtAuto-apk** artifact at the bottom of the run page.

### Install on the phone
```
adb install -r -i com.android.vending app-release.apk
```
`-i com.android.vending` makes Android Auto believe the app came from the Play Store.
Without it, on Android 14+ the app often won't show up in the car launcher.

In the **Android Auto** app (on the phone): Settings → tap **Version** several times →
⋮ menu → **Developer settings** → enable **Unknown sources**.
Then, in Settings → **Customize launcher**, make sure "YT Auto" is checked.

### Login (YouTube Premium)
Open **YT Auto on the phone**:
- **Entrar na conta Google** (Sign in) → regular login (password + 2FA). The app uses a Chrome
  User-Agent and strips the `X-Requested-With` header, so Google usually accepts it.
- If you get "This browser or app may not be secure" → **Importar cookies (plano B)**:
  on a PC, open a private window → sign in to youtube.com → export with the
  "Get cookies.txt LOCALLY" extension → close the window **without** signing out → paste into the app.
- **Testar YouTube no celular** (Test on phone) shows the exact same session the car will use.

⚠️ These cookies give access to your Google account. They are kept only in the app's private storage.

### In the car
- Tap = click. Drag = scroll. If dragging doesn't scroll, tap the move (PAN) button and drag.
- Action strip: **Search** (car keyboard/voice), **Back**, **Home**, **Reload**.
- Driving lock: above ~5 km/h the video is covered and audio keeps playing.
  The first time, Android Auto asks for the speed permission on the phone. If the car doesn't
  report speed, the lock simply won't trigger. Toggle it on the phone screen.
- Page zoom in the car: set the % on the phone screen (applies the next time you open it in the car).

### Testing without a car
Use the **Desktop Head Unit (DHU)**: SDK Manager → SDK Tools → "Android Auto Desktop Head Unit Emulator".
On the phone, in Android Auto (developer mode) → ⋮ → **Start head unit server**, then:
```
adb forward tcp:5277 tcp:5277
$ANDROID_SDK/extras/google/auto/desktop-head-unit
```

### Layout
- `car/SurfaceRenderer.kt` — VirtualDisplay + Presentation + WebView on the car Surface; touches → MotionEvent.
- `car/YtScreen.kt` — NavigationTemplate, buttons, speed-based lock.
- `car/SearchScreen.kt` — search.
- `WebConfig.kt` — User-Agent/headers, cookies, blocking `intent://`.
- `LoginActivity`, `CookieImportActivity`, `MainActivity`, `BrowserActivity` — phone side.

---

## 🇧🇷 Português

Uso pessoal / sideload. Não é publicável na Play Store.

### Compilar
1. Abra a pasta no **Android Studio** (Ladybug ou mais novo) e espere o Gradle sincronizar.
2. Menu **Build → Build App Bundle(s)/APK(s) → Build APK(s)**
   (ou no terminal: `./gradlew assembleRelease` → `app/build/outputs/apk/release/app-release.apk`).
   O release já sai assinado com a chave de debug, pronto para instalar.

**Ou, sem Android Studio:** suba no GitHub. O workflow **Build APK** (GitHub Actions)
compila na nuvem. Baixe o artefato **YtAuto-apk** no fim da página da execução.

### Instalar no celular
```
adb install -r -i com.android.vending app-release.apk
```
O `-i com.android.vending` faz o Android Auto achar que o app veio da Play Store.
Sem isso, no Android 14+ ele costuma não aparecer na lista do carro.

No **Android Auto** (no celular): Configurações → toque várias vezes em **Versão** →
menu ⋮ → **Configurações do desenvolvedor** → ative **Fontes desconhecidas**.
Depois, em Configurações → **Personalizar menu/launcher**, confirme que "YT Auto" está marcado.

### Login (YouTube Premium)
Abra o app **YT Auto no celular**:
- **Entrar na conta Google** → login normal (senha + 2FA). O app usa um User-Agent de Chrome
  e remove o header `X-Requested-With`, então o Google normalmente aceita.
- Se aparecer "Este navegador ou app pode não ser seguro" → **Importar cookies (plano B)**:
  no PC, janela anônima → login no youtube.com → exporte com a extensão
  "Get cookies.txt LOCALLY" → feche a janela **sem** sair da conta → cole no app.
- **Testar YouTube no celular** mostra exatamente a mesma sessão que vai para o carro.

⚠️ Esses cookies dão acesso à sua conta Google. Ficam só no armazenamento privado do app.

### No carro
- Toque = clique. Arrastar = rolar. Se o arrasto não rolar, toque no botão de mover (PAN) e arraste.
- Barra: **Buscar** (teclado/voz do carro), **Voltar**, **Início**, **Recarregar**.
- Trava: com o carro acima de ~5 km/h, o vídeo é coberto e o áudio continua.
  Na primeira vez o Android Auto pede a permissão de velocidade no celular. Se o carro não
  informar a velocidade, a trava simplesmente não atua. Liga/desliga na tela do celular.
- Zoom da página no carro: ajuste em % na tela do celular (vale ao reabrir no carro).

### Testar sem carro
Use o **Desktop Head Unit (DHU)**: SDK Manager → SDK Tools → "Android Auto Desktop Head Unit Emulator".
No celular, no Android Auto (modo dev) → ⋮ → **Iniciar servidor da unidade principal**, depois:
```
adb forward tcp:5277 tcp:5277
$ANDROID_SDK/extras/google/auto/desktop-head-unit
```

### Estrutura
- `car/SurfaceRenderer.kt` — VirtualDisplay + Presentation + WebView na Surface do carro; toques → MotionEvent.
- `car/YtScreen.kt` — NavigationTemplate, botões, trava por velocidade.
- `car/SearchScreen.kt` — busca.
- `WebConfig.kt` — User-Agent/headers, cookies, bloqueio de `intent://`.
- `LoginActivity`, `CookieImportActivity`, `MainActivity`, `BrowserActivity` — lado do celular.

# Lee tu agenda — contexto del proyecto para continuar el trabajo

> Documento de traspaso. Estado a **26/11/2026**: versión publicada **1.4.0** (versionCode 10400), último commit `3464c4b`.
> Antes de cambiar nada, comprueba que esto sigue siendo cierto (`git log`, `val appVersion` en `app/build.gradle.kts`).
> Siguiente paso previsto: **port** en el repositorio nuevo `hombrelobo2/AHIDA_agenda`.

## 1. Reglas de trabajo con el usuario (obligatorias)

1. **Hablar SIEMPRE en español**, también en los mensajes cortos entre pasos.
2. **Versiones**: arreglos → parche (1.4.0 → 1.4.1); funciones nuevas → menor (1.4.x → 1.5.0). La versión se cambia **solo** en `val appVersion` de `app/build.gradle.kts` (el `versionCode` se calcula: 1.4.0 → 10400). Si el usuario fija un número, ese manda.
3. **No generar PDF ni tocar la guía por iniciativa propia**: proponerlo y esperar.
4. «**Apunta**…» = anotarlo, no implementarlo. «**Adelante**», «**Hazlo**» = implementarlo y publicarlo.
5. Antes de un cambio grande, explicar en pocas líneas el plan y esperar el visto bueno. Los cambios pequeños claros se hacen directamente.
6. Al terminar: publicar, comprobar que compila y que la release existe, y explicarlo en lenguaje sencillo. Decir siempre que **no se ha probado en un móvil real** (Claude no puede) y qué debe probar el usuario.
7. Cuando el usuario dice «como en meditag / sphera», mirar cómo se hizo allí (repos `hombrelobo2/meditag`, `hombrelobo2/sphera`) y copiar el enfoque.
8. El usuario trabaja a menudo **desde el móvil**: los archivos que se le envían deben poder abrirse ahí (p. ej., texto en UTF-8 con BOM; un `.po` se abría como UTF-16 en su editor). Mejor dar también un enlace de GitHub.

## 2. Qué es Lee tu agenda

App Android para personas con **TDAH**: cada día, a la hora elegida, abre la **agenda del día a pantalla completa** (también sobre la pantalla de bloqueo) y obliga a **tocar cada entrada** para confirmar que se ha leído. Problema que resuelve: las entradas se vuelven tan familiares que ya no se leen. Se reparte en una **Asociación de TDAH** entre personas poco hábiles con el móvil.

- Repositorio: **https://github.com/hombrelobo2/LeeTuAgenda** (público, **GPL-3.0**, rama `main`). Paquete `com.leetuagenda`.
- Kotlin con **vistas clásicas creadas en código** (sin XML de layouts, sin Compose), **sin dependencias externas** (ni AndroidX, ni Play Services). minSdk 26, targetSdk/compileSdk 35. AGP 8.7.3, Kotlin 2.0.21, Gradle 8.11.1.
- Móvil del usuario: **realme 13 Pro** (realme UI). Tiene muchas cuentas de Google (familia) y una app de medicación (MediTag) cuyas alarmas no deben quedar tapadas.

### Funciones actuales
- **Lectura del calendario de Android** (CalendarContract): eventos de hoy de todos los calendarios.
  - Por defecto se incluyen **todos menos los de festivos**; el usuario elige cuáles en «3 · Calendarios».
  - La marca `VISIBLE` del sistema **no** coincide con lo que muestra Google Calendar (en el realme muchos calendarios activos salen «ocultos»). Android no expande en `Instances` los calendarios ocultos, así que para esos se leen eventos de la tabla `Events` y se expanden las repeticiones con `RecurrenceLite` (DAILY/WEEKLY+BYDAY/MONTHLY/YEARLY, INTERVAL, COUNT, UNTIL; no hace EXDATE).
  - Eventos de todo el día: se aceptan guardados en UTC o en hora local.
  - Se descartan invitaciones rechazadas.
  - **Las tareas de Google Tasks NO están** en el calendario de Android: la app no puede leerlas (se apuntan como eventos). Se ofrecieron alternativas (API de Google Tasks con OAuth, lista propia en la app); el usuario no eligió ninguna.
- **Pantalla de la agenda** (`AgendaActivity`): tarjetas con hora, título, lugar y descripción.
  - Tocar cada una para marcarla (pulsación larga desmarca). **Anti piloto automático**: dos toques en menos de 1,2 s no cuentan.
  - Etiqueta **NUEVO** en eventos vistos por primera vez (no el primer día de uso).
  - Botón «Hecho» solo cuando están todas. El progreso se guarda si se sale.
  - El botón **atrás no cierra**; inicio, recientes y el botón **📞 Llamar** sí. No es un bloqueo: llamadas y alarmas se superponen.
  - **No** mantiene la pantalla encendida ni oculta la barra de estado (antes lo hacía y tapaba la alarma de la medicación: corregido en 1.2.0).
- **Aviso diario** (AlarmManager exacto) con notificación de pantalla completa fija; **insistencia** cada 5/10/15/30/60 min o nunca, hasta una hora límite; opción de no avisar los días sin eventos; se reprograma al reiniciar y al cambiar la hora.
- **Permisos** guiados en la pantalla principal: calendario, notificaciones, pantalla completa, alarmas exactas, mostrar sobre otras apps (recomendado; en apps instaladas fuera de Play Store hay que activar «Permitir ajustes restringidos») y sin restricción de batería.
- **Diagnóstico**: lista calendarios (oculto, sin sincronizar, nº de eventos en el móvil) y eventos de ayer a mañana con el motivo de descarte.
- **Probar**: abrir la agenda, simular el aviso en 15 s, reiniciar el día.
- **Acerca de**: versión y commit, «📖 Manual de uso (PDF)» (enlace raw a `main`), código en GitHub, buscar actualizaciones (abre `releases/latest`). No hay comprobación automática de versiones.
- **Idiomas (1.4.0)**: castellano (origen), euskera e inglés. Selector «🌐 Idioma» arriba del todo (Idioma del móvil / Español / English / Euskara), como en sphera, más el idioma por app de Android 13+ (`locales_config.xml`). Fechas por idioma (`date_pattern`; euskera `LLLL'ren' d'a', EEEE` → «azaroaren 4a, asteazkena»). Idiomas sin traducción → castellano.

## 3. Código (app/src/main/java/com/leetuagenda/)

| Archivo | Contenido |
|---|---|
| `MainActivity.kt` | Pantalla de configuración (idioma, permisos, horario, calendarios, diagnóstico, probar, acerca de) |
| `AgendaActivity.kt` | Agenda a pantalla completa (`MIN_MS_BETWEEN_TAPS = 1200`) |
| `CalendarRepo.kt` | Lectura de calendarios/eventos, filtros, `diagnose()` |
| `RecurrenceLite.kt` | Expansión de RRULE para calendarios ocultos |
| `Prefs.kt` | SharedPreferences `cfg`: horario, insistencia, marcadas de hoy, eventos vistos (NUEVO), calendarios elegidos |
| `Scheduler.kt` | AlarmManager: aviso diario, insistencia, prueba |
| `AlarmReceiver.kt` / `BootReceiver.kt` | Disparo del aviso / reprogramar tras reinicio |
| `Notifier.kt` | Canal y notificación de pantalla completa; abre la agenda directamente si hay permiso de superposición |
| `Lang.kt` | Idioma de la app (LocaleManager en 13+; preferencia + `attachBaseContext` en 8–12) |

Textos en `app/src/main/res/values/strings.xml` (castellano, con notas para el traductor). **Nunca escribir textos visibles directamente en el código.**

## 4. Traducciones (formato Flask-Babel / gettext)

- `i18n/messages.pot` (plantilla), `i18n/eu.po` (euskera: **borrador hecho por Claude, pendiente de revisión por un traductor nativo**), `i18n/en.po`.
- Clave = `msgctxt` (nombre del recurso), `msgid` = castellano. Vacío o `fuzzy` → se muestra en castellano.
- Tras cambiar `strings.xml`: `python3 i18n/actualizar.py` (regenera la plantilla y actualiza los `.po`; marca *fuzzy* lo que cambió).
- Al compilar, la tarea Gradle `poToAndroidStrings` (en `app/build.gradle.kts`, sin herramientas externas) genera `values-XX/strings.xml`. Ignora traducciones con marcadores `%1$d…` que no existan en el original.
- Enlaces para el traductor: `https://github.com/hombrelobo2/LeeTuAgenda/raw/main/i18n/eu.po`.

## 5. Compilar y publicar (no hay SDK de Android en el entorno de Claude)

- **GitHub Actions** (`.github/workflows/build.yml`) en cada push a `main`: lee la versión, firma con secretos y publica.
  ```bash
  gh api repos/hombrelobo2/LeeTuAgenda/actions/runs -q '.workflow_runs[0] | "\(.id) \(.status) \(.conclusion)"'
  gh api repos/hombrelobo2/LeeTuAgenda/actions/jobs/<JOB>/logs | grep -E "##\[error\]|Z e: |i18n:"
  ```
- Secretos (ya configurados; Claude **no** puede leerlos ni crearlos): `SIGNING_KEYSTORE_BASE64`, `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS`, `SIGNING_KEY_PASSWORD`. El usuario guarda la `.jks`. **Nunca subir claves.** La clave antigua de depuración sigue en el historial pero ya no se usa. Sin secretos (local / F-Droid) el release sale sin firmar.
- Publica:
  - **Release `vX.Y.Z`** (Latest) con `LeeTuAgenda-vX.Y.Z.apk`.
  - **Release fija `ultima-version`** con `LeeTuAgenda.apk` (nombre fijo para el **QR de la guía impresa**: no renombrar ni borrar).
- No se pueden descargar los artefactos ni los APK desde el entorno (proxy); verificar por la API (`gh api .../releases/latest`).
- Commits en español con el pie `Co-Authored-By` que indique el sistema.

## 6. Documentación

- `README.md`: funciones, instalación, idiomas y traducciones, firma, licencia.
- **Manual** = `docs/Guia-instalacion-y-uso.pdf` = portada + guía (9 págs.), **solo en castellano**, describe la **1.3.0** (no menciona el selector de idioma). Fuentes `docs/guia/portada.html` y `guia.html` (marcadores `__QR__`, `__VERSION__`, `__FECHA__`); se genera con `python3 docs/guia/render.py` (Playwright + pypdf). La portada debe renderizarse con viewport 794×1123 y sin nada que desborde, o Chromium la encoge.
- La guía usa tuteo y está escrita para gente poco hábil con el móvil; incluye índice, consejos TDAH, aviso de que no sustituye a la alarma de la medicación y glosario.

## 7. Decisiones ya tomadas

- Sin dependencias externas en Android (apto para F-Droid).
- No bloquear el móvil: atrás no cierra, pero inicio/llamar sí; no ocultar notificaciones ajenas ni mantener la pantalla encendida.
- Calendarios: por defecto todos menos festivos; no fiarse de `VISIBLE`.
- Idioma por defecto (fallback) = castellano.

## 8. Pendiente / ideas (solo si el usuario lo saca)

- **Port en `hombrelobo2/AHIDA_agenda`** (siguiente paso).
- Revisión nativa del euskera (`i18n/eu.po`).
- Manual en euskera e inglés; actualizar el manual a 1.4.0 (selector de idioma).
- F-Droid (metadatos fastlane).
- Google Tasks.

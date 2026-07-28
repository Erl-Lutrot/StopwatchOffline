# Stopwatch Offline

**A precision-focused stopwatch app designed for dark mode, featuring intuitive time tracking, lap logging, and seamless performance management.**

**To jest niezależna aplikacja Android.** Początkowo wygenerowana w wersji webowej przez Base44. Ta wersja miała jednak mocno ograniczoną funkcjonalność oraz zawierała wiele zbędnych czynników (puste template'y `.jsx` np do logowania czy połączenia z serwerem) wynikających ze sposobu generowania projeku, więc musiała zostać poprawiona wedle potrzeb. Obecnie aplikacja nie ma uprawnienia do Internetu. 

**Interfejs wraz ze stanem stopera i listą okrążeń są zapisywane lokalnie wewnątrz APK.**

## Cel i działanie

Aplikacja stworzona w celach prywatnych ze względu na nieudolność stopera w smartfonach Pixel. Ten intuicyjny stoper nadaje się na przykład na siłownię :)

Stoper może znajdować się w 3 stanach:

- State 1 - Default: Time at 0:00:00. Green START button visible.

- State 2 - Running: Time is counting up. Visible: 
   - Unavailable START button,
   - Red STOP button (pausing the stopwatch),
   - LAP button (animated), which when pressed: a new Lap record is created and addded to the Lap table*.

- State 3 - Stopped: Stopwatched is paused upon pressing STOP when in State 2. Visible: 
   - Again available green START button (resuming the time to State 2),
   - Red RESET button (rollback to State 1) in place of STOP button.

***Lap table** contains Lap records consisting of three parameters:
- individual lap number (#), 
- creation time (since the first START),
- the duration of a given lap (records of the completed laps store static time while current lap's time is live).

### Preventing unexpected app closure

- Zwykłe zamknięcie aplikacji lub usunięcie jej z listy ostatnich aplikacji nie zatrzymuje działania stopera, co umożliwia normalne korzystanie z telefonu z włączonym stoperem w tle.
- Czas jest dalej liczony również po zgaszeniu/zablokowaniu ekranu.
- Podczas pracy działa usługa pierwszoplanowa (foreground service).

Polecenie 'Force stop' w ustawieniach Androida zatrzymuje każdą  aplikację i jej usługi - aplikacja nie może tego obejść.

### Notifications

Powiadomienie o działającym stoperze:
- Pokazuje czas całkowity i czas bieżącego okrążenia (Lap).
- Jeżeli total_time < 1h to czas pokazywany w powiadomieniu ma format MM:SS (bez 'godziny') 
- Jest wyświetlane w Notification Bar oraz na Lock Screen.
- Jest widoczne zarówno przy stanie Running jak i Stopped.
- Zależnie od stanu zawiera przyciski: Lap & Stop / Start & Reset

Implemented notifications allow the user to glance at the elapsed time or quickly interact with stopwatch without necessity of returning to the app or unlocking the device.

## Tutorial instalacji na smartfonie

1. Zainstaluj Android Studio z oficjalnej strony:
   https://developer.android.com/studio

2. Przy pierwszym uruchomieniu wybierz konfigurację Standard i pozwól
   Android Studio zainstalować zalecane SDK.

3. W Android Studio wybierz Open i wskaż folder tego repozytorium: `\StopwatchOffline`
   (ten, w którym znajdują się pliki settings.gradle i build.gradle).

4. Poczekaj na zakończenie Gradle Sync. Przy pierwszym razie Android Studio
   może pobrać Gradle, Android SDK 36 i Build Tools. To wymaga Internetu tylko
   na komputerze podczas budowania APK — gotowa aplikacja działa offline.

5. W menu Android Studio wybierz:
   Build -> Generate App Bundles or APKs -> Generate APKs

6. Gotowy plik będzie w: `app\build\outputs\apk\debug\app-debug.apk`

7. Skopiuj `app-debug.apk` na telefon przez USB i otwórz (np poprzez domyślny 
   file explorer na  Androidzie).
   Android może poprosić o jednorazową zgodę na instalowanie aplikacji z tego
   źródła. Po instalacji aplikacja pojawi się jako „Stopwatch Offline”.

## Inne informacje
- Minimalny Android: 6.0 (API 23)
- Target SDK: 36
- Google Play ani konto deweloperskie nie są potrzebne.
- Na Androidzie 13+ w celu pełnej funkcjonalności trzeba **zezwolić na powiadomienia**.
- Dla aplikacji ustawić tryb powiadomień na Default (zamiast Silent), albo zezwolić na ekranie blokady 'Show silent notification'.
- Kod aplikacji: `app/src/main/assets/`
- Kod Android: `app/src/main/java/com/example/stopwatchoffline/MainActivity.java`
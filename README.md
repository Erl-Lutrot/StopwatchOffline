# Stopwatch Offline

**A precision-focused stopwatch app designed for dark mode, featuring intuitive time tracking, lap logging, and seamless performance management.**

**To jest niezależna aplikacja Android.** Początkowo wygenerowana w wersji webowej przez Base44. Ta wersja zawierała jednak wiele zbędnych czynników (puste template'y `.jsx` np do logowania czy połączenia z serwerem) wynikających ze sposobu generowania projeku, więc musiała zostać poprawiona wedle potrzeb. Obecnie aplikacja nie ma nawet uprawnienia do Internetu. Interfejs jest zapisany wewnątrz APK.

## Cel i działanie

Aplikacja stworzona w celach prywatnych ze względu na nieudolność stopera w smartfonach Pixel. Ten intuicyjny stoper nadaje się na przykład na siłownię :)

Stoper może znajdować się w 3 stanach:

- State 1 - Default: Time at 0:00. Green START button visible.

- State 2 - Running: Time is counting up. Visible: 
   - Unavailable START button,
   - Red STOP button (pausing the stopwatch),
   - LAP button, which when pressed: the new record is created and displayed (containing lap number, what stopwatch time it was created at and how much time since its creation has passed).

- State 3 - Stopped: Stopwatched is paused upon pressing STOP when in State 2. Visible: 
   - Again available green START button (resuming the time to State 2),
   - Red RESET button (rollback to State 1) in place of STOP button.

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
- Kod aplikacji: `app/src/main/assets/`
- Kod Android: `app/src/main/java/com/example/stopwatchoffline/MainActivity.java`
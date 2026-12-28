# Uruchomienie i CI

## Wymagania środowiska

- Android Studio albo JDK 17+ i Android SDK,
- telefon lub emulator z Androidem 8.0 (API 26) lub nowszym,
- internet (notowania z Yahoo Finance, kursy NBP).

Żadne klucze API nie są potrzebne.

## Budowanie i testy

```bash
./gradlew :androidApp:assembleDebug        # APK w androidApp/build/outputs/apk/debug/
./gradlew :androidApp:installDebug         # instalacja na telefonie lub emulatorze
./gradlew :androidApp:testDebugUnitTest    # testy jednostkowe
```

## Dokumentacja

```bash
pip install mkdocs
mkdocs serve           # podgląd na http://127.0.0.1:8000
mkdocs build --strict  # strona w katalogu site/
```

## Potok CI

Plik `.github/workflows/ci.yml` uruchamia się przy każdym wysłaniu zmian do gałęzi `main`
i przy każdym pull requeście. Ma dwa zadania:

- `testy`: instaluje JDK 21, uruchamia testy jednostkowe i zapisuje raport jako artefakt,
- `dokumentacja`: instaluje MkDocs, buduje stronę z opcją `--strict` i zapisuje ją jako artefakt.

Wynik widać w zakładce **Actions** repozytorium na GitHubie.

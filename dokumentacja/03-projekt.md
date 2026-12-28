# Projekt

## Diagram klas

Model domeny handlu. Nazwy klas i operacji są takie same jak w kodzie.

![Diagram klas](diagramy/klasy.png)

## Diagram pakietów

Podział warstwowy: `ui` → `di` → `domain` → `data`. Zależność `data` → `ui` przez `ThemeMode`
jest znanym cyklem do usunięcia (przeniesienie `ThemeMode` do `data.settings`).

![Diagram pakietów](diagramy/pakiety.png)

## Diagram komponentów

![Diagram komponentów](diagramy/komponenty.png)

## Diagramy sekwencji

![Złożenie zlecenia](diagramy/sekwencja_zlecenie.png)

![Wyświetlenie wykresu](diagramy/sekwencja_wykres.png)

## Proces złożenia zlecenia

![Diagram aktywności](diagramy/aktywnosc_zlecenie.png)

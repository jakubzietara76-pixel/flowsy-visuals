# FLOWSY VISUALS 1.3.0

Wizualny mod PvP dla Minecraft Java 1.21.4 (Fabric). Działa tylko po stronie klienta.

GitHub buduje moda i sprawdza, czy gra się z nim uruchamia i otwiera menu. Efekty w świecie trzeba sprawdzić w grze.

## Nowe w 1.3.0

- ciemne menu i widgety, czarno-fioletowy totem w logo, czcionka Rajdhani,
- blok pod celownikiem: ciemna nakładka i glow (zakładka Blok),
- mgła o zmiennym kolorze i pioruny na niebie (zakładka Świat),
- widgety "W ręku" oraz "Potki i zapasy",
- name protect (zakładka Ustawienia); ukrywa nick tylko na Twoim ekranie.

## Budowanie przez GitHub (bez instalowania narzędzi)
1. Załóż nowe repozytorium na github.com.
2. Wgraj **zawartość** tego folderu (`build.gradle` ma być w katalogu głównym).
   Sprawdź, czy wgrał się też ukryty folder `.github`. Jeśli nie: "Add file" -> "Create new file",
   nazwa `.github/workflows/build.yml`, i wklej zawartość tego pliku.
3. Zakładka **Actions** -> workflow **build** -> po zielonym ptaszku pobierz artefakt `flowsy-visuals`.
4. Właściwy mod to `flowsy-visuals-1.3.0.jar`.

## Budowanie na komputerze
Potrzebne: JDK 21 i Gradle 8.12. W folderze projektu uruchom `gradle build`.
Plik `.jar` pojawi się w `build/libs/`.

## Instalacja
1. Zainstaluj Fabric Loader dla 1.21.4.
2. Do folderu `mods` wrzuć Fabric API (wersja dla 1.21.4) i plik moda.
3. W grze otwórz menu klawiszem **prawy Shift** (można zmienić w Sterowaniu).

## Co sprawdzić po pierwszym uruchomieniu
- menu i wszystkie jedenaście zakładek,
- trafienie, krytyk (cios w trakcie spadania) i zabicie moba,
- animacje miecza oraz zmianę tekstur w zakładce Przedmioty.

## Ograniczenia
- Efekt trafienia pojawia się po potwierdzeniu obrażeń przez serwer.
- Eliminacja jest wykrywana, gdy serwer pokazuje śmierć celu. Minigry, które zamiast tego
  teleportują gracza lub przełączają go w obserwatora, mogą jej nie wywołać.
- Liczby obrażeń wymagają, by serwer przesyłał prawdziwe zdrowie celu.
- Przed grą na serwerze sprawdź jego regulamin dotyczący modów.

## Struktura
- `Effects.java` - wykrywanie trafień i podświetlenie
- `WorldFx.java` - gwiazdy, meteory, kwadrat na celu, kręgi, china hat
- `Hud.java` - efekty na ekranie
- `ItemAnim.java` - animacje przedmiotów
- `Packs.java` - tekstury
- `gui/FlowsyScreen.java` - menu
- `Config.java` - ustawienia

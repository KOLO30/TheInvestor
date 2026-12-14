package com.example.myapplication.legal

data class LegalDoc(val id: String, val title: String, val sections: List<Pair<String, String>>)

/**
 * All legal texts in one place. Before publishing fill in [OPERATOR] and [CONTACT_EMAIL]
 * and keep the hosted copies in /docs in sync. Bump [TERMS_VERSION] after any material change
 * so users are asked to accept again.
 */
object Legal {
    const val APP_NAME = "The Investor"
    const val OPERATOR = "Krystian Klasło"
    const val CONTACT_EMAIL = "krystianklaslo1@gmail.com"
    const val PRIVACY_URL = "[UZUPEŁNIJ: adres strony z polityką prywatności]"
    const val DELETE_ACCOUNT_URL = "[UZUPEŁNIJ: adres strony o usuwaniu konta]"
    const val TERMS_VERSION = 1
    const val EFFECTIVE_DATE = "17 października 2026"
    const val MIN_AGE = 13

    const val SHORT_DISCLAIMER =
        "$APP_NAME to symulator edukacyjny. Pieniądze w aplikacji są wirtualne i nie mają wartości. " +
            "Żadne treści nie są poradą inwestycyjną ani rekomendacją kupna lub sprzedaży instrumentów finansowych."

    const val SIGNALS_NOTE =
        "Sygnały są wyliczane automatycznie według stałych wzorów matematycznych z historycznych cen. " +
            "Opisują przeszłość, nie przewidują przyszłości i nie są rekomendacją inwestycyjną."

    const val FUNDAMENTALS_NOTE =
        "Ocena powstaje automatycznie przez porównanie wskaźników z typowymi progami. " +
            "To materiał edukacyjny, a nie ocena atrakcyjności inwestycji ani rekomendacja."

    const val RISK_NOTE =
        "Miary ryzyka opisują zachowanie ceny w przeszłości. Przyszłe ryzyko może być zupełnie inne."

    const val THIRD_PARTY_NOTE =
        "To opinie podmiotów zewnętrznych pobrane z publicznych źródeł. $APP_NAME ich nie tworzy, nie weryfikuje i nie poleca."

    const val ORDER_NOTE =
        "Transakcja jest symulowana na wirtualnych środkach — nie kupujesz prawdziwych instrumentów finansowych."

    const val DATA_NOTE =
        "Notowania pochodzą od podmiotów trzecich, mogą być opóźnione lub niedokładne."

    val disclaimer = LegalDoc(
        "disclaimer", "Zastrzeżenia (to nie jest porada inwestycyjna)",
        listOf(
            "Charakter aplikacji" to "$APP_NAME jest grą edukacyjną symulującą inwestowanie. Wszystkie środki, transakcje, zyski i nagrody są wirtualne, nie mają wartości pieniężnej i nie mogą zostać wypłacone ani wymienione na pieniądze, towary czy usługi.",
            "Brak porady i rekomendacji" to "Żadna treść w aplikacji — w tym wykresy, wskaźniki, sygnały 🚀/🤿, oceny fundamentalne, miary ryzyka, lekcje i wiadomości — nie stanowi porady inwestycyjnej, doradztwa finansowego, podatkowego ani prawnego, ani rekomendacji inwestycyjnej w rozumieniu rozporządzenia MAR (UE) nr 596/2014. Aplikacja nie jest domem maklerskim i nie świadczy usług inwestycyjnych.",
            "Sygnały automatyczne" to "Sygnały i oceny są wyliczane automatycznie, według jawnych i jednakowych dla wszystkich walorów wzorów (np. średnie kroczące, RSI, MACD). Nie uwzględniają Twojej sytuacji, celów ani wiedzy. Opisują historyczne zachowanie ceny i nie przewidują przyszłości.",
            "Dane zewnętrzne" to "Notowania, dane finansowe, opinie analityków i wiadomości pochodzą od podmiotów trzecich (m.in. Yahoo Finance, Narodowy Bank Polski, Finnhub). Mogą być opóźnione, niepełne lub błędne. Opinie analityków są cudzymi opiniami — aplikacja ich nie tworzy ani nie poleca.",
            "Prawdziwe inwestowanie" to "Inwestowanie prawdziwych pieniędzy wiąże się z ryzykiem utraty części lub całości kapitału. Wyniki osiągnięte w symulatorze nie gwarantują podobnych wyników w rzeczywistości. Przed prawdziwą inwestycją skonsultuj się z licencjonowanym doradcą, a jeśli jesteś niepełnoletni — z rodzicem lub opiekunem.",
        ),
    )

    val terms = LegalDoc(
        "terms", "Regulamin",
        listOf(
            "§1. Postanowienia ogólne" to "Regulamin określa zasady korzystania z bezpłatnej aplikacji mobilnej $APP_NAME („Aplikacja”). Usługodawcą jest $OPERATOR („Usługodawca”), kontakt: $CONTACT_EMAIL. Regulamin obowiązuje od $EFFECTIVE_DATE.",
            "§2. Charakter Aplikacji" to "Aplikacja jest edukacyjnym symulatorem inwestowania. Użytkownik otrzymuje wirtualny kapitał, którym może zawierać symulowane transakcje na podstawie rzeczywistych notowań. Wirtualne środki, wyniki, odznaki i nagrody nie mają wartości pieniężnej, nie podlegają wypłacie, wymianie ani sprzedaży. Aplikacja nie przyjmuje płatności i nie umożliwia inwestowania prawdziwych pieniędzy.",
            "§3. Brak porady inwestycyjnej" to "Treści w Aplikacji mają wyłącznie charakter edukacyjny i informacyjny. Nie stanowią porady inwestycyjnej, rekomendacji inwestycyjnej, oferty ani zachęty do nabycia lub zbycia instrumentów finansowych. Usługodawca nie jest firmą inwestycyjną. Szczegóły zawiera dokument „Zastrzeżenia”.",
            "§4. Wymagania i wiek" to "Z Aplikacji mogą korzystać osoby, które ukończyły $MIN_AGE lat. Osoby, które nie ukończyły 16 lat, mogą założyć konto w chmurze wyłącznie za zgodą rodzica lub opiekuna prawnego. Tryby „Tylko przeglądanie” i „Offline” nie wymagają podawania żadnych danych osobowych.",
            "§5. Tryby korzystania" to "Aplikacja oferuje: (a) tryb przeglądania — dostęp do notowań, wykresów i analiz bez symulacji handlu, (b) tryb offline — pełny symulator z danymi zapisanymi tylko na urządzeniu, (c) konto gościa i konto e-mail — symulator z kopią w chmurze i udziałem w rankingu.",
            "§6. Zasady użytkownika" to "Użytkownik zobowiązuje się nie używać pseudonimów obraźliwych, wulgarnych, naruszających prawa innych osób ani zawierających dane osobowe (np. imię i nazwisko), nie podszywać się pod inne osoby, nie ingerować w działanie Aplikacji i nie fałszować wyników w rankingu. Usługodawca może zmienić lub usunąć pseudonim naruszający te zasady, usunąć wpis z rankingu albo zablokować konto.",
            "§7. Dane rynkowe" to "Dane rynkowe pochodzą od podmiotów trzecich i są prezentowane „tak jak są”. Usługodawca nie gwarantuje ich dokładności, kompletności ani aktualności i nie odpowiada za decyzje podjęte na ich podstawie.",
            "§8. Odpowiedzialność" to "Usługodawca dokłada starań, by Aplikacja działała poprawnie, ale nie gwarantuje jej nieprzerwanej dostępności. Usługodawca może zmieniać zasady gry (np. wysokość nagród), resetować ranking lub zakończyć udostępnianie Aplikacji. Postanowienia regulaminu nie wyłączają ani nie ograniczają praw konsumenta wynikających z bezwzględnie obowiązujących przepisów.",
            "§9. Usunięcie konta" to "Użytkownik może w każdej chwili usunąć konto i wszystkie dane w Aplikacji (Profil → Usuń konto i dane) lub poprzez kontakt mailowy. Usunięcie jest nieodwracalne.",
            "§10. Reklamacje" to "Reklamacje i pytania można zgłaszać na adres $CONTACT_EMAIL. Odpowiedź zostanie udzielona w ciągu 14 dni.",
            "§11. Zmiany i prawo" to "Usługodawca może zmienić Regulamin z ważnych przyczyn (np. zmiana przepisów, nowe funkcje). O zmianach Użytkownik zostanie poinformowany w Aplikacji i poproszony o ich akceptację. Regulamin podlega prawu polskiemu.",
        ),
    )

    val privacy = LegalDoc(
        "privacy", "Polityka prywatności",
        listOf(
            "1. Administrator" to "Administratorem danych osobowych jest $OPERATOR. Kontakt w sprawach danych: $CONTACT_EMAIL.",
            "2. Tryb przeglądania i offline" to "W tych trybach nie zbieramy żadnych danych osobowych. Stan gry, lista obserwowanych i ustawienia są zapisywane wyłącznie w pamięci Twojego urządzenia i znikają po odinstalowaniu Aplikacji lub użyciu opcji „Usuń dane”.",
            "3. Konto gościa i konto e-mail" to "Jeśli zdecydujesz się na konto w chmurze, przetwarzamy: adres e-mail (tylko konto e-mail), hasło (przechowywane przez Google Firebase w postaci zaszyfrowanej — nie mamy do niego dostępu), anonimowy identyfikator konta, pseudonim, stan gry (wirtualna gotówka, pozycje, transakcje, poziom, odznaki) oraz wpis w rankingu (pseudonim, stopa zwrotu, poziom, liczba odznak, waluta konta). Pseudonim i wpis w rankingu są widoczne dla innych użytkowników.",
            "4. Cele i podstawy" to "Dane przetwarzamy, aby świadczyć usługę: zapis postępów, synchronizacja między urządzeniami i ranking (art. 6 ust. 1 lit. b RODO), a także w celu zapewnienia bezpieczeństwa i zapobiegania nadużyciom (art. 6 ust. 1 lit. f RODO). Nie wyświetlamy reklam, nie sprzedajemy danych, nie stosujemy narzędzi analitycznych ani profilowania i nie podejmujemy zautomatyzowanych decyzji wywołujących skutki prawne.",
            "5. Dzieci i młodzież" to "Aplikacja jest przeznaczona dla osób od $MIN_AGE lat. Osoba poniżej 16 lat może założyć konto w chmurze tylko za zgodą rodzica lub opiekuna. Jeśli dowiemy się, że konto założyła osoba bez wymaganej zgody, usuniemy je. Rodzic lub opiekun może zażądać usunięcia danych, pisząc na $CONTACT_EMAIL.",
            "6. Odbiorcy danych" to "Dane konta przechowuje w naszym imieniu Google Ireland Ltd. / Google LLC (usługa Firebase Authentication i Cloud Firestore) jako podmiot przetwarzający. Dane mogą być przekazywane poza Europejski Obszar Gospodarczy na podstawie standardowych klauzul umownych zatwierdzonych przez Komisję Europejską.",
            "7. Zewnętrzne źródła danych" to "Aby pobrać notowania i kursy walut, Aplikacja łączy się z serwerami Yahoo Finance, Narodowego Banku Polskiego i — jeśli podasz własny klucz — Finnhub. Wysyłane są tylko symbole walorów; dostawcy widzą jednak adres IP Twojego urządzenia zgodnie z własnymi politykami prywatności. Klucz Finnhub jest przechowywany wyłącznie na Twoim urządzeniu.",
            "8. Okres przechowywania" to "Dane konta przechowujemy do czasu jego usunięcia. Usunięcie konta w Aplikacji (Profil → Usuń konto i dane) natychmiast kasuje konto logowania, zapis gry i wpis w rankingu. Kopie techniczne u dostawcy infrastruktury mogą zostać usunięte z niewielkim opóźnieniem, zgodnie z jego zasadami.",
            "9. Twoje prawa" to "Masz prawo dostępu do danych, ich sprostowania, usunięcia, ograniczenia przetwarzania, przenoszenia danych oraz wniesienia sprzeciwu. Masz też prawo wnieść skargę do Prezesa Urzędu Ochrony Danych Osobowych (ul. Stawki 2, 00-193 Warszawa). Podanie danych jest dobrowolne — bez nich możesz korzystać z trybu przeglądania i offline.",
            "10. Bezpieczeństwo i zmiany" to "Dane są przesyłane w sposób szyfrowany (HTTPS), a dostęp do zapisu gry ma wyłącznie jego właściciel. O zmianach polityki poinformujemy w Aplikacji. Wersja z dnia $EFFECTIVE_DATE.",
        ),
    )

    val all = listOf(disclaimer, terms, privacy)

    fun byId(id: String) = all.firstOrNull { it.id == id }
}

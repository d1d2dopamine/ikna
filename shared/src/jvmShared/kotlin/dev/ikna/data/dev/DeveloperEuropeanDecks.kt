package dev.ikna.data.dev

/**
 * Curated everyday European language decks (German, Spanish, French, Italian → English)
 * used exclusively inside the isolated DEVELOPER sandbox so sessions, Browse, Search,
 * statistics, and promo/QA showcases display natural cards instead of placeholder strings.
 */
internal data class DeveloperCardSpec(
    val target: String,
    val sentence: String,
    val translation: String,
    val pos: String = "NOUN"
)

internal data class DeveloperPackSpec(
    val id: String,
    val lang: String,
    val title: String,
    val cards: List<DeveloperCardSpec>
)

internal const val DEVELOPER_PACK_GERMAN = "developer-language"
internal const val DEVELOPER_PACK_SPANISH = "developer-subject"
internal const val DEVELOPER_PACK_FRENCH = "developer-reading"
internal const val DEVELOPER_PACK_ITALIAN = "developer-italian"

internal val DEVELOPER_EUROPEAN_PACKS: List<DeveloperPackSpec> = listOf(
    DeveloperPackSpec(
        id = DEVELOPER_PACK_GERMAN,
        lang = "de",
        title = "German from English · everyday",
        cards = listOf(
            DeveloperCardSpec("allerdings", "Das klingt gut, allerdings habe ich heute wenig Zeit.", "however, though", "ADV"),
            DeveloperCardSpec("erledigen", "Ich muss vor dem Mittagessen noch zwei Anrufe erledigen.", "to take care of, get done", "VERB"),
            DeveloperCardSpec("Gewohnheit", "Morgens kurz zu lesen ist inzwischen eine feste Gewohnheit.", "habit", "NOUN"),
            DeveloperCardSpec("ausreichen", "Zehn ruhige Minuten am Abend werden meistens ausreichen.", "to be enough", "VERB"),
            DeveloperCardSpec("Aufwand", "Mit wenig Aufwand lässt sich das Zimmer viel heller machen.", "effort, outlay", "NOUN"),
            DeveloperCardSpec("beachten", "Bitte beachten Sie die geänderten Öffnungszeiten am Freitag.", "to pay attention to, note", "VERB"),
            DeveloperCardSpec("trotzdem", "Es hat den ganzen Morgen geregnet, trotzdem sind wir losgegangen.", "nevertheless, anyway", "ADV"),
            DeveloperCardSpec("vermeiden", "Wir wollen unnötige Umwege im Berufsverkehr vermeiden.", "to avoid", "VERB"),
            DeveloperCardSpec("Fortschritt", "Nach einem Monat sieht man schon einen deutlichen Fortschritt.", "progress", "NOUN"),
            DeveloperCardSpec("unterwegs", "Ich bin gerade unterwegs und melde mich später.", "on the way, out and about", "ADV"),
            DeveloperCardSpec("überraschend", "Die Lösung war am Ende überraschend einfach.", "surprisingly", "ADJ"),
            DeveloperCardSpec("Gegend", "In dieser ruhigen Gegend gibt es viele kleine Bäckereien.", "area, neighbourhood", "NOUN"),
            DeveloperCardSpec("vereinbaren", "Können wir für nächste Woche einen neuen Termin vereinbaren?", "to arrange, agree on", "VERB"),
            DeveloperCardSpec("zuverlässig", "Die erste Bahn am Morgen fährt fast immer zuverlässig.", "reliable", "ADJ"),
            DeveloperCardSpec("Erinnerung", "Das alte Foto weckt sofort eine warme Erinnerung.", "memory", "NOUN"),
            DeveloperCardSpec("stattfinden", "Das Konzert soll diesmal im kleinen Innenhof stattfinden.", "to take place", "VERB"),
            DeveloperCardSpec("entdecken", "Beim Spaziergang haben wir einen stillen Park entdecken können.", "to discover", "VERB"),
            DeveloperCardSpec("Geduld", "Beim Lernen einer neuen Sprache hilft vor allem Geduld.", "patience", "NOUN"),
            DeveloperCardSpec("verlassen", "Wir verlassen das Haus meistens kurz vor acht Uhr.", "to leave", "VERB"),
            DeveloperCardSpec("sorgfältig", "Sie hat jede Notiz sorgfältig in ihr Heft geschrieben.", "carefully", "ADV"),
            DeveloperCardSpec("Vorschlag", "Dein Vorschlag spart uns mindestens eine halbe Stunde.", "suggestion", "NOUN"),
            DeveloperCardSpec("gelegentlich", "Gelegentlich trinken wir nach der Arbeit noch einen Tee.", "occasionally", "ADV"),
            DeveloperCardSpec("überlegen", "Lass mich kurz überlegen, wann ich Zeit habe.", "to think over, consider", "VERB"),
            DeveloperCardSpec("allmählich", "Der Nebel über dem Fluss löst sich allmählich auf.", "gradually", "ADV"),
            DeveloperCardSpec("Umgebung", "Eine ruhige Umgebung macht das Lesen deutlich angenehmer.", "surroundings, environment", "NOUN"),
            DeveloperCardSpec("empfehlen", "Welches Buch kannst du für den Urlaub empfehlen?", "to recommend", "VERB"),
            DeveloperCardSpec("selbstverständlich", "Hilfe unter Nachbarn ist hier ganz selbstverständlich.", "natural, a matter of course", "ADJ"),
            DeveloperCardSpec("Absicht", "Das war wirklich keine böse Absicht von mir.", "intention", "NOUN"),
            DeveloperCardSpec("behalten", "Die wichtigsten Redewendungen kann man leicht behalten.", "to keep, retain", "VERB"),
            DeveloperCardSpec("ausführlich", "Er hat den Weg zum Bahnhof ausführlich erklärt.", "in detail, thorough", "ADJ"),
            DeveloperCardSpec("Eindruck", "Der erste Eindruck vom kleinen Café war sofort positiv.", "impression", "NOUN"),
            DeveloperCardSpec("erreichen", "Zu Fuß erreichen wir den Markt in zehn Minuten.", "to reach", "VERB"),
            DeveloperCardSpec("mittlerweile", "Mittlerweile verstehe ich fast das ganze Gespräch ohne Hilfe.", "by now, meanwhile", "ADV"),
            DeveloperCardSpec("Zusammenhang", "Im Zusammenhang ergibt das neue Wort sofort Sinn.", "context, connection", "NOUN"),
            DeveloperCardSpec("erwähnen", "Sie wollte das kleine Detail beim Treffen kurz erwähnen.", "to mention", "VERB"),
            DeveloperCardSpec("angenehm", "Die Luft nach dem kurzen Sommerregen war sehr angenehm.", "pleasant", "ADJ")
        )
    ),
    DeveloperPackSpec(
        id = DEVELOPER_PACK_SPANISH,
        lang = "es",
        title = "Spanish from English · everyday",
        cards = listOf(
            DeveloperCardSpec("aprovechar", "Vamos a aprovechar la mañana fresca para caminar por el parque.", "to make the most of", "VERB"),
            DeveloperCardSpec("costumbre", "Leer diez minutos antes de dormir es una buena costumbre.", "habit, custom", "NOUN"),
            DeveloperCardSpec("sin embargo", "El viaje fue largo; sin embargo, valió la pena.", "however, nevertheless", "ADV"),
            DeveloperCardSpec("acordarse", "Nunca logra acordarse de dónde dejó las llaves.", "to remember", "VERB"),
            DeveloperCardSpec("sencillo", "Buscamos un método sencillo que funcione todos los días.", "simple, straightforward", "ADJ"),
            DeveloperCardSpec("alrededor", "Hay varios cafés tranquilos alrededor de la plaza.", "around", "ADV"),
            DeveloperCardSpec("lograr", "Con constancia vas a lograr leer noticias sin diccionario.", "to achieve, manage", "VERB"),
            DeveloperCardSpec("madrugada", "El tren salió de madrugada cuando las calles seguían vacías.", "early morning, dawn", "NOUN"),
            DeveloperCardSpec("mantener", "Es más fácil mantener un ritmo suave que estudiar con prisa.", "to maintain, keep", "VERB"),
            DeveloperCardSpec("cercano", "Nos vimos en un café cercano a la estación.", "nearby, close", "ADJ"),
            DeveloperCardSpec("mientras tanto", "Prepara el café; mientras tanto, yo abro las ventanas.", "meanwhile", "ADV"),
            DeveloperCardSpec("darse cuenta", "Tardó un segundo en darse cuenta de su error.", "to realise", "VERB"),
            DeveloperCardSpec("confianza", "Hablar en voz alta da mucha confianza al principio.", "confidence, trust", "NOUN"),
            DeveloperCardSpec("evitar", "Prefiero evitar las calles más ruidosas por la tarde.", "to avoid", "VERB"),
            DeveloperCardSpec("despacio", "Si lees más despacio, recuerdas mejor cada expresión.", "slowly", "ADV"),
            DeveloperCardSpec("detalle", "Ese pequeño detalle cambia por completo el sentido.", "detail", "NOUN"),
            DeveloperCardSpec("seguir", "Mañana vamos a seguir con el segundo capítulo.", "to continue, follow", "VERB"),
            DeveloperCardSpec("tranquilo", "Por la noche el barrio vuelve a estar tranquilo.", "calm, quiet", "ADJ"),
            DeveloperCardSpec("entorno", "Un entorno sin distracciones ayuda a concentrarse.", "environment, setting", "NOUN"),
            DeveloperCardSpec("elegir", "Puedes elegir las palabras que de verdad usas a diario.", "to choose", "VERB"),
            DeveloperCardSpec("a menudo", "Nos encontramos a menudo en el mercado los sábados.", "often", "ADV"),
            DeveloperCardSpec("recuerdo", "Guardo un recuerdo muy claro de aquel verano en Valencia.", "memory, keepsake", "NOUN"),
            DeveloperCardSpec("descubrir", "Cada paseo por el centro permite descubrir algo nuevo.", "to discover", "VERB"),
            DeveloperCardSpec("paciencia", "Aprender bien requiere paciencia y sesiones cortas.", "patience", "NOUN"),
            DeveloperCardSpec("compartir", "Me gusta compartir libros y apuntes con mis amigos.", "to share", "VERB"),
            DeveloperCardSpec("claro", "El ejemplo deja muy claro cómo se usa la palabra.", "clear", "ADJ"),
            DeveloperCardSpec("enseguida", "Salgo de casa y llego enseguida a la cafetería.", "right away, immediately", "ADV"),
            DeveloperCardSpec("propuesta", "Su propuesta para el fin de semana nos gustó a todos.", "proposal, idea", "NOUN"),
            DeveloperCardSpec("repasar", "Antes de cenar suelo repasar unas quince tarjetas.", "to review, go over", "VERB"),
            DeveloperCardSpec("constante", "Un avance constante vale más que un maratón aislado.", "steady, consistent", "ADJ"),
            DeveloperCardSpec("camino", "De camino al trabajo escucho un pódcast en español.", "way, path", "NOUN"),
            DeveloperCardSpec("entender", "Al ver la palabra en contexto es más fácil entender el tono.", "to understand", "VERB"),
            DeveloperCardSpec("todavía", "Todavía me queda una página antes de terminar hoy.", "still, yet", "ADV"),
            DeveloperCardSpec("esfuerzo", "Un esfuerzo breve cada día evita el cansancio.", "effort", "NOUN"),
            DeveloperCardSpec("volver", "Siempre es fácil volver al ritmo después de una pausa.", "to return", "VERB"),
            DeveloperCardSpec("cotidiano", "Me interesan sobre todo las expresiones de uso cotidiano.", "everyday, daily", "ADJ")
        )
    ),
    DeveloperPackSpec(
        id = DEVELOPER_PACK_FRENCH,
        lang = "fr",
        title = "French from English · everyday",
        cards = listOf(
            DeveloperCardSpec("pourtant", "Le texte semblait difficile, pourtant j'ai tout compris.", "yet, however", "ADV"),
            DeveloperCardSpec("habitude", "Lire quelques phrases le matin devient vite une habitude.", "habit", "NOUN"),
            DeveloperCardSpec("profiter", "Nous allons profiter du soleil pour déjeuner dehors.", "to enjoy, make use of", "VERB"),
            DeveloperCardSpec("quotidien", "Ce carnet rassemble des expressions du quotidien.", "everyday life", "NOUN"),
            DeveloperCardSpec("davantage", "Avec le contexte, on retient davantage de nuances.", "more, further", "ADV"),
            DeveloperCardSpec("reprendre", "Après quelques jours de pause, on peut reprendre calmement.", "to resume, pick up again", "VERB"),
            DeveloperCardSpec("quartier", "Il y a une petite librairie très calme dans ce quartier.", "neighbourhood, district", "NOUN"),
            DeveloperCardSpec("remarquer", "On finit par remarquer les tournures qui reviennent souvent.", "to notice", "VERB"),
            DeveloperCardSpec("paisible", "Le parc reste paisible tôt le dimanche matin.", "peaceful", "ADJ"),
            DeveloperCardSpec("cependant", "La météo annonce de la pluie ; cependant, l'air reste doux.", "however", "ADV"),
            DeveloperCardSpec("souvenir", "Cette mélodie me rappelle un vieux souvenir d'été.", "memory", "NOUN"),
            DeveloperCardSpec("éviter", "Un plan limité permet d'éviter la fatigue inutile.", "to avoid", "VERB"),
            DeveloperCardSpec("aisément", "Après plusieurs semaines, on reconnaît le mot aisément.", "easily", "ADV"),
            DeveloperCardSpec("démarche", "Cette démarche sobre privilégie la régularité.", "approach, step", "NOUN"),
            DeveloperCardSpec("retenir", "Il vaut mieux retenir une phrase entière qu'un mot isolé.", "to remember, retain", "VERB"),
            DeveloperCardSpec("proche", "La gare est très proche de notre hôtel.", "close, nearby", "ADJ"),
            DeveloperCardSpec("désormais", "Désormais, je révise dix minutes avant le dîner.", "from now on, nowadays", "ADV"),
            DeveloperCardSpec("rythme", "Chacun avance à son propre rythme sans pression.", "pace, rhythm", "NOUN"),
            DeveloperCardSpec("découvrir", "Un roman court aide à découvrir le français vivant.", "to discover", "VERB"),
            DeveloperCardSpec("net", "Le progrès devient beaucoup plus net au bout d'un mois.", "clear, distinct", "ADJ"),
            DeveloperCardSpec("parfois", "Parfois, un seul mot suffit pour débloquer toute la phrase.", "sometimes", "ADV"),
            DeveloperCardSpec("détail", "Ce petit détail rend la traduction beaucoup plus naturelle.", "detail", "NOUN"),
            DeveloperCardSpec("choisir", "Tu peux choisir librement tes propres paquets de cartes.", "to choose", "VERB"),
            DeveloperCardSpec("régulier", "Un travail régulier fonctionne mieux que les longues séances.", "steady, regular", "ADJ"),
            DeveloperCardSpec("ailleurs", "Par ailleurs, tout reste enregistré localement sur l'appareil.", "elsewhere, besides", "ADV"),
            DeveloperCardSpec("nuance", "La deuxième phrase montre une nuance intéressante.", "nuance, shade of meaning", "NOUN"),
            DeveloperCardSpec("poursuivre", "Nous allons poursuivre cette lecture demain soir.", "to continue, pursue", "VERB"),
            DeveloperCardSpec("fiable", "Ce dictionnaire de poche est simple et très fiable.", "reliable", "ADJ"),
            DeveloperCardSpec("aussitôt", "Dès qu'il a entendu la phrase, il a compris aussitôt.", "immediately", "ADV"),
            DeveloperCardSpec("repère", "Une bonne phrase d'exemple sert de repère durable.", "reference point, landmark", "NOUN"),
            DeveloperCardSpec("partager", "On peut partager un paquet de cartes sous forme de fichier.", "to share", "VERB"),
            DeveloperCardSpec("sobre", "Une interface sobre laisse toute la place au texte.", "clean, understated", "ADJ"),
            DeveloperCardSpec("pendant", "J'ai relu mes notes pendant le trajet en train.", "during", "ADP"),
            DeveloperCardSpec("progrès", "Les progrès se construisent doucement, semaine après semaine.", "progress", "NOUN"),
            DeveloperCardSpec("achever", "Il ne reste que trois cartes pour achever la séance.", "to finish, complete", "VERB"),
            DeveloperCardSpec("clarté", "La clarté d'une phrase compte plus que sa longueur.", "clarity", "NOUN")
        )
    ),
    DeveloperPackSpec(
        id = DEVELOPER_PACK_ITALIAN,
        lang = "it",
        title = "Italian from English · basics",
        cards = listOf(
            DeveloperCardSpec("abitudine", "Studiare dieci minuti al mattino è un'ottima abitudine.", "habit", "NOUN"),
            DeveloperCardSpec("tuttavia", "Il libro è breve; tuttavia offre molti spunti utili.", "however, yet", "ADV"),
            DeveloperCardSpec("ricordare", "Leggere la frase intera aiuta a ricordare il significato.", "to remember", "VERB"),
            DeveloperCardSpec("semplice", "Cerco uno strumento semplice e senza distrazioni.", "simple", "ADJ"),
            DeveloperCardSpec("quartiere", "In questo quartiere ci sono molte botteghe storiche.", "neighbourhood", "NOUN"),
            DeveloperCardSpec("scegliere", "Puoi scegliere quali mazzi studiare questa settimana.", "to choose", "VERB"),
            DeveloperCardSpec("subito", "Nel contesto il senso della parola è chiaro subito.", "immediately, right away", "ADV"),
            DeveloperCardSpec("progresso", "Dopo due mesi si nota un progresso reale.", "progress", "NOUN"),
            DeveloperCardSpec("evitare", "Una sessione breve aiuta a evitare la stanchezza.", "to avoid", "VERB"),
            DeveloperCardSpec("tranquillo", "La sera il centro diventa molto più tranquillo.", "quiet, calm", "ADJ"),
            DeveloperCardSpec("intanto", "Prendo due caffè; intanto cerca un tavolo vicino alla finestra.", "meanwhile", "ADV"),
            DeveloperCardSpec("dettaglio", "Ogni piccolo dettaglio rende la frase più viva.", "detail", "NOUN"),
            DeveloperCardSpec("scoprire", "Leggere ogni giorno permette di scoprire nuove espressioni.", "to discover", "VERB"),
            DeveloperCardSpec("costante", "Un ritmo costante batte sempre lo studio frettoloso.", "steady, consistent", "ADJ"),
            DeveloperCardSpec("spesso", "Camminiamo spesso lungo il fiume prima di cena.", "often", "ADV"),
            DeveloperCardSpec("pazienza", "Ci vuole un po' di pazienza per consolidare la memoria.", "patience", "NOUN"),
            DeveloperCardSpec("riprendere", "Dopo una vacanza è facile riprendere senza accumulare debito.", "to resume", "VERB"),
            DeveloperCardSpec("chiaro", "L'esempio rende il verbo subito chiaro.", "clear", "ADJ"),
            DeveloperCardSpec("ormai", "Ormai riconosco queste espressioni senza esitare.", "by now, already", "ADV"),
            DeveloperCardSpec("percorso", "Ogni lingua è un percorso lento ma gratificante.", "path, journey", "NOUN"),
            DeveloperCardSpec("condividere", "Puoi condividere i tuoi mazzi come semplici file.", "to share", "VERB"),
            DeveloperCardSpec("quotidiano", "Mi piacciono le parole dell'italiano quotidiano.", "everyday", "ADJ"),
            DeveloperCardSpec("comunque", "Pioveva forte, ma siamo usciti comunque.", "anyway, still", "ADV"),
            DeveloperCardSpec("fiducia", "La pratica regolare costruisce fiducia giorno dopo giorno.", "confidence, trust", "NOUN")
        )
    )
)

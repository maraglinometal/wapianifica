WA PIANIFICA - progetto Android Studio (per Galaxy S7 Edge, Android 9)

1. Apri Android Studio -> File > Open -> scegli la cartella WaPianifica
2. Attendi la sincronizzazione Gradle (scarica da solo il necessario)
3. Collega l'S7 Edge (Debug USB attivo) e premi Run, oppure Build > Build APK
4. Sul telefono: Impostazioni > Accessibilita' > attiva "WA Pianifica"
5. Escludi l'app dal risparmio batteria (c'e' il pulsante nell'app)
6. Blocco schermo su "Scorrimento" o "Nessuno" per gli invii automatici

COMPILAZIONE ONLINE CON GITHUB
1. Crea account su github.com, poi "New repository" (nome: WaPianifica, Private va bene)
2. Clicca "uploading an existing file" e trascina TUTTO il contenuto della cartella
   WaPianifica (comprese le cartelle app e .github). Poi "Commit changes".
3. Vai nel tab "Actions": parte da sola la compilazione (3-6 minuti).
4. Clicca sull'ultima esecuzione verde, in fondo "Artifacts" > WaPianifica-apk: scarica lo zip,
   dentro c'e' app-debug.apk. Copialo sul telefono e installalo.

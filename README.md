# Essential doppio click

App Android per telefoni Nothing: un doppio click del pulsante Essential apre l'app che scegli.
Non usa Shizuku, root o PC, non chiede permessi di rete e non crea log.

## Uso

1. Installa l'APK e apri **Essential doppio click**.
2. Scegli un'app dall'elenco o scrivi il nome del pacchetto, ad esempio `com.android.settings`.
3. **Avvia ora** la apre subito, **Imposta doppio click** la assegna al pulsante.
4. Tocca **Apri impostazioni accessibilità** e accendi il servizio. Va fatto una volta sola:
   Android lo riattiva dopo ogni riavvio, allo sblocco del telefono.

Se Android blocca l'interruttore con «Impostazione con restrizioni»: Impostazioni > App >
Essential doppio click > menu in alto a destra > Consenti impostazioni con restrizioni.

## Come funziona

Un servizio di accessibilità riceve i tasti fisici e cerca due pressioni entro 500 ms del
tasto con codice hardware 250 (Nothing Phone (4a)). Gli altri tasti passano invariati e il
contenuto dello schermo non viene letto. Su altri modelli il codice può essere diverso: si cambia in
`KeyService.java`.

La funzione originale del pulsante va disattivata a parte, altrimenti può aprirsi anche quella.

## Compilazione

GitHub Actions compila l'APK a ogni push: **Actions** > ultima esecuzione > **Artifacts**.
In locale servono JDK 17, Android SDK e Gradle 8.13: `gradle assembleDebug`.

L'APK ha una firma di debug che cambia a ogni compilazione su GitHub: per passare a una nuova
versione va prima disinstallata la precedente, e l'app da aprire va reimpostata.

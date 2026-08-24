# Regole minime per la build release del Segugio.

# androidx.security:security-crypto usa Tink internamente per la cifratura:
# alcune sue classi vengono referenziate per riflessione, va protetta da
# rimozione/rinomina aggressiva di R8.
-keep class com.google.crypto.tink.** { *; }
-dontwarn com.google.crypto.tink.**

# androidx.biometric (BiometricPrompt in DiaryActivity)
-keep class androidx.biometric.** { *; }

# Google Play Billing (acquisto Segugio Plus): la libreria porta le sue
# regole consumer di default, ma le rendiamo esplicite per sicurezza, così
# R8 non tocca mai le classi che gestiscono l'acquisto.
-keep class com.android.billingclient.** { *; }
-dontwarn com.android.billingclient.**

# Mantiene informazioni utili per leggere eventuali stack trace di crash
# in produzione, senza esporre nomi di variabili/logica interna.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

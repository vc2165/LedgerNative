# Keep receivers referenced from the manifest (R8 keeps these by default; listed for clarity)
-keep class com.vinay.ledger.ReminderReceiver
-keep class com.vinay.ledger.BootReceiver
-keep class com.vinay.cardvault.ReminderReceiver
-keep class com.vinay.cardvault.BootReceiver

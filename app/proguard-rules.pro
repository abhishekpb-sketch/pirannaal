# Room entities (also read/written to backup files by field name).
-keep class app.pirannaal.data.** { *; }
# Enum names are stored in settings, the database and backups: never rename them,
# or an update would silently reset preferences.
-keepclassmembers enum app.pirannaal.** { *; }
-keepnames enum app.pirannaal.** { *; }

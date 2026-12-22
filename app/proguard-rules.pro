# Room entities (also read/written to backup files by field name).
-keep class app.pirannaal.data.** { *; }
# Enum names are stored in settings, the database and backups: never rename them,
# or an update would silently reset preferences.
-keepclassmembers enum app.pirannaal.** { *; }
-keepnames enum app.pirannaal.** { *; }

# ML Kit (screenshot import) builds its parts by reflection from names in the manifest. R8 keeps those
# class names but drops their unused-looking constructors, and text recognition then crashes on start.
-keep class * implements com.google.firebase.components.ComponentRegistrar { <init>(); }

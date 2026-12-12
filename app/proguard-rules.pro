# Xposed API is provided by LSPosed at runtime.
-dontwarn de.robv.android.xposed.**
-keep class de.robv.android.xposed.** { *; }

# The entry class is referenced by name from assets/xposed_init.
-keep class com.frostfall.snow.hook.HookEntry { *; }
-keep class com.frostfall.snow.hook.** { *; }

# Keep the provider reachable across processes.
-keep class com.frostfall.snow.provider.SnowProvider { *; }

# Keep config model field names for JSON round-trip.
-keep class com.frostfall.snow.data.SnowConfig { *; }

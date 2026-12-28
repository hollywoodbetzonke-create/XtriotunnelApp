# Keep org.json classes intact for offline JSONObject/JSONArray persistence
-keep class org.json.** { *; }

# Keep data models in case stack traces or Compose tools reference names
-keep class com.nh.xtriotunnelapp.model.** { *; }
-keep class com.nh.xtriotunnelapp.data.backend.** { *; }
-keep class com.nh.xtriotunnelapp.BackendConfig { *; }

# Prevent R8 warnings on Kotlin coroutines optional classes
-dontwarn kotlinx.coroutines.**
-dontwarn kotlin.reflect.**

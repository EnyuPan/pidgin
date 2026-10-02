package ca.uwaterloo.cs346.pidgin.data.remote

/**
 * Where the Supabase project lives. Values come from local.properties through BuildConfig;
 * when they are missing the app runs local-only.
 */
data class SupabaseConfig(val url: String, val anonKey: String) {
    val isConfigured: Boolean get() = url.isNotBlank() && anonKey.isNotBlank()
}

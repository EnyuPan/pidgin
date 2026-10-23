package ca.uwaterloo.cs346.pidgin.data

internal object SupabaseConfig {
    const val PROJECT_URL = "https://ojrynvhbxhzttrdegdmi.supabase.co"
    const val PUBLISHABLE_KEY = "sb_publishable__RnBLA37I0T_0x_KxPOL6A_8Dl08h7i"
}

// Lets other data-layer repositories make signed-in requests without
// exposing the access token to the domain or UI layers.
interface SupabaseSession {
    val accessToken: String?
}

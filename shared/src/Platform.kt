package ca.uwaterloo.cs346.pidgin

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform

package ca.uwaterloo.cs346.pidgin.data.local

import ca.uwaterloo.cs346.pidgin.domain.model.LetterTemplate
import ca.uwaterloo.cs346.pidgin.domain.model.Place

/**
 * Content that ships with the app. Places can later come from a geocoding API and
 * templates from Supabase without changing anything above the data layer.
 */
object BuiltInContent {
    val places: List<Place> = listOf(
        place("Waterloo", "Canada", 43.4643, -80.5204),
        place("Toronto", "Canada", 43.6532, -79.3832),
        place("Ottawa", "Canada", 45.4215, -75.6972),
        place("Montreal", "Canada", 45.5019, -73.5674),
        place("Halifax", "Canada", 44.6488, -63.5752),
        place("Calgary", "Canada", 51.0447, -114.0719),
        place("Vancouver", "Canada", 49.2827, -123.1207),
        place("New York", "United States", 40.7128, -74.0060),
        place("Chicago", "United States", 41.8781, -87.6298),
        place("San Francisco", "United States", 37.7749, -122.4194),
        place("Los Angeles", "United States", 34.0522, -118.2437),
        place("Mexico City", "Mexico", 19.4326, -99.1332),
        place("São Paulo", "Brazil", -23.5505, -46.6333),
        place("Buenos Aires", "Argentina", -34.6037, -58.3816),
        place("Lima", "Peru", -12.0464, -77.0428),
        place("London", "United Kingdom", 51.5072, -0.1276),
        place("Dublin", "Ireland", 53.3498, -6.2603),
        place("Paris", "France", 48.8566, 2.3522),
        place("Lisbon", "Portugal", 38.7223, -9.1393),
        place("Madrid", "Spain", 40.4168, -3.7038),
        place("Rome", "Italy", 41.9028, 12.4964),
        place("Berlin", "Germany", 52.5200, 13.4050),
        place("Amsterdam", "Netherlands", 52.3676, 4.9041),
        place("Stockholm", "Sweden", 59.3293, 18.0686),
        place("Athens", "Greece", 37.9838, 23.7275),
        place("Istanbul", "Türkiye", 41.0082, 28.9784),
        place("Cairo", "Egypt", 30.0444, 31.2357),
        place("Lagos", "Nigeria", 6.5244, 3.3792),
        place("Nairobi", "Kenya", -1.2921, 36.8219),
        place("Cape Town", "South Africa", -33.9249, 18.4241),
        place("Dubai", "United Arab Emirates", 25.2048, 55.2708),
        place("Mumbai", "India", 19.0760, 72.8777),
        place("Delhi", "India", 28.6139, 77.2090),
        place("Bangkok", "Thailand", 13.7563, 100.5018),
        place("Singapore", "Singapore", 1.3521, 103.8198),
        place("Hong Kong", "China", 22.3193, 114.1694),
        place("Shanghai", "China", 31.2304, 121.4737),
        place("Beijing", "China", 39.9042, 116.4074),
        place("Seoul", "South Korea", 37.5665, 126.9780),
        place("Tokyo", "Japan", 35.6762, 139.6503),
        place("Manila", "Philippines", 14.5995, 120.9842),
        place("Sydney", "Australia", -33.8688, 151.2093),
        place("Melbourne", "Australia", -37.8136, 144.9631),
        place("Auckland", "New Zealand", -36.8509, 174.7645)
    )

    val templates: List<LetterTemplate> = listOf(
        LetterTemplate("birthday", "A birthday", "Another year of you, which I count as luck."),
        LetterTemplate("apology", "An apology", "I've been turning it over, and you were right."),
        LetterTemplate("thank-you", "A thank you", "You didn't have to, and you did."),
        LetterTemplate("love-letter", "A love letter", "I'll say it slowly this time."),
        LetterTemplate("invitation", "An invitation", "Come. Bring nothing but yourself."),
        LetterTemplate("future-self", "To my future self", "By the time this lands, I hope...")
    )

    private fun place(name: String, country: String, latitude: Double, longitude: Double) = Place(
        id = name.lowercase().replace(' ', '-'),
        name = name,
        country = country,
        latitude = latitude,
        longitude = longitude
    )
}

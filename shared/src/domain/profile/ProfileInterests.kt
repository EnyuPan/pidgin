package ca.uwaterloo.cs346.pidgin.domain.profile

object ProfileInterests {
    const val MAX_INTERESTS = 3

    val categories: Map<String, List<String>> = mapOf(
        "Arts" to listOf("Art", "Music", "Photography", "Writing"),
        "Leisure" to listOf("Reading", "Cooking", "Games", "Board games", "Movies"),
        "Outdoors" to listOf("Gardening", "Hiking", "Rock climbing", "Sports", "Travel"),
        "Science" to listOf("Astronomy", "Biology", "Chemistry", "Technology")
    )

    val all = categories.values.flatten().toSet()
}

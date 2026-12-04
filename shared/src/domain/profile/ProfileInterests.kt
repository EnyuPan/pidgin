package ca.uwaterloo.cs346.pidgin.domain.profile

object ProfileInterests {
    const val MAX_INTERESTS = 3

    val categories: Map<String, List<String>> = mapOf(
        "Arts" to listOf(
            "Painting",
            "DIY",
            "Music",
            "Photography",
            "Fashion",
            "Writing"
        ),
        "Leisure" to listOf(
            "Cooking",
            "Pets",
            "Family",
            "Board games",
            "Collecting"
        ),
        "Media" to listOf(
            "Books",
            "Movies",
            "Video games",
            "TV",
            "Podcasts"
        ),
        "Outdoors" to listOf(
            "Athletics",
            "Gardening",
            "Hiking",
            "Rock climbing",
            "Travel"
        ),
        "Subjects" to listOf(
            "Science",
            "Technology",
            "History",
            "Geography",
            "Philosophy",
            "Math"
        ),
        "Personal" to listOf(
            "Journaling",
            "Meditation",
            "Faith",
            "Passion seeking",
            "Pondering the big questions"
        )
    )

    val all = categories.values.flatten().toSet()
}

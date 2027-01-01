package io.github.thorleds

/** Créations, ambiances et favoris dans un fichier texte, pour les garder ou les partager. */
data class Backup(
    val creations: List<Creation>,
    val looks: List<LedConfig>,
    val favorites: List<Effect>,
    /** Identifiants des créations favorites. */
    val starred: List<String>,
) {
    fun encode() = buildList {
        add(HEADER)
        creations.forEach { add("creation=" + it.encode()) }
        looks.forEach { add("look=" + Looks.encode(it)) }
        favorites.forEach { add("favorite=" + it.name) }
        starred.forEach { add("starred=$it") }
    }.joinToString("\n", postfix = "\n")

    /**
     * Ajoute [other] à cette sauvegarde, sans rien retirer ni remplacer. Ce qui est déjà là n'est pas
     * ajouté en double, et ce qui dépasse les limites de l'application est laissé de côté.
     */
    fun plus(other: Backup, newId: () -> String): Merge {
        val all = creations.toMutableList()
        val ids = mutableMapOf<String, String>() // identifiant du fichier → identifiant ici
        var skipped = 0
        for (creation in other.creations) {
            val same = all.find { it.copy(id = creation.id) == creation }
            when {
                same != null -> ids[creation.id] = same.id
                all.size >= Creation.MAX_COUNT -> skipped++
                else -> {
                    val added = if (all.any { it.id == creation.id }) creation.copy(id = newId()) else creation
                    ids[creation.id] = added.id
                    all += added
                }
            }
        }
        val wanted = (looks + other.looks).distinct()
        val kept = wanted.take(Looks.MAX)
        return Merge(
            Backup(
                all, kept, (favorites + other.favorites).distinct(), (starred + other.starred.mapNotNull { ids[it] }).distinct(),
            ),
            added = all.size - creations.size + kept.size - looks.size,
            skipped = skipped + wanted.size - kept.size,
        )
    }

    data class Merge(val result: Backup, val added: Int, val skipped: Int)

    companion object {
        private const val HEADER = "THOR-LEDS 1"
        const val MAX_BYTES = 1_000_000

        /** null si ce n'est pas une sauvegarde. Les lignes abîmées ou inconnues sont ignorées. */
        fun decode(text: String): Backup? {
            val lines = text.lines()
            if (lines.first().trim() != HEADER) return null
            fun values(key: String) = lines.filter { it.startsWith("$key=") }.map { it.substringAfter('=').trim() }
            return Backup(
                values("creation").mapNotNull(Creation::decode).distinctBy { it.id },
                values("look").mapNotNull(Looks::decode),
                values("favorite").mapNotNull { name -> Effect.entries.find { it.name == name && it != Effect.CUSTOM } },
                values("starred"),
            )
        }
    }
}

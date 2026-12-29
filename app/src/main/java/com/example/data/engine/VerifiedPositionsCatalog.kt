package com.example.data.engine

import com.example.data.model.Player

/**
 * Verified real-world position profiles (primary, secondary positions, preferred foot)
 * for well-known football players so API generic labels ("Defender"/"Forward") or
 * missing secondary positions never cause wrong flank assignments or false warnings.
 *
 * Players NOT present in this catalog are NOT guessed — if the API omits a specific role
 * or preferred foot, the player is tagged with "unverified" in [Player.positionReportNote].
 */
data class VerifiedPositionProfile(
    val primaryPos: String,
    val secondaryPos: List<String>,
    val preferredFoot: String, // "يمين", "شمال", "الاتنين"
    val sourceNote: String = "بيانات مراكز موثّقة",
)

object VerifiedPositionsCatalog {

    private val RAW_PROFILES: Map<String, VerifiedPositionProfile> = mapOf(
        // Real Madrid
        "Kylian Mbappé" to VerifiedPositionProfile("ST", listOf("LW", "SS"), "يمين"),
        "Vinícius Júnior" to VerifiedPositionProfile("LW", listOf("ST", "LM"), "يمين"),
        "Jude Bellingham" to VerifiedPositionProfile("AM", listOf("CM", "SS"), "يمين"),
        "Federico Valverde" to VerifiedPositionProfile("CM", listOf("RM", "RW", "DM"), "يمين"),
        "Aurélien Tchouaméni" to VerifiedPositionProfile("DM", listOf("CB", "CM"), "يمين"),
        "Eduardo Camavinga" to VerifiedPositionProfile("CM", listOf("DM", "LB"), "شمال"),
        "Antonio Rüdiger" to VerifiedPositionProfile("CB", emptyList(), "يمين"),
        "Éder Militão" to VerifiedPositionProfile("CB", listOf("RB"), "يمين"),
        "Thibaut Courtois" to VerifiedPositionProfile("GK", emptyList(), "شمال"),
        "Arda Güler" to VerifiedPositionProfile("AM", listOf("RW", "RM"), "شمال"),
        "Brahim Díaz" to VerifiedPositionProfile("AM", listOf("RW", "LW"), "الاتنين"),
        "Trent Alexander-Arnold" to VerifiedPositionProfile("RB", listOf("RWB", "CM", "RM"), "يمين"),
        "Rodrygo" to VerifiedPositionProfile("RW", listOf("LW", "ST", "SS"), "يمين"),
        "Luka Modrić" to VerifiedPositionProfile("CM", listOf("AM", "DM"), "يمين"),
        "Dani Carvajal" to VerifiedPositionProfile("RB", listOf("RWB"), "يمين"),
        "Ferland Mendy" to VerifiedPositionProfile("LB", listOf("LWB"), "شمال"),
        "David Alaba" to VerifiedPositionProfile("CB", listOf("LB", "DM"), "شمال"),
        "Endrick" to VerifiedPositionProfile("ST", listOf("RW"), "شمال"),

        // Inter / Serie A
        "Denzel Dumfries" to VerifiedPositionProfile("RB", listOf("RWB", "RM"), "يمين"),
        "Lautaro Martínez" to VerifiedPositionProfile("ST", listOf("SS"), "يمين"),
        "Marcus Thuram" to VerifiedPositionProfile("ST", listOf("LW", "SS"), "يمين"),
        "Nicolò Barella" to VerifiedPositionProfile("CM", listOf("DM", "AM"), "يمين"),
        "Alessandro Bastoni" to VerifiedPositionProfile("CB", listOf("LB"), "شمال"),
        "Federico Dimarco" to VerifiedPositionProfile("LWB", listOf("LB", "LM"), "شمال"),
        "Hakan Çalhanoğlu" to VerifiedPositionProfile("DM", listOf("CM", "AM"), "يمين"),
        "Yann Sommer" to VerifiedPositionProfile("GK", emptyList(), "يمين"),
        "Rafael Leão" to VerifiedPositionProfile("LW", listOf("LM", "ST"), "يمين"),
        "Theo Hernández" to VerifiedPositionProfile("LB", listOf("LWB", "LM"), "شمال"),
        "Mike Maignan" to VerifiedPositionProfile("GK", emptyList(), "يمين"),
        "Christian Pulisic" to VerifiedPositionProfile("RW", listOf("LW", "AM"), "يمين"),
        "Khvicha Kvaratskhelia" to VerifiedPositionProfile("LW", listOf("RW", "LM", "SS"), "يمين"),
        "Victor Osimhen" to VerifiedPositionProfile("ST", emptyList(), "يمين"),

        // Barcelona / Atlético / La Liga
        "Lamine Yamal" to VerifiedPositionProfile("RW", listOf("RM", "AM"), "شمال"),
        "Pedri" to VerifiedPositionProfile("CM", listOf("AM", "LM"), "يمين"),
        "Raphinha" to VerifiedPositionProfile("RW", listOf("LW", "AM", "RM"), "شمال"),
        "Robert Lewandowski" to VerifiedPositionProfile("ST", emptyList(), "يمين"),
        "Gavi" to VerifiedPositionProfile("CM", listOf("AM", "DM"), "يمين"),
        "Frenkie de Jong" to VerifiedPositionProfile("CM", listOf("DM"), "يمين"),
        "Pau Cubarsí" to VerifiedPositionProfile("CB", emptyList(), "يمين"),
        "Alejandro Balde" to VerifiedPositionProfile("LB", listOf("LWB", "LM"), "شمال"),
        "Jules Koundé" to VerifiedPositionProfile("RB", listOf("CB"), "يمين"),
        "Dani Olmo" to VerifiedPositionProfile("AM", listOf("LW", "CM", "SS"), "يمين"),
        "Marc-André ter Stegen" to VerifiedPositionProfile("GK", emptyList(), "يمين"),
        "Julián Álvarez" to VerifiedPositionProfile("ST", listOf("SS", "RW", "LW"), "يمين"),
        "Antoine Griezmann" to VerifiedPositionProfile("SS", listOf("AM", "ST", "RW"), "شمال"),
        "Jan Oblak" to VerifiedPositionProfile("GK", emptyList(), "يمين"),
        "Nico Williams" to VerifiedPositionProfile("LW", listOf("RW", "LM"), "يمين"),

        // Premier League
        "Erling Haaland" to VerifiedPositionProfile("ST", emptyList(), "شمال"),
        "Rodri" to VerifiedPositionProfile("DM", listOf("CM"), "يمين"),
        "Kevin De Bruyne" to VerifiedPositionProfile("AM", listOf("CM", "RM"), "يمين"),
        "Phil Foden" to VerifiedPositionProfile("AM", listOf("RW", "LW", "CM"), "شمال"),
        "Bernardo Silva" to VerifiedPositionProfile("RM", listOf("CM", "AM", "RW"), "شمال"),
        "Rúben Dias" to VerifiedPositionProfile("CB", emptyList(), "يمين"),
        "Joško Gvardiol" to VerifiedPositionProfile("LB", listOf("CB", "LWB"), "شمال"),
        "John Stones" to VerifiedPositionProfile("CB", listOf("DM", "RB"), "يمين"),
        "Ederson" to VerifiedPositionProfile("GK", emptyList(), "شمال"),
        "Omar Marmoush" to VerifiedPositionProfile("ST", listOf("LW", "SS", "RW"), "يمين"),
        "Bukayo Saka" to VerifiedPositionProfile("RW", listOf("RM", "LB", "LWB"), "شمال"),
        "Declan Rice" to VerifiedPositionProfile("DM", listOf("CM", "CB"), "يمين"),
        "William Saliba" to VerifiedPositionProfile("CB", emptyList(), "يمين"),
        "Gabriel Magalhães" to VerifiedPositionProfile("CB", emptyList(), "شمال"),
        "Martin Ødegaard" to VerifiedPositionProfile("AM", listOf("CM", "RM"), "شمال"),
        "Jurriën Timber" to VerifiedPositionProfile("RB", listOf("LB", "CB"), "يمين"),
        "David Raya" to VerifiedPositionProfile("GK", emptyList(), "يمين"),
        "Martín Zubimendi" to VerifiedPositionProfile("DM", listOf("CM"), "يمين"),
        "Viktor Gyökeres" to VerifiedPositionProfile("ST", listOf("LW"), "يمين"),
        "Mohamed Salah" to VerifiedPositionProfile("RW", listOf("RM", "ST", "SS"), "شمال"),
        "Virgil van Dijk" to VerifiedPositionProfile("CB", emptyList(), "يمين"),
        "Alisson" to VerifiedPositionProfile("GK", emptyList(), "يمين"),
        "Ibrahima Konaté" to VerifiedPositionProfile("CB", emptyList(), "يمين"),
        "Alexis Mac Allister" to VerifiedPositionProfile("CM", listOf("DM", "AM"), "يمين"),
        "Ryan Gravenberch" to VerifiedPositionProfile("DM", listOf("CM"), "يمين"),
        "Dominik Szoboszlai" to VerifiedPositionProfile("AM", listOf("CM", "RM", "RW"), "يمين"),
        "Luis Díaz" to VerifiedPositionProfile("LW", listOf("ST", "LM"), "يمين"),
        "Alexander Isak" to VerifiedPositionProfile("ST", listOf("LW", "SS"), "يمين"),
        "Florian Wirtz" to VerifiedPositionProfile("AM", listOf("LW", "SS", "CM"), "يمين"),
        "Cole Palmer" to VerifiedPositionProfile("AM", listOf("RW", "RM", "SS"), "شمال"),
        "Reece James" to VerifiedPositionProfile("RB", listOf("RWB", "DM", "CB"), "يمين"),
        "Marc Cucurella" to VerifiedPositionProfile("LB", listOf("LWB", "LM"), "شمال"),
        "Moisés Caicedo" to VerifiedPositionProfile("DM", listOf("CM", "RB"), "يمين"),
        "Enzo Fernández" to VerifiedPositionProfile("CM", listOf("DM", "AM"), "يمين"),
        "Nicolas Jackson" to VerifiedPositionProfile("ST", listOf("LW"), "يمين"),
        "Bruno Fernandes" to VerifiedPositionProfile("AM", listOf("CM", "RW", "RM"), "يمين"),
        "Amad Diallo" to VerifiedPositionProfile("RW", listOf("RM", "AM"), "شمال"),
        "André Onana" to VerifiedPositionProfile("GK", emptyList(), "يمين"),
        "Noussair Mazraoui" to VerifiedPositionProfile("RB", listOf("LB", "RWB", "LWB"), "يمين"),
        "Bryan Mbeumo" to VerifiedPositionProfile("RW", listOf("ST", "RM"), "شمال"),
        "Bruno Guimarães" to VerifiedPositionProfile("CM", listOf("DM"), "يمين"),
        "Sandro Tonali" to VerifiedPositionProfile("DM", listOf("CM"), "يمين"),
        "Micky van de Ven" to VerifiedPositionProfile("CB", listOf("LB"), "شمال"),
        "Son Heung-min" to VerifiedPositionProfile("LW", listOf("ST", "LM", "RW"), "الاتنين"),
        "Jordan Pickford" to VerifiedPositionProfile("GK", emptyList(), "شمال"),
        "Emiliano Martínez" to VerifiedPositionProfile("GK", emptyList(), "يمين"),

        // Bundesliga / Ligue 1 / Europe
        "Harry Kane" to VerifiedPositionProfile("ST", listOf("SS", "AM"), "يمين"),
        "Jamal Musiala" to VerifiedPositionProfile("AM", listOf("LW", "CM", "RW"), "يمين"),
        "Michael Olise" to VerifiedPositionProfile("RW", listOf("RM", "AM"), "شمال"),
        "Joshua Kimmich" to VerifiedPositionProfile("DM", listOf("RB", "CM"), "يمين"),
        "Alphonso Davies" to VerifiedPositionProfile("LB", listOf("LWB", "LM", "LW"), "شمال"),
        "Dayot Upamecano" to VerifiedPositionProfile("CB", emptyList(), "يمين"),
        "Manuel Neuer" to VerifiedPositionProfile("GK", emptyList(), "يمين"),
        "Serhou Guirassy" to VerifiedPositionProfile("ST", emptyList(), "يمين"),
        "Gregor Kobel" to VerifiedPositionProfile("GK", emptyList(), "يمين"),
        "Ousmane Dembélé" to VerifiedPositionProfile("RW", listOf("LW", "ST", "AM"), "الاتنين"),
        "Vitinha" to VerifiedPositionProfile("CM", listOf("DM", "AM"), "يمين"),
        "João Neves" to VerifiedPositionProfile("CM", listOf("DM"), "يمين"),
        "Achraf Hakimi" to VerifiedPositionProfile("RB", listOf("RWB", "RM", "LB"), "يمين"),
        "Nuno Mendes" to VerifiedPositionProfile("LB", listOf("LWB", "LM"), "شمال"),
        "Marquinhos" to VerifiedPositionProfile("CB", listOf("DM", "RB"), "يمين"),
        "Fabián Ruiz" to VerifiedPositionProfile("CM", listOf("DM", "AM"), "شمال"),
        "Désiré Doué" to VerifiedPositionProfile("LW", listOf("RW", "AM"), "يمين"),
        "Gianluigi Donnarumma" to VerifiedPositionProfile("GK", emptyList(), "يمين"),
        "Diogo Costa" to VerifiedPositionProfile("GK", emptyList(), "يمين"),

        // World Legends / Saudi / African Stars
        "Lionel Messi" to VerifiedPositionProfile("RW", listOf("AM", "SS", "ST"), "شمال"),
        "Cristiano Ronaldo" to VerifiedPositionProfile("ST", listOf("LW", "SS"), "يمين"),
        "Neymar" to VerifiedPositionProfile("LW", listOf("AM", "SS"), "يمين"),
        "Sadio Mané" to VerifiedPositionProfile("LW", listOf("ST", "RW", "LM"), "يمين"),
        "Riyad Mahrez" to VerifiedPositionProfile("RW", listOf("RM", "AM"), "شمال"),
        "Kalidou Koulibaly" to VerifiedPositionProfile("CB", emptyList(), "يمين"),
        "Yassine Bounou" to VerifiedPositionProfile("GK", emptyList(), "شمال"),
        "Sofyan Amrabat" to VerifiedPositionProfile("DM", listOf("CM"), "يمين"),
        "Youssef En-Nesyri" to VerifiedPositionProfile("ST", emptyList(), "شمال"),
        "Ademola Lookman" to VerifiedPositionProfile("LW", listOf("SS", "ST", "RW"), "يمين"),
        "Mohamed Kudus" to VerifiedPositionProfile("RW", listOf("AM", "CM", "ST"), "شمال"),
        "Thomas Partey" to VerifiedPositionProfile("DM", listOf("CM", "RB"), "يمين"),
        "Ismaïl Bennacer" to VerifiedPositionProfile("DM", listOf("CM"), "شمال"),
        "Franck Kessié" to VerifiedPositionProfile("CM", listOf("DM"), "يمين"),
        "Mostafa Mohamed" to VerifiedPositionProfile("ST", emptyList(), "يمين"),
        "Mahmoud Trezeguet" to VerifiedPositionProfile("LW", listOf("LM", "RW"), "يمين"),
        "Mohamed El Shenawy" to VerifiedPositionProfile("GK", emptyList(), "يمين"),
        "Emam Ashour" to VerifiedPositionProfile("CM", listOf("AM", "DM", "RM"), "يمين"),
        "Ahmed Sayed Zizo" to VerifiedPositionProfile("RW", listOf("RM", "LW", "AM"), "يمين"),
        "Hussein El Shahat" to VerifiedPositionProfile("RW", listOf("LW", "RM", "AM"), "يمين"),
        "Wessam Abou Ali" to VerifiedPositionProfile("ST", listOf("LW"), "يمين"),
        "Mohamed Abdelmonem" to VerifiedPositionProfile("CB", emptyList(), "يمين"),
        "Hamdi Fathy" to VerifiedPositionProfile("DM", listOf("CM", "CB"), "يمين"),
        "Ramy Rabia" to VerifiedPositionProfile("CB", listOf("DM"), "يمين"),
        "Ronwen Williams" to VerifiedPositionProfile("GK", emptyList(), "يمين"),
        "Teboho Mokoena" to VerifiedPositionProfile("DM", listOf("CM"), "يمين"),
        "Percy Tau" to VerifiedPositionProfile("RW", listOf("SS", "AM", "LW"), "شمال"),
    )

    private val normalizedIndex: Map<String, VerifiedPositionProfile> by lazy {
        RAW_PROFILES.mapKeys { normalizeKey(it.key) }
    }

    private fun normalizeKey(name: String): String =
        WorldCatalog.plain(name).replace(Regex("[^a-z0-9 ]"), " ").replace(Regex("\\s+"), " ").trim()

    fun lookup(playerName: String): VerifiedPositionProfile? {
        val key = normalizeKey(playerName)
        if (key.isEmpty()) return null
        normalizedIndex[key]?.let { return it }
        // Safe last-name + exact substring match for players with middle names (e.g., "Kylian Mbappé Lottin")
        return normalizedIndex.entries.firstOrNull { (k, _) ->
            k.length >= 6 && (key.contains(k) || k.contains(key))
        }?.value
    }

    /**
     * Applies verified primary/secondary/foot data to any player whose positions have NOT been
     * manually edited by the user (`positionVerifiedByUser == false`).
     * Never invents data for unknown players.
     */
    fun applyVerifiedProfileIfMissing(player: Player): Player {
        if (player.positionVerifiedByUser) return player
        val profile = lookup(player.name) ?: return player
        val primary = PositionSystemEngine.normalizePosCode(profile.primaryPos)
        val secondaries = profile.secondaryPos
            .map { PositionSystemEngine.normalizePosCode(it) }
            .filter { it != primary && (primary == "GK" || it != "GK") }
            .distinct()
        val mergedSecondaries = (secondaries + player.secondaryPosCodes.map { PositionSystemEngine.normalizePosCode(it) })
            .filter { it != primary && (primary == "GK" || it != "GK") }
            .distinct()
            .take(4)
        val famMap = player.positionFamiliarityMap.toMutableMap()
        famMap[primary] = 100
        mergedSecondaries.forEach { sec ->
            famMap[sec] = maxOf(famMap[sec] ?: 0, 88)
        }
        val group = PositionSystemEngine.groupForPosCode(primary)
        val foot = profile.preferredFoot
        val note = if (player.positionReportNote.isBlank() || player.positionReportNote == "unverified") {
            profile.sourceNote
        } else player.positionReportNote
        if (player.posCode == primary &&
            player.group == group &&
            player.secondaryPosCodes == mergedSecondaries &&
            player.preferredFoot == foot &&
            player.positionFamiliarityMap == famMap &&
            player.positionReportNote == note
        ) {
            return player
        }
        return player.copy(
            posCode = primary,
            group = group,
            secondaryPosCodes = mergedSecondaries,
            preferredFoot = foot,
            positionFamiliarityMap = famMap,
            positionReportNote = note,
        )
    }

    fun applyToList(players: List<Player>): List<Player> = players.map { applyVerifiedProfileIfMissing(it) }
}

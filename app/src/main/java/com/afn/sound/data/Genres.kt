package com.afn.sound.data

import java.text.Normalizer

/** Sugere um gênero procurando termos conhecidos nas tags e no título do vídeo. */
object Genres {
    private val dictionary: Map<String, List<String>> = linkedMapOf(
        "Forró" to listOf("forro", "vaquejada", "xote", "baiao", "pe de serra"),
        "Piseiro" to listOf("piseiro", "pisadinha"),
        "Sertanejo" to listOf("sertanejo", "modao", "sofrencia"),
        "Arrocha" to listOf("arrocha"),
        "Funk" to listOf("funk", "mandelao", "150 bpm"),
        "Pagode" to listOf("pagode"),
        "Samba" to listOf("samba"),
        "Brega" to listOf("brega", "bregadeira", "tecnobrega"),
        "Axé" to listOf("axe", "pagodao"),
        "MPB" to listOf("mpb", "bossa nova"),
        "Gospel" to listOf("gospel", "louvor", "adoracao"),
        "Trap" to listOf("trap"),
        "Rap" to listOf("rap", "hip hop", "hip-hop"),
        "Rock" to listOf("rock", "metal", "punk"),
        "Pop" to listOf("pop"),
        "Eletrônica" to listOf("eletronica", "edm", "house", "techno", "remix"),
        "Reggae" to listOf("reggae"),
        "Indie" to listOf("indie"),
    )

    val names: List<String> = dictionary.keys.toList()

    fun normalize(text: String): String =
        Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")

    /** Devolve o gênero cujos termos mais aparecem, ou null se nenhum aparecer. */
    fun guess(texts: List<String>): String? {
        val normalized = texts.map { " ${normalize(it)} " }
        return dictionary
            .mapValues { (_, terms) ->
                normalized.count { text -> terms.any { term -> text.contains(Regex("\\b${Regex.escape(term)}\\b")) } }
            }
            .filterValues { it > 0 }
            .maxByOrNull { it.value }
            ?.key
    }
}

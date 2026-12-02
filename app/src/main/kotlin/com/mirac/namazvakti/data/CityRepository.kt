package com.mirac.namazvakti.data

import android.content.res.AssetManager
import org.json.JSONArray
import java.text.Normalizer
import java.util.Locale
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class City(
    val name: String,
    /** Province for Turkish districts; empty for cities abroad. */
    val province: String,
    val countryCode: String,
    val latitude: Double,
    val longitude: Double,
    val zoneId: String,
) {
    val label: String
        get() = when {
            province.isNotEmpty() && province != name -> "$name, $province"
            countryCode != "TR" -> "$name, $countryCode"
            else -> name
        }
    internal val searchKey: String = fold("$name $province")
}

/** Offline gazetteer backed by assets/cities.json (Turkish provinces/districts + world cities). */
class CityRepository(private val loader: () -> String) {

    constructor(assets: AssetManager) : this({ assets.open(ASSET).bufferedReader().use { it.readText() } })

    val all: List<City> by lazy { parse(loader()) }

    fun search(query: String, limit: Int = 60): List<City> {
        val q = fold(query)
        if (q.isEmpty()) return all.filter { it.countryCode == "TR" && it.name == it.province }
        return all.asSequence()
            .filter { it.searchKey.contains(q) }
            .sortedWith(
                compareBy<City>({ !fold(it.name).startsWith(q) }, { it.countryCode != "TR" }, { it.name.length }),
            )
            .take(limit)
            .toList()
    }

    fun nearest(latitude: Double, longitude: Double): City? =
        all.minByOrNull { distanceKm(latitude, longitude, it.latitude, it.longitude) }

    private fun parse(json: String): List<City> {
        val arr = JSONArray(json)
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            City(
                name = o.getString("n"),
                province = o.optString("p"),
                countryCode = o.getString("c"),
                latitude = o.getDouble("la"),
                longitude = o.getDouble("lo"),
                zoneId = o.getString("tz"),
            )
        }
    }

    companion object {
        const val ASSET = "cities.json"
    }
}

private val COMBINING = "\\p{M}+".toRegex()

/** Case/diacritic-insensitive key so "istanbul", "İSTANBUL" and "Istanbul" all match. */
internal fun fold(s: String): String {
    val dotless = s.replace('ı', 'i').replace('İ', 'i').lowercase(Locale.ROOT)
    return Normalizer.normalize(dotless, Normalizer.Form.NFD).replace(COMBINING, "").trim()
}

internal fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val h = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
    return 2 * r * asin(sqrt(h))
}

package com.mirac.namazvakti.domain

import kotlinx.datetime.TimeZone

/** Reference places used across tests (district-seat coordinates). */
object TestPlaces {
    val ISTANBUL = GeoPoint(41.0082, 28.9784) to TimeZone.of("Europe/Istanbul")
    val ERZURUM = GeoPoint(39.9086, 41.2769) to TimeZone.of("Europe/Istanbul")
    val ANKARA_GOLBASI = GeoPoint(39.7904, 32.809) to TimeZone.of("Europe/Istanbul")
    val BERLIN = GeoPoint(52.5200, 13.4050) to TimeZone.of("Europe/Berlin")
}

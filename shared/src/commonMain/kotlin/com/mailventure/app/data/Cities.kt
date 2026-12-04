package com.mailventure.app.data

import com.mailventure.app.model.City

/**
 * The places a letter can travel between. This is a curated local catalog so
 * the experience works offline; it can later be replaced by a backend.
 */
object Cities {

    val london = City("london", "London", "United Kingdom", 51.5074, -0.1278)
    val paris = City("paris", "Paris", "France", 48.8566, 2.3522)
    val lisbon = City("lisbon", "Lisbon", "Portugal", 38.7223, -9.1393)
    val madrid = City("madrid", "Madrid", "Spain", 40.4168, -3.7038)
    val rome = City("rome", "Rome", "Italy", 41.9028, 12.4964)
    val berlin = City("berlin", "Berlin", "Germany", 52.5200, 13.4050)
    val vienna = City("vienna", "Vienna", "Austria", 48.2082, 16.3738)
    val prague = City("prague", "Prague", "Czechia", 50.0755, 14.4378)
    val athens = City("athens", "Athens", "Greece", 37.9838, 23.7275)
    val istanbul = City("istanbul", "Istanbul", "Türkiye", 41.0082, 28.9784)
    val edinburgh = City("edinburgh", "Edinburgh", "United Kingdom", 55.9533, -3.1883)
    val dublin = City("dublin", "Dublin", "Ireland", 53.3498, -6.2603)
    val reykjavik = City("reykjavik", "Reykjavik", "Iceland", 64.1466, -21.9426)
    val marrakech = City("marrakech", "Marrakech", "Morocco", 31.6295, -7.9811)
    val cairo = City("cairo", "Cairo", "Egypt", 30.0444, 31.2357)
    val capeTown = City("cape_town", "Cape Town", "South Africa", -33.9249, 18.4241)
    val nairobi = City("nairobi", "Nairobi", "Kenya", -1.2921, 36.8219)
    val dubai = City("dubai", "Dubai", "United Arab Emirates", 25.2048, 55.2708)
    val mumbai = City("mumbai", "Mumbai", "India", 19.0760, 72.8777)
    val newDelhi = City("new_delhi", "New Delhi", "India", 28.6139, 77.2090)
    val bangkok = City("bangkok", "Bangkok", "Thailand", 13.7563, 100.5018)
    val singapore = City("singapore", "Singapore", "Singapore", 1.3521, 103.8198)
    val beijing = City("beijing", "Beijing", "China", 39.9042, 116.4074)
    val seoul = City("seoul", "Seoul", "South Korea", 37.5665, 126.9780)
    val tokyo = City("tokyo", "Tokyo", "Japan", 35.6762, 139.6503)
    val sydney = City("sydney", "Sydney", "Australia", -33.8688, 151.2093)
    val auckland = City("auckland", "Auckland", "New Zealand", -36.8485, 174.7633)
    val newYork = City("new_york", "New York", "United States", 40.7128, -74.0060)
    val sanFrancisco = City("san_francisco", "San Francisco", "United States", 37.7749, -122.4194)
    val chicago = City("chicago", "Chicago", "United States", 41.8781, -87.6298)
    val vancouver = City("vancouver", "Vancouver", "Canada", 49.2827, -123.1207)
    val mexicoCity = City("mexico_city", "Mexico City", "Mexico", 19.4326, -99.1332)
    val cartagena = City("cartagena", "Cartagena", "Colombia", 10.3910, -75.4794)
    val lima = City("lima", "Lima", "Peru", -12.0464, -77.0428)
    val santiago = City("santiago", "Santiago", "Chile", -33.4489, -70.6693)
    val rio = City("rio_de_janeiro", "Rio de Janeiro", "Brazil", -22.9068, -43.1729)
    val buenosAires = City("buenos_aires", "Buenos Aires", "Argentina", -34.6037, -58.3816)
    val honolulu = City("honolulu", "Honolulu", "United States", 21.3069, -157.8583)

    val all: List<City> = listOf(
        london, paris, lisbon, madrid, rome, berlin, vienna, prague, athens,
        istanbul, edinburgh, dublin, reykjavik, marrakech, cairo, capeTown,
        nairobi, dubai, mumbai, newDelhi, bangkok, singapore, beijing, seoul,
        tokyo, sydney, auckland, newYork, sanFrancisco, chicago, vancouver,
        mexicoCity, cartagena, lima, santiago, rio, buenosAires, honolulu,
    )

    fun byId(id: String): City? = all.firstOrNull { it.id == id }
}

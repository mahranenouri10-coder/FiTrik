package com.example.data

data class Governorate(
    val id: String,
    val code: String,
    val nameFr: String,
    val nameAr: String,
    val region: String,
    val popularMeetingPoints: List<String>
) {
    fun displayName(isArabic: Boolean): String = if (isArabic) nameAr else nameFr
}

object TunisiaGovernorates {
    val all: List<Governorate> = listOf(
        // Grand Tunis
        Governorate("tunis", "TN", "Tunis", "تونس", "Grand Tunis", listOf("Place Barcelone", "TGM Tunis Marine", "Bab Alioua", "Centre Urbain Nord")),
        Governorate("ariana", "AR", "Ariana", "أريانة", "Grand Tunis", listOf("Avenue Habib Bourguiba Ariana", "Station Métro Ariana", "El Menzah 6")),
        Governorate("ben_arous", "BA", "Ben Arous", "بن عروس", "Grand Tunis", listOf("Station El Mourouj 4", "Radès Gare", "Hammam Lif")),
        Governorate("manouba", "MN", "Manouba", "منوبة", "Grand Tunis", listOf("Campus Universitaire Manouba", "Station Métro Den Den", "Oued Ellil")),
        // Nord-Est
        Governorate("nabeul", "NB", "Nabeul", "نابل", "Nord-Est", listOf("Station Louage Nabeul", "Hammamet Barraket Essahel", "Kélibia Centre")),
        Governorate("zaghouan", "ZG", "Zaghouan", "زغوان", "Nord-Est", listOf("Place de la République", "Station Louage Zaghouan", "El Fahs")),
        Governorate("bizerte", "BZ", "Bizerte", "بنزرت", "Nord-Est", listOf("Port de Bizerte", "Station Louage Bizerte", "Menzel Bourguiba")),
        // Nord-Ouest
        Governorate("beja", "BJ", "Béja", "باجة", "Nord-Ouest", listOf("Station SNCFT Béja", "Entrée Autoroute Béja", "Medjez el-Bab")),
        Governorate("jendouba", "JD", "Jendouba", "جندوبة", "Nord-Ouest", listOf("Gare de Jendouba", "Tabarka Centre", "Bousalem")),
        Governorate("le_kef", "KF", "Le Kef", "الكاف", "Nord-Ouest", listOf("Station Louage Le Kef", "Place de l'Indépendance", "Tajerouine")),
        Governorate("siliana", "SL", "Siliana", "سليانة", "Nord-Ouest", listOf("Centre Ville Siliana", "Station Louage Siliana", "Makthar")),
        // Sahel & Centre
        Governorate("sousse", "SS", "Sousse", "سوسة", "Sahel & Centre", listOf("Sahloul", "Gare SNCFT Sousse", "Station Louage Sousse", "Kalaa Kebira")),
        Governorate("monastir", "MS", "Monastir", "المنستير", "Sahel & Centre", listOf("Aéroport Habib Bourguiba", "Station Métro Monastir", "Ksar Hellal")),
        Governorate("mahdia", "MH", "Mahdia", "المهدية", "Sahel & Centre", listOf("Zone Touristique Mahdia", "Station Louage Mahdia", "El Jem")),
        Governorate("sfax", "SF", "Sfax", "صفاقس", "Sahel & Centre", listOf("Gare SNCFT Sfax", "Bab Jebli", "Route Gremda km 3", "Sakiet Ezzit")),
        Governorate("kairouan", "KR", "Kairouan", "القيروان", "Sahel & Centre", listOf("Station Louage Kairouan", "Place des Martyrs", "Entrée Autoroute")),
        Governorate("kasserine", "KS", "Kasserine", "القصرين", "Sahel & Centre", listOf("Station Louage Kasserine", "Sbeïtla", "Centre Ville")),
        Governorate("sidi_bouzid", "SB", "Sidi Bouzid", "سيدي بوزيد", "Sahel & Centre", listOf("Avenue Mohamed Bouazizi", "Station Louage", "Regueb")),
        // Sud-Ouest
        Governorate("gafsa", "GF", "Gafsa", "قفصة", "Sud-Ouest", listOf("Gare Gafsa", "Place Pasteur", "Métlaoui")),
        Governorate("tozeur", "TZ", "Tozeur", "توزر", "Sud-Ouest", listOf("Aéroport Tozeur-Nefta", "Avenue Habib Bourguiba", "Nefta")),
        Governorate("kebili", "KB", "Kébili", "قبلي", "Sud-Ouest", listOf("Station Louage Kébili", "Douz Centre", "Souk Lahad")),
        // Sud-Est
        Governorate("gabes", "GB", "Gabès", "قابس", "Sud-Est", listOf("Gare SNCFT Gabès", "Avenue Farhat Hached", "Mareth")),
        Governorate("medenine", "MD", "Médenine", "مدنين", "Sud-Est", listOf("Station Louage Médenine", "Djerba Houmt Souk", "Zarzis")),
        Governorate("tataouine", "TT", "Tataouine", "تطاوين", "Sud-Est", listOf("Station Louage Tataouine", "Place du Peuple", "Ghomrassen"))
    )

    private val byId = all.associateBy { it.id }

    fun findById(id: String): Governorate? = byId[id]

    fun displayName(id: String, isArabic: Boolean = false): String =
        byId[id]?.displayName(isArabic) ?: id.replaceFirstChar { it.uppercase() }

    val regions: List<String> = all.map { it.region }.distinct()
}

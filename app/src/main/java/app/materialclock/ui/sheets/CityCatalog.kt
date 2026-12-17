package app.materialclock.ui.sheets

import app.materialclock.core.WorldCity
import java.time.ZoneId

/*
 * The cities people look for.
 *
 * The device's own time zone list has one entry for each zone: one city for all of India (Kolkata),
 * one for the whole US east coast (New York). Nobody types "Asia/Kolkata", they type "Mumbai" or
 * "Delhi". This table lists the well-known cities of every country, each with its zone, so that
 * every one of them can be searched for, added and removed by itself, even when several of them
 * share a time zone.
 *
 * One line is: country | time zone | cities of that country in that zone, separated by commas.
 * A zone written as "A~B" means "A, or B on a device that does not know A yet".
 */
private val CITY_TABLE = """
Afghanistan|Asia/Kabul|Kabul,Kandahar,Herat
Albania|Europe/Tirane|Tirana,Durres
Algeria|Africa/Algiers|Algiers,Oran,Constantine
Andorra|Europe/Andorra|Andorra la Vella
Angola|Africa/Luanda|Luanda,Huambo,Benguela
Antigua and Barbuda|America/Antigua|St. John's
Argentina|America/Argentina/Buenos_Aires|Buenos Aires,La Plata,Mar del Plata
Argentina|America/Argentina/Cordoba|Cordoba,Rosario
Argentina|America/Argentina/Mendoza|Mendoza
Armenia|Asia/Yerevan|Yerevan,Gyumri
Australia|Australia/Sydney|Sydney,Canberra,Newcastle
Australia|Australia/Melbourne|Melbourne,Geelong
Australia|Australia/Brisbane|Brisbane,Gold Coast,Cairns
Australia|Australia/Perth|Perth
Australia|Australia/Adelaide|Adelaide
Australia|Australia/Darwin|Darwin
Australia|Australia/Hobart|Hobart
Austria|Europe/Vienna|Vienna,Salzburg,Innsbruck,Graz
Azerbaijan|Asia/Baku|Baku,Ganja
Bahamas|America/Nassau|Nassau
Bahrain|Asia/Bahrain|Manama
Bangladesh|Asia/Dhaka|Dhaka,Chittagong,Khulna
Barbados|America/Barbados|Bridgetown
Belarus|Europe/Minsk|Minsk,Gomel,Brest
Belgium|Europe/Brussels|Brussels,Antwerp,Bruges,Ghent
Belize|America/Belize|Belize City,Belmopan
Benin|Africa/Porto-Novo|Porto-Novo,Cotonou
Bhutan|Asia/Thimphu|Thimphu,Paro
Bolivia|America/La_Paz|La Paz,Santa Cruz,Cochabamba,Sucre
Bosnia and Herzegovina|Europe/Sarajevo|Sarajevo,Mostar
Botswana|Africa/Gaborone|Gaborone,Francistown
Brazil|America/Sao_Paulo|Sao Paulo,Rio de Janeiro,Brasilia,Salvador,Belo Horizonte,Curitiba,Porto Alegre
Brazil|America/Fortaleza|Fortaleza,Recife
Brazil|America/Manaus|Manaus
Brunei|Asia/Brunei|Bandar Seri Begawan
Bulgaria|Europe/Sofia|Sofia,Plovdiv,Varna
Burkina Faso|Africa/Ouagadougou|Ouagadougou,Bobo-Dioulasso
Burundi|Africa/Bujumbura|Bujumbura,Gitega
Cambodia|Asia/Phnom_Penh|Phnom Penh,Siem Reap
Cameroon|Africa/Douala|Douala,Yaounde
Canada|America/Toronto|Toronto,Ottawa,Montreal,Quebec City
Canada|America/Vancouver|Vancouver,Victoria
Canada|America/Edmonton|Calgary,Edmonton
Canada|America/Winnipeg|Winnipeg
Canada|America/Halifax|Halifax
Canada|America/St_Johns|St. John's
Cape Verde|Atlantic/Cape_Verde|Praia
Central African Republic|Africa/Bangui|Bangui
Chad|Africa/Ndjamena|N'Djamena
Chile|America/Santiago|Santiago,Valparaiso,Concepcion
China|Asia/Shanghai|Beijing,Shanghai,Guangzhou,Shenzhen,Chengdu,Chongqing,Wuhan,Xi'an,Hangzhou,Nanjing,Tianjin
Colombia|America/Bogota|Bogota,Medellin,Cali,Cartagena
Comoros|Indian/Comoro|Moroni
Congo|Africa/Brazzaville|Brazzaville,Pointe-Noire
Costa Rica|America/Costa_Rica|San Jose
Croatia|Europe/Zagreb|Zagreb,Split,Dubrovnik
Cuba|America/Havana|Havana,Santiago de Cuba
Cyprus|Asia/Nicosia|Nicosia,Limassol
Czech Republic|Europe/Prague|Prague,Brno
Democratic Republic of the Congo|Africa/Kinshasa|Kinshasa
Democratic Republic of the Congo|Africa/Lubumbashi|Lubumbashi
Denmark|Europe/Copenhagen|Copenhagen,Aarhus
Djibouti|Africa/Djibouti|Djibouti
Dominica|America/Dominica|Roseau
Dominican Republic|America/Santo_Domingo|Santo Domingo,Punta Cana
Ecuador|America/Guayaquil|Quito,Guayaquil
Egypt|Africa/Cairo|Cairo,Alexandria,Giza,Luxor
El Salvador|America/El_Salvador|San Salvador
Equatorial Guinea|Africa/Malabo|Malabo
Eritrea|Africa/Asmara|Asmara
Estonia|Europe/Tallinn|Tallinn,Tartu
Eswatini|Africa/Mbabane|Mbabane
Ethiopia|Africa/Addis_Ababa|Addis Ababa,Dire Dawa
Fiji|Pacific/Fiji|Suva,Nadi
Finland|Europe/Helsinki|Helsinki,Tampere
France|Europe/Paris|Paris,Marseille,Lyon,Nice,Toulouse,Bordeaux
French Polynesia|Pacific/Tahiti|Papeete,Bora Bora
Gabon|Africa/Libreville|Libreville
Gambia|Africa/Banjul|Banjul
Georgia|Asia/Tbilisi|Tbilisi,Batumi
Germany|Europe/Berlin|Berlin,Munich,Frankfurt,Hamburg,Cologne,Stuttgart
Ghana|Africa/Accra|Accra,Kumasi
Gibraltar|Europe/Gibraltar|Gibraltar
Greece|Europe/Athens|Athens,Thessaloniki,Heraklion
Greenland|America/Nuuk~America/Godthab|Nuuk
Grenada|America/Grenada|St. George's
Guatemala|America/Guatemala|Guatemala City
Guinea|Africa/Conakry|Conakry
Guinea-Bissau|Africa/Bissau|Bissau
Guyana|America/Guyana|Georgetown
Haiti|America/Port-au-Prince|Port-au-Prince
Honduras|America/Tegucigalpa|Tegucigalpa,San Pedro Sula
Hong Kong|Asia/Hong_Kong|Hong Kong
Hungary|Europe/Budapest|Budapest,Debrecen
Iceland|Atlantic/Reykjavik|Reykjavik
India|Asia/Kolkata|New Delhi,Delhi,Mumbai,Kolkata,Chennai,Bengaluru,Hyderabad,Ahmedabad,Pune,Jaipur,Lucknow,Surat,Kanpur,Nagpur,Patna,Bhopal,Indore,Chandigarh,Amritsar,Varanasi,Kochi,Thiruvananthapuram,Visakhapatnam,Guwahati,Goa,Srinagar,Ranchi,Dehradun,Shimla,Agra,Mysuru,Coimbatore,Madurai,Vadodara,Jodhpur,Udaipur
Indonesia|Asia/Jakarta|Jakarta,Surabaya,Bandung,Medan,Yogyakarta,Semarang
Indonesia|Asia/Makassar|Makassar,Denpasar,Bali
Indonesia|Asia/Jayapura|Jayapura
Iran|Asia/Tehran|Tehran,Mashhad,Isfahan,Shiraz,Tabriz
Iraq|Asia/Baghdad|Baghdad,Basra,Erbil,Mosul
Ireland|Europe/Dublin|Dublin,Cork,Galway
Israel|Asia/Jerusalem|Jerusalem,Tel Aviv,Haifa
Italy|Europe/Rome|Rome,Milan,Naples,Venice,Florence,Turin,Bologna
Ivory Coast|Africa/Abidjan|Abidjan,Yamoussoukro
Jamaica|America/Jamaica|Kingston,Montego Bay
Japan|Asia/Tokyo|Tokyo,Osaka,Kyoto,Yokohama,Nagoya,Sapporo,Fukuoka,Hiroshima,Kobe,Nara
Jordan|Asia/Amman|Amman,Aqaba,Petra
Kazakhstan|Asia/Almaty|Astana,Almaty,Shymkent
Kazakhstan|Asia/Aqtau|Aktau
Kenya|Africa/Nairobi|Nairobi,Mombasa,Kisumu
Kiribati|Pacific/Tarawa|Tarawa
Kosovo|Europe/Belgrade|Pristina
Kuwait|Asia/Kuwait|Kuwait City
Kyrgyzstan|Asia/Bishkek|Bishkek,Osh
Laos|Asia/Vientiane|Vientiane,Luang Prabang
Latvia|Europe/Riga|Riga
Lebanon|Asia/Beirut|Beirut
Lesotho|Africa/Maseru|Maseru
Liberia|Africa/Monrovia|Monrovia
Libya|Africa/Tripoli|Tripoli,Benghazi
Liechtenstein|Europe/Vaduz|Vaduz
Lithuania|Europe/Vilnius|Vilnius,Kaunas
Luxembourg|Europe/Luxembourg|Luxembourg City
Macau|Asia/Macau|Macau
Madagascar|Indian/Antananarivo|Antananarivo
Malawi|Africa/Blantyre|Lilongwe,Blantyre
Malaysia|Asia/Kuala_Lumpur|Kuala Lumpur,George Town,Johor Bahru,Putrajaya,Malacca
Malaysia|Asia/Kuching|Kuching,Kota Kinabalu
Maldives|Indian/Maldives|Male
Mali|Africa/Bamako|Bamako,Timbuktu
Malta|Europe/Malta|Valletta
Marshall Islands|Pacific/Majuro|Majuro
Mauritania|Africa/Nouakchott|Nouakchott
Mauritius|Indian/Mauritius|Port Louis
Mexico|America/Mexico_City|Mexico City,Guadalajara,Monterrey,Puebla
Mexico|America/Cancun|Cancun
Mexico|America/Merida|Merida
Mexico|America/Tijuana|Tijuana
Micronesia|Pacific/Pohnpei|Palikir
Moldova|Europe/Chisinau|Chisinau
Monaco|Europe/Monaco|Monaco
Mongolia|Asia/Ulaanbaatar|Ulaanbaatar
Montenegro|Europe/Podgorica|Podgorica
Morocco|Africa/Casablanca|Casablanca,Rabat,Marrakesh,Fez,Tangier
Mozambique|Africa/Maputo|Maputo,Beira
Myanmar|Asia/Yangon|Yangon,Naypyidaw,Mandalay
Namibia|Africa/Windhoek|Windhoek
Nauru|Pacific/Nauru|Yaren
Nepal|Asia/Kathmandu|Kathmandu,Pokhara
Netherlands|Europe/Amsterdam|Amsterdam,Rotterdam,The Hague,Utrecht
New Caledonia|Pacific/Noumea|Noumea
New Zealand|Pacific/Auckland|Auckland,Wellington,Christchurch,Queenstown
Nicaragua|America/Managua|Managua
Niger|Africa/Niamey|Niamey
Nigeria|Africa/Lagos|Lagos,Abuja,Kano,Ibadan,Port Harcourt
North Korea|Asia/Pyongyang|Pyongyang
North Macedonia|Europe/Skopje|Skopje
Norway|Europe/Oslo|Oslo,Bergen,Tromso,Trondheim
Oman|Asia/Muscat|Muscat,Salalah
Pakistan|Asia/Karachi|Karachi,Lahore,Islamabad,Rawalpindi,Faisalabad,Peshawar,Multan,Quetta
Palau|Pacific/Palau|Ngerulmud
Palestine|Asia/Gaza|Gaza
Palestine|Asia/Hebron|Ramallah
Panama|America/Panama|Panama City
Papua New Guinea|Pacific/Port_Moresby|Port Moresby
Paraguay|America/Asuncion|Asuncion
Peru|America/Lima|Lima,Cusco,Arequipa
Philippines|Asia/Manila|Manila,Quezon City,Cebu,Davao
Poland|Europe/Warsaw|Warsaw,Krakow,Gdansk,Wroclaw
Portugal|Europe/Lisbon|Lisbon,Porto,Faro
Portugal|Atlantic/Azores|Ponta Delgada
Puerto Rico|America/Puerto_Rico|San Juan
Qatar|Asia/Qatar|Doha
Romania|Europe/Bucharest|Bucharest,Cluj-Napoca
Russia|Europe/Moscow|Moscow,Saint Petersburg,Kazan,Sochi
Russia|Europe/Kaliningrad|Kaliningrad
Russia|Asia/Yekaterinburg|Yekaterinburg
Russia|Asia/Novosibirsk|Novosibirsk
Russia|Asia/Krasnoyarsk|Krasnoyarsk
Russia|Asia/Irkutsk|Irkutsk
Russia|Asia/Vladivostok|Vladivostok
Russia|Asia/Kamchatka|Petropavlovsk-Kamchatsky
Rwanda|Africa/Kigali|Kigali
Saint Kitts and Nevis|America/St_Kitts|Basseterre
Saint Lucia|America/St_Lucia|Castries
Saint Vincent and the Grenadines|America/St_Vincent|Kingstown
Samoa|Pacific/Apia|Apia
San Marino|Europe/San_Marino|San Marino
Sao Tome and Principe|Africa/Sao_Tome|Sao Tome
Saudi Arabia|Asia/Riyadh|Riyadh,Jeddah,Mecca,Medina,Dammam
Senegal|Africa/Dakar|Dakar
Serbia|Europe/Belgrade|Belgrade,Novi Sad
Seychelles|Indian/Mahe|Victoria
Sierra Leone|Africa/Freetown|Freetown
Singapore|Asia/Singapore|Singapore
Slovakia|Europe/Bratislava|Bratislava,Kosice
Slovenia|Europe/Ljubljana|Ljubljana
Solomon Islands|Pacific/Guadalcanal|Honiara
Somalia|Africa/Mogadishu|Mogadishu
South Africa|Africa/Johannesburg|Johannesburg,Cape Town,Durban,Pretoria,Port Elizabeth
South Korea|Asia/Seoul|Seoul,Busan,Incheon,Jeju
South Sudan|Africa/Juba|Juba
Spain|Europe/Madrid|Madrid,Barcelona,Valencia,Seville,Bilbao,Malaga
Spain|Atlantic/Canary|Las Palmas,Tenerife
Sri Lanka|Asia/Colombo|Colombo,Kandy,Galle
Sudan|Africa/Khartoum|Khartoum
Suriname|America/Paramaribo|Paramaribo
Sweden|Europe/Stockholm|Stockholm,Gothenburg,Malmo
Switzerland|Europe/Zurich|Zurich,Geneva,Bern,Basel
Syria|Asia/Damascus|Damascus,Aleppo
Taiwan|Asia/Taipei|Taipei,Kaohsiung
Tajikistan|Asia/Dushanbe|Dushanbe
Tanzania|Africa/Dar_es_Salaam|Dar es Salaam,Dodoma,Zanzibar
Thailand|Asia/Bangkok|Bangkok,Chiang Mai,Phuket,Pattaya
Timor-Leste|Asia/Dili|Dili
Togo|Africa/Lome|Lome
Tonga|Pacific/Tongatapu|Nuku'alofa
Trinidad and Tobago|America/Port_of_Spain|Port of Spain
Tunisia|Africa/Tunis|Tunis
Turkey|Europe/Istanbul|Istanbul,Ankara,Izmir,Antalya
Turkmenistan|Asia/Ashgabat|Ashgabat
Tuvalu|Pacific/Funafuti|Funafuti
Uganda|Africa/Kampala|Kampala,Entebbe
Ukraine|Europe/Kyiv~Europe/Kiev|Kyiv,Kharkiv,Odesa,Lviv
United Arab Emirates|Asia/Dubai|Dubai,Abu Dhabi,Sharjah
United Kingdom|Europe/London|London,Manchester,Birmingham,Liverpool,Edinburgh,Glasgow,Cardiff,Belfast
United States|America/New_York|New York,Washington,Boston,Philadelphia,Miami,Atlanta,Orlando,Detroit
United States|America/Chicago|Chicago,Houston,Dallas,Austin,San Antonio,New Orleans,Minneapolis,Nashville
United States|America/Denver|Denver,Salt Lake City
United States|America/Phoenix|Phoenix
United States|America/Los_Angeles|Los Angeles,San Francisco,San Diego,Seattle,Las Vegas,Portland,San Jose
United States|America/Anchorage|Anchorage
United States|Pacific/Honolulu|Honolulu
Uruguay|America/Montevideo|Montevideo
Uzbekistan|Asia/Tashkent|Tashkent,Samarkand,Bukhara
Vanuatu|Pacific/Efate|Port Vila
Vatican City|Europe/Vatican~Europe/Rome|Vatican City
Venezuela|America/Caracas|Caracas,Maracaibo
Vietnam|Asia/Ho_Chi_Minh|Ho Chi Minh City,Hanoi,Da Nang
Yemen|Asia/Aden|Sanaa,Aden
Zambia|Africa/Lusaka|Lusaka,Ndola
Zimbabwe|Africa/Harare|Harare,Bulawayo
"""

internal fun catalogueCities(): List<WorldCity> {
    val out = ArrayList<WorldCity>()
    CITY_TABLE.lineSequence().forEach { line ->
        val parts = line.split("|")
        if (parts.size != 3) return@forEach

        val country = parts[0].trim()
        val zone = parts[1].split("~")
            .firstNotNullOfOrNull { id -> runCatching { ZoneId.of(id.trim()) }.getOrNull() }
            ?: return@forEach // a zone this device does not know: skip the line, never crash
        val region = regionOf(zone.id)

        parts[2].split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .forEach { city -> out.add(WorldCity(zone, city, region, country)) }
    }
    return out
}

private fun regionOf(zoneId: String): String {
    val parts = zoneId.split("/")
    return (if (parts.size == 3) parts[1] else parts.first()).replace('_', ' ')
}
package com.um.climateready.feature.explorer

enum class RegionGroup(val displayName: String) {
    LOCAL("UM & Malaysia"),
    CONTINENTS("7 Continents"),
    OCEANS("5 Oceans")
}

data class EarthRegionImpact(
    val id: String,
    val name: String,
    val badge: String,
    val group: RegionGroup,
    val lat: Float,              // Geographic latitude (-90..90, +N / -S)
    val lon: Float,              // Geographic longitude (-180..180, +E / -W)
    val amplificationFactor: Double, // Regional warming multiplier vs global mean
    val targetRotX: Float,       // Legacy/compat tilt
    val targetRotY: Float,       // Legacy/compat spin
    val cubeFaceIndex: Int,      // 0..5 compatibility index
    val riskScore: Int,          // 0..100 baseline risk index at +1.5°C
    val temperatureImpact: String,
    val weatherImpact: String,
    val animalImpact: String,
    val plantImpact: String,
    val humanImpact: String,
    val adaptationAction: String
)

object EarthRegionsData {

    val allRegions: List<EarthRegionImpact> = listOf(
        // ==================== LOCAL FOCUS (UM & MALAYSIA) ====================
        EarthRegionImpact(
            id = "um",
            name = "Universiti Malaya (UM)",
            badge = "Campus Focus",
            group = RegionGroup.LOCAL,
            lat = 3.12f,
            lon = 101.65f,
            amplificationFactor = 1.4,
            targetRotX = -14f,
            targetRotY = -12f,
            cubeFaceIndex = 0,
            riskScore = 74,
            temperatureImpact = "Asphalt ring roads between KK2/KK10/KK12 and faculties experience an urban heat island effect, pushing afternoon feels-like heat above 40°C.",
            weatherImpact = "Intense 3:30–6:00 PM convective thunderstorms trigger rapid runoff waterlogging near PJ Gate, KL Gate, and Exam Building.",
            animalImpact = "Rimba Ilmu urban wildlife (long-tailed macaques, hornbills, sunbirds, and frogs) face heat stress and disrupted breeding/foraging cycles.",
            plantImpact = "Rimba Ilmu Botanical Garden's rare tropical medicinal plants and campus shade trees face drought-to-deluge soil stress and windthrow during squalls.",
            humanImpact = "Students walking between colleges and faculties risk heat exhaustion, shuttle bus delays during storms, and outdoor sports cancellations during haze.",
            adaptationAction = "Use covered walkways, hydrate at campus water dispensers, check live weather in UM ClimateReady, and support UMSDC Eco-Campus tree planting."
        ),
        EarthRegionImpact(
            id = "malaysia",
            name = "Malaysia",
            badge = "National Focus",
            group = RegionGroup.LOCAL,
            lat = 4.21f,
            lon = 108.0f,
            amplificationFactor = 1.15,
            targetRotX = -18f,
            targetRotY = -20f,
            cubeFaceIndex = 0,
            riskScore = 78,
            temperatureImpact = "Mean surface temperatures have risen ~0.25°C per decade; Peninsular Malaysia and Sabah/Sarawak face more consecutive >35°C heatwave days.",
            weatherImpact = "Stronger Northeast Monsoon floods (East Coast & Klang Valley) alternate with dry El Niño spells and transboundary Southwest Monsoon smoke haze.",
            animalImpact = "Endangered Malayan tigers, Bornean orangutans, sea turtles (Terengganu/Sabah), and reef fish face shrinking habitats and warmer nesting sands.",
            plantImpact = "Tropical dipterocarp rainforests, peat swamp forests (higher fire risk), coastal mangroves, and oil palm/rice yields face moisture and heat stress.",
            humanImpact = "Higher flash-flood damage in urban centres, coastal inundation along low-lying straits, higher cooling energy demand, and haze-related respiratory illness.",
            adaptationAction = "Follow MET Malaysia heat/rain alerts, DOE APIMS haze advisories, NADMA flood updates, and support National Climate Change Policy goals."
        ),

        // ==================== 7 CONTINENTS (7 大洲) ====================
        EarthRegionImpact(
            id = "asia",
            name = "Asia",
            badge = "Continent 1/7",
            group = RegionGroup.CONTINENTS,
            lat = 34.0f,
            lon = 100.0f,
            amplificationFactor = 1.35,
            targetRotX = -10f,
            targetRotY = 0f,
            cubeFaceIndex = 0,
            riskScore = 82,
            temperatureImpact = "Warming faster than the global average; South and Southeast Asia face extreme wet-bulb heatwaves dangerous for outdoor workers.",
            weatherImpact = "Intensified Asian monsoons, stronger Western Pacific typhoons, glacial lake outburst floods in the Himalayas, and severe river-basin flooding.",
            animalImpact = "Snow leopards, giant pandas, Asian elephants, and migratory wetland birds lose alpine and riverine habitats as ecosystems shift uphill.",
            plantImpact = "Rice, wheat, and tea growing belts face heat spikes; tropical peatlands and boreal Siberian forests experience more frequent wildfires.",
            humanImpact = "Over 2 billion people depend on Himalayan glacier-fed rivers and low-lying deltas (Mekong, Ganges, Pearl River) threatened by sea-level rise.",
            adaptationAction = "Accelerate clean energy transitions, climate-resilient rice varieties, sponge-city flood drainage, and early heatwave warning networks."
        ),
        EarthRegionImpact(
            id = "africa",
            name = "Africa",
            badge = "Continent 2/7",
            group = RegionGroup.CONTINENTS,
            lat = 6.0f,
            lon = 20.0f,
            amplificationFactor = 1.3,
            targetRotX = -12f,
            targetRotY = 82f,
            cubeFaceIndex = 3,
            riskScore = 88,
            temperatureImpact = "Temperatures are rising rapidly across the Sahel, Sahara margins, and Southern Africa with severe multi-month heatwaves.",
            weatherImpact = "Prolonged droughts in the Horn of Africa contrast with extreme cyclones and flash floods in Mozambique, Kenya, and West Africa.",
            animalImpact = "African elephants, lions, wildebeest migrations, and freshwater fish in Lake Victoria/Chad suffer from shrinking waterholes and pasture loss.",
            plantImpact = "Savanna grasslands face desertification, Congo Basin rainforests face drying stress, and staple crops (maize, sorghum, coffee) decline.",
            humanImpact = "Acute food and water insecurity despite Africa contributing less than 4% of historical global emissions; rising climate displacement.",
            adaptationAction = "Expand drought-tolerant agriculture, solar micro-grids, Great Green Wall reforestation, and equitable international climate adaptation finance."
        ),
        EarthRegionImpact(
            id = "europe",
            name = "Europe",
            badge = "Continent 3/7",
            group = RegionGroup.CONTINENTS,
            lat = 50.0f,
            lon = 14.0f,
            amplificationFactor = 1.8,
            targetRotX = -32f,
            targetRotY = 98f,
            cubeFaceIndex = 3,
            riskScore = 72,
            temperatureImpact = "Fastest-warming continent (~2× global average since 1980s), bringing record >40°C summer heatwaves even to temperate cities.",
            weatherImpact = "Extreme Mediterranean droughts and wildfires, severe Central European river floods, and rapid retreat of Alpine glaciers.",
            animalImpact = "Alpine marmots, cold-water river trout, and migratory songbirds face shrinking cool habitats and mismatched spring breeding seasons.",
            plantImpact = "Boreal and temperate spruce forests suffer bark-beetle outbreaks; Mediterranean olive groves and vineyards face water scarcity.",
            humanImpact = "Heat-related mortality among elderly populations, low river levels disrupting barge transport and hydropower, and rising coastal flood defences.",
            adaptationAction = "Urban greening and passive building cooling, EU net-zero emissions targets, peatland restoration, and resilient water management."
        ),
        EarthRegionImpact(
            id = "north_america",
            name = "North America",
            badge = "Continent 4/7",
            group = RegionGroup.CONTINENTS,
            lat = 42.0f,
            lon = -100.0f,
            amplificationFactor = 1.45,
            targetRotX = -26f,
            targetRotY = 172f,
            cubeFaceIndex = 2,
            riskScore = 76,
            temperatureImpact = "Heat domes across the US West, Southwest, and Canadian Arctic push summer peaks well above historical records.",
            weatherImpact = "Longer western megafire seasons, rapidly intensifying Atlantic/Gulf hurricanes, atmospheric-river floods, and permafrost thaw in Alaska/Canada.",
            animalImpact = "Caribou herds, Pacific salmon in warming rivers, monarch butterflies, and Arctic seabirds face sharp population pressures.",
            plantImpact = "Western conifer forests suffer severe wildfire burn scars and drought stress; Midwest corn/wheat belts face heat-and-flood volatility.",
            humanImpact = "Smoke-haze air quality alerts across major cities, billions in storm/wildfire infrastructure damage, and Colorado River water shortages.",
            adaptationAction = "Grid modernization with renewables, prescribed forest management, coastal wetland buffers, and heat-resilient urban planning."
        ),
        EarthRegionImpact(
            id = "south_america",
            name = "South America",
            badge = "Continent 5/7",
            group = RegionGroup.CONTINENTS,
            lat = -14.0f,
            lon = -60.0f,
            amplificationFactor = 1.2,
            targetRotX = 14f,
            targetRotY = 188f,
            cubeFaceIndex = 2,
            riskScore = 80,
            temperatureImpact = "Extreme dry-season heatwaves across Brazil, Paraguay, and Argentina alongside rapid warming in the high tropical Andes.",
            weatherImpact = "Severe Amazon River droughts, intense southern floods, and accelerated melting of Andean glaciers that supply cities like La Paz and Lima.",
            animalImpact = "Jaguars, Amazon river dolphins, poison-dart frogs, and cloud-forest birds face habitat fragmentation and river warming.",
            plantImpact = "The Amazon rainforest risks a savanna tipping point if warming and deforestation combine; Pantanal wetlands face unprecedented fires.",
            humanImpact = "Hydropower shortages during river droughts, agricultural export shocks (soy, coffee, cacao), and threats to Indigenous forest livelihoods.",
            adaptationAction = "Halt Amazon deforestation, protect Indigenous territories, diversify renewable power beyond hydro, and conserve Andean watersheds."
        ),
        EarthRegionImpact(
            id = "oceania",
            name = "Oceania",
            badge = "Continent 6/7",
            group = RegionGroup.CONTINENTS,
            lat = -25.0f,
            lon = 135.0f,
            amplificationFactor = 1.25,
            targetRotX = 12f,
            targetRotY = -90f,
            cubeFaceIndex = 1,
            riskScore = 84,
            temperatureImpact = "Australia has warmed ~1.5°C since 1910; Pacific Island nations experience relentless marine heatwaves and humid heat stress.",
            weatherImpact = "Extreme bushfire seasons, intense tropical cyclones, heavy East Coast floods, and king-tide saltwater intrusion on low-lying atolls.",
            animalImpact = "Koalas, platypuses, Great Barrier Reef corals/turtles, and endemic island birds face acute extinction risks from fires and bleaching.",
            plantImpact = "Eucalyptus forests struggle to recover from repeated megafires; saltwater intrusion damages coastal taro and coconut crops on Pacific atolls.",
            humanImpact = "Existential sea-level threat to Tuvalu, Kiribati, and Marshall Islands; rising insurance costs and water scarcity across inland Australia.",
            adaptationAction = "Rapid global emissions cuts, reef restoration, Indigenous cultural burning practices, and coastal resilience for Pacific Island communities."
        ),
        EarthRegionImpact(
            id = "antarctica",
            name = "Antarctica",
            badge = "Continent 7/7",
            group = RegionGroup.CONTINENTS,
            lat = -82.0f,
            lon = 0.0f,
            amplificationFactor = 1.9,
            targetRotX = 78f,
            targetRotY = 0f,
            cubeFaceIndex = 5,
            riskScore = 86,
            temperatureImpact = "The Antarctic Peninsula is among the fastest-warming regions on Earth, with record winter sea-ice lows and anomalous heatwaves.",
            weatherImpact = "Warm ocean currents undercut West Antarctic ice shelves (Thwaites & Pine Island), accelerating glacier flow into the sea.",
            animalImpact = "Emperor penguin colonies suffer breeding failures when sea ice breaks up early; krill populations shift southward, affecting whales and seals.",
            plantImpact = "Rare Antarctic mosses and hair grass expand rapidly on newly ice-free coastal ground, altering fragile polar tundra ecology.",
            humanImpact = "West Antarctic ice-sheet instability locks in multi-metre long-term global sea-level rise affecting coastal cities worldwide, including Malaysia.",
            adaptationAction = "Keep global warming near +1.5°C, enforce Antarctic Treaty marine protected areas, and expand polar satellite ice-sheet monitoring."
        ),

        // ==================== 5 MAIN OCEANS (5 大洋) ====================
        EarthRegionImpact(
            id = "pacific",
            name = "Pacific Ocean",
            badge = "Ocean 1/5",
            group = RegionGroup.OCEANS,
            lat = 0.0f,
            lon = -155.0f,
            amplificationFactor = 0.85,
            targetRotX = -8f,
            targetRotY = -105f,
            cubeFaceIndex = 1,
            riskScore = 80,
            temperatureImpact = "Absorbs vast heat; stronger El Niño / La Niña swings drive record marine heatwaves across the Coral Triangle and Western Pacific.",
            weatherImpact = "Super-typhoons intensify more rapidly over warmer surface waters, bringing extreme storm surges to East and Southeast Asia.",
            animalImpact = "Tuna stocks migrate eastward away from island nations; widespread coral bleaching threatens 25% of all marine species living on reefs.",
            plantImpact = "Giant kelp forests off California/Tasmania collapse during marine heatwaves; seagrass meadows suffer thermal and storm-sediment stress.",
            humanImpact = "Coastal fisheries, tourism, and Pacific Island fresh groundwater are directly undermined by sea-level rise and ocean acidification.",
            adaptationAction = "Expand marine protected areas, curb plastic and nutrient runoff, reduce CO₂ to slow acidification, and manage fisheries sustainably."
        ),
        EarthRegionImpact(
            id = "atlantic",
            name = "Atlantic Ocean",
            badge = "Ocean 2/5",
            group = RegionGroup.OCEANS,
            lat = 15.0f,
            lon = -38.0f,
            amplificationFactor = 0.9,
            targetRotX = -14f,
            targetRotY = 135f,
            cubeFaceIndex = 2,
            riskScore = 79,
            temperatureImpact = "Record North Atlantic sea-surface temperatures fuel marine heatwaves and weaken deep-ocean overturning circulation (AMOC).",
            weatherImpact = "Rapidly intensifying Atlantic hurricanes, heavier European winter rainstorms, and shifting West African monsoon rainfall.",
            animalImpact = "North Atlantic right whales, cod, and seabirds shift poleward chasing cooler waters; Caribbean coral reefs face severe bleaching.",
            plantImpact = "Massive Sargassum seaweed blooms inundate Caribbean coastlines while vital coastal salt marshes and mangroves face squeeze.",
            humanImpact = "Higher storm-surge flooding along US East Coast, Caribbean, and West African ports; potential regional climate disruption if AMOC weakens.",
            adaptationAction = "Restore coastal mangroves and salt marshes, strengthen hurricane forecasting, and cut global greenhouse emissions to stabilize AMOC."
        ),
        EarthRegionImpact(
            id = "indian",
            name = "Indian Ocean",
            badge = "Ocean 3/5",
            group = RegionGroup.OCEANS,
            lat = -18.0f,
            lon = 78.0f,
            amplificationFactor = 0.95,
            targetRotX = 8f,
            targetRotY = 36f,
            cubeFaceIndex = 0,
            riskScore = 83,
            temperatureImpact = "Fastest-warming tropical ocean basin; stronger positive Indian Ocean Dipole (IOD) events directly reshape Malaysia's rainfall and haze.",
            weatherImpact = "Stronger cyclones in the Bay of Bengal and Arabian Sea, plus extreme dry/wet swings across Southeast Asia and East Africa.",
            animalImpact = "Coral reefs in the Maldives, Andaman Sea, and Strait of Malacca suffer repeated bleaching; pelagic fish decline in oxygen-poor zones.",
            plantImpact = "Phytoplankton productivity drops by up to 20% in the western basin, weakening the entire marine food web; coastal mangroves face erosion.",
            humanImpact = "Directly affects Malaysia's monsoon patterns, coastal fishing communities, and storm-surge risk along the Bay of Bengal and East Africa.",
            adaptationAction = "Protect Straits of Malacca and regional mangroves, improve regional cyclone/IOD early warning, and curb coastal pollution."
        ),
        EarthRegionImpact(
            id = "southern",
            name = "Southern Ocean",
            badge = "Ocean 4/5",
            group = RegionGroup.OCEANS,
            lat = -62.0f,
            lon = 40.0f,
            amplificationFactor = 0.9,
            targetRotX = 62f,
            targetRotY = -30f,
            cubeFaceIndex = 5,
            riskScore = 81,
            temperatureImpact = "Absorbs ~40% of human CO₂ uptake and over half of excess ocean heat, warming deep circumpolar waters around Antarctica.",
            weatherImpact = "Stronger westerly winds shift poleward, altering Southern Hemisphere rainfall belts and driving warmer water under Antarctic ice shelves.",
            animalImpact = "Antarctic krill, baleen whales, albatrosses, and ice-dependent seals face shrinking sea-ice nurseries and ocean acidification.",
            plantImpact = "Cold-water phytoplankton blooms and sub-Antarctic bull kelp shift distribution, affecting the ocean's natural carbon-sink capacity.",
            humanImpact = "Weakening of this crucial global carbon and heat sink would accelerate atmospheric warming across every continent.",
            adaptationAction = "Establish Southern Ocean marine sanctuaries, regulate krill fisheries sustainably, and protect global carbon-sink stability."
        ),
        EarthRegionImpact(
            id = "arctic",
            name = "Arctic Ocean",
            badge = "Ocean 5/5",
            group = RegionGroup.OCEANS,
            lat = 84.0f,
            lon = 0.0f,
            amplificationFactor = 2.8,
            targetRotX = -76f,
            targetRotY = 0f,
            cubeFaceIndex = 4,
            riskScore = 92,
            temperatureImpact = "Warming 3–4× faster than the global average (Arctic Amplification) as dark open water replaces reflective white sea ice.",
            weatherImpact = "Ice-free Arctic summers projected before 2050; weakened polar jet stream triggers erratic extreme weather across northern latitudes.",
            animalImpact = "Polar bears, ringed seals, walruses, and narwhals lose essential sea-ice hunting platforms; sub-Arctic fish invade polar waters.",
            plantImpact = "Ice-edge algae ecosystems vanish as multi-year sea ice disappears, while coastal permafrost tundra shifts to shrubs ('Arctic greening').",
            humanImpact = "Indigenous Arctic communities lose traditional ice travel and food security; thawing subsea permafrost risks releasing extra methane.",
            adaptationAction = "Cut CO₂ and short-lived methane/black-carbon emissions urgently, protect Arctic marine corridors, and support Indigenous resilience."
        )
    )

    fun byGroup(group: RegionGroup): List<EarthRegionImpact> =
        allRegions.filter { it.group == group }

    fun byId(id: String): EarthRegionImpact =
        allRegions.firstOrNull { it.id == id } ?: allRegions.first()

    fun primaryRegionForFace(faceIndex: Int): EarthRegionImpact = when (faceIndex) {
        0 -> byId("um")
        1 -> byId("pacific")
        2 -> byId("north_america")
        3 -> byId("africa")
        4 -> byId("arctic")
        5 -> byId("antarctica")
        else -> byId("um")
    }
}

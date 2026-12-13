package com.example.game.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.EgoCyan
import com.example.ui.theme.FlowGold
import com.example.ui.theme.LockCobalt
import com.example.ui.theme.RivalCrimson
import com.example.ui.theme.TealCurve

enum class StrikerId {
    YOICHI,
    RIN,
    BACHIRA,
    BAROU,
    NAGI,
    CHIGIRI,
    SHIDOU,
    KUNIGAMI
}

enum class WeaponType {
    DIRECT_SHOT,
    TRIVELA_CURVE,
    ELASTICO_BLITZ,
    PREDATOR_STRIKE,
    ZERO_TRAP_VOLLEY,
    PANTHER_SPEED,
    DRAGON_DRIVE,
    WILDCARD_CANNON
}

enum class HairStyle {
    ISAGI_SPROUT,
    RIN_SIDE_SWEEP,
    BACHIRA_BOB,
    BAROU_SPIKES,
    NAGI_MOP,
    CHIGIRI_LONG,
    SHIDOU_ANTENNA,
    KUNIGAMI_BRAWLER,
    RIVAL_CUT,
    KEEPER_BAND
}

data class StrikerProfile(
    val id: StrikerId,
    val codeName: String,
    val fullName: String,
    val jerseyNumber: Int,
    val rankTag: String,
    val weaponName: String,
    val weaponType: WeaponType,
    val weaponDesc: String,
    val quote: String,
    val speedStat: Int,   // 1..10
    val shotStat: Int,    // 1..10
    val dribbleStat: Int, // 1..10
    val auraColor: Color,
    val hairColor: Color,
    val hairShade: Color,
    val jerseyPrimary: Color,
    val jerseyAccent: Color,
    val skinColor: Color = Color(0xFFF6C7A3),
    val hairStyle: HairStyle = HairStyle.ISAGI_SPROUT
)

object StrikerRoster {
    val all: List<StrikerProfile> = listOf(
        StrikerProfile(
            id = StrikerId.YOICHI,
            codeName = "YOICHI",
            fullName = "ISAGI YOICHI",
            jerseyNumber = 11,
            rankTag = "RANK #15",
            weaponName = "DIRECT SHOT",
            weaponType = WeaponType.DIRECT_SHOT,
            weaponDesc = "Zero-trap instant volley! Huge power boost when shooting loose or passed balls.",
            quote = "\"I'LL DEVOUR EVERYONE ON THIS PITCH!\"",
            speedStat = 8,
            shotStat = 8,
            dribbleStat = 7,
            auraColor = EgoCyan,
            hairColor = Color(0xFF141E38),
            hairShade = Color(0xFF28467A),
            jerseyPrimary = Color(0xFF0D47A1),
            jerseyAccent = EgoCyan,
            hairStyle = HairStyle.ISAGI_SPROUT
        ),
        StrikerProfile(
            id = StrikerId.RIN,
            codeName = "RIN",
            fullName = "ITOSHI RIN",
            jerseyNumber = 1,
            rankTag = "RANK #1",
            weaponName = "TRIVELA CURVE",
            weaponType = WeaponType.TRIVELA_CURVE,
            weaponDesc = "Razor-sharp bending shot that curves wildly around defenders and the keeper.",
            quote = "\"SOCCER IS A WAR FOR THE TOP.\"",
            speedStat = 8,
            shotStat = 10,
            dribbleStat = 8,
            auraColor = TealCurve,
            hairColor = Color(0xFF15343D),
            hairShade = Color(0xFF236670),
            jerseyPrimary = Color(0xFF083D56),
            jerseyAccent = TealCurve,
            hairStyle = HairStyle.RIN_SIDE_SWEEP
        ),
        StrikerProfile(
            id = StrikerId.BACHIRA,
            codeName = "BACHIRA",
            fullName = "MEGURU BACHIRA",
            jerseyNumber = 8,
            rankTag = "RANK #7",
            weaponName = "MONSTER DRIBBLE",
            weaponType = WeaponType.ELASTICO_BLITZ,
            weaponDesc = "Hyper-fast elastico dash that leaves pixel afterimages and stuns nearby rivals.",
            quote = "\"MY MONSTER SAYS TO GO SOLO!\"",
            speedStat = 9,
            shotStat = 7,
            dribbleStat = 10,
            auraColor = FlowGold,
            hairColor = Color(0xFF1A1924),
            hairShade = Color(0xFFFFD426),
            jerseyPrimary = LockCobalt,
            jerseyAccent = FlowGold,
            hairStyle = HairStyle.BACHIRA_BOB
        ),
        StrikerProfile(
            id = StrikerId.BAROU,
            codeName = "BAROU",
            fullName = "SHOEI BAROU",
            jerseyNumber = 13,
            rankTag = "RANK #18",
            weaponName = "PREDATOR STRIKE",
            weaponType = WeaponType.PREDATOR_STRIKE,
            weaponDesc = "Explosive crimson cannon shot that blasts through tackles and stuns defenders.",
            quote = "\"KNEEL BEFORE THE KING OF THE FIELD.\"",
            speedStat = 7,
            shotStat = 10,
            dribbleStat = 7,
            auraColor = RivalCrimson,
            hairColor = Color(0xFF1B121E),
            hairShade = Color(0xFFB5173E),
            jerseyPrimary = Color(0xFF28122B),
            jerseyAccent = RivalCrimson,
            hairStyle = HairStyle.BAROU_SPIKES
        ),
        StrikerProfile(
            id = StrikerId.NAGI,
            codeName = "NAGI",
            fullName = "SEISHIRO NAGI",
            jerseyNumber = 7,
            rankTag = "RANK #6",
            weaponName = "BLACK HOLE TRAP",
            weaponType = WeaponType.ZERO_TRAP_VOLLEY,
            weaponDesc = "Magnetic ball control with wider pickup reach and lethal mid-air volley accuracy.",
            quote = "\"WHAT A HASSLE... LET'S END THIS.\"",
            speedStat = 7,
            shotStat = 9,
            dribbleStat = 9,
            auraColor = Color(0xFFC792EA),
            hairColor = Color(0xFFE4E9F5),
            hairShade = Color(0xFF9EB4D8),
            jerseyPrimary = Color(0xFF2B224A),
            jerseyAccent = Color(0xFFC792EA),
            hairStyle = HairStyle.NAGI_MOP
        ),
        StrikerProfile(
            id = StrikerId.CHIGIRI,
            codeName = "CHIGIRI",
            fullName = "HYOMA CHIGIRI",
            jerseyNumber = 4,
            rankTag = "RANK #4",
            weaponName = "44° PANTHER",
            weaponType = WeaponType.PANTHER_SPEED,
            weaponDesc = "Blazing sprint speed (10/10) with an angled Golden Zone curve shot from the wing.",
            quote = "\"NONE OF YOU CAN CATCH MY SPEED!\"",
            speedStat = 10,
            shotStat = 8,
            dribbleStat = 8,
            auraColor = Color(0xFFFF5370),
            hairColor = Color(0xFFB71C3A),
            hairShade = Color(0xFFFF5370),
            jerseyPrimary = Color(0xFF4A1026),
            jerseyAccent = Color(0xFFFF5370),
            hairStyle = HairStyle.CHIGIRI_LONG
        ),
        StrikerProfile(
            id = StrikerId.SHIDOU,
            codeName = "SHIDOU",
            fullName = "RYUSEI SHIDOU",
            jerseyNumber = 99,
            rankTag = "RANK #2",
            weaponName = "DRAGON DRIVE",
            weaponType = WeaponType.DRAGON_DRIVE,
            weaponDesc = "Wild acrobatic rocket shots from absurd range that explode on impact.",
            quote = "\"RIGHT IN THE WOMB OF THE GOAL!!\"",
            speedStat = 8,
            shotStat = 10,
            dribbleStat = 8,
            auraColor = Color(0xFFFF2E93),
            hairColor = Color(0xFFFFE066),
            hairShade = Color(0xFFFF2E93),
            jerseyPrimary = Color(0xFF330C2E),
            jerseyAccent = Color(0xFFFF2E93),
            skinColor = Color(0xFFD99A73),
            hairStyle = HairStyle.SHIDOU_ANTENNA
        ),
        StrikerProfile(
            id = StrikerId.KUNIGAMI,
            codeName = "KUNIGAMI",
            fullName = "RENSUKE KUNIGAMI",
            jerseyNumber = 50,
            rankTag = "WILDCARD",
            weaponName = "HERO CANNON",
            weaponType = WeaponType.WILDCARD_CANNON,
            weaponDesc = "Left-footed knuckleball missile with heavy physical steal power.",
            quote = "\"I'LL BECOME A TRUE SOCCER HERO!\"",
            speedStat = 8,
            shotStat = 10,
            dribbleStat = 6,
            auraColor = Color(0xFFFF8C00),
            hairColor = Color(0xFFE05A1B),
            hairShade = Color(0xFFFFAD42),
            jerseyPrimary = Color(0xFF102A4A),
            jerseyAccent = Color(0xFFFF8C00),
            hairStyle = HairStyle.KUNIGAMI_BRAWLER
        )
    )

    fun byId(id: StrikerId): StrikerProfile = all.first { it.id == id }
}

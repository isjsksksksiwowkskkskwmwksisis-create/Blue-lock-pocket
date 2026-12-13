package com.example.game.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.model.PlayerInventory
import com.example.game.model.ShopSkill
import com.example.game.model.SkillCatalog
import com.example.game.model.SkillId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.shopDataStore: DataStore<Preferences> by preferencesDataStore(name = "ego_striker_shop")

class ShopRepository(private val context: Context) {
    private val coinsKey = intPreferencesKey("ego_coins")
    private val ownedKey = stringSetPreferencesKey("owned_skills")
    private val equippedKey = stringSetPreferencesKey("equipped_skills")

    val inventoryFlow: Flow<PlayerInventory> = context.shopDataStore.data.map { prefs ->
        val coins = prefs[coinsKey] ?: 300
        val owned = (prefs[ownedKey] ?: emptySet())
            .mapNotNull { raw -> SkillId.entries.firstOrNull { it.name == raw } }
            .toSet()
        val equipped = (prefs[equippedKey] ?: emptySet())
            .mapNotNull { raw -> SkillId.entries.firstOrNull { it.name == raw } }
            .filter { it in owned }
            .take(SkillCatalog.MAX_EQUIPPED)
            .toSet()
        PlayerInventory(
            egoCoins = coins,
            ownedSkillIds = owned,
            equippedSkillIds = equipped
        )
    }

    suspend fun awardCoins(amount: Int) {
        if (amount <= 0) return
        context.shopDataStore.edit { prefs ->
            val current = prefs[coinsKey] ?: 300
            prefs[coinsKey] = current + amount
        }
    }

    suspend fun buySkill(skill: ShopSkill): Boolean {
        var bought = false
        context.shopDataStore.edit { prefs ->
            val currentCoins = prefs[coinsKey] ?: 300
            val owned = (prefs[ownedKey] ?: emptySet()).toMutableSet()
            if (skill.id.name in owned || currentCoins < skill.price) {
                return@edit
            }
            prefs[coinsKey] = currentCoins - skill.price
            owned.add(skill.id.name)
            prefs[ownedKey] = owned

            val equipped = (prefs[equippedKey] ?: emptySet()).toMutableSet()
            if (equipped.size < SkillCatalog.MAX_EQUIPPED) {
                equipped.add(skill.id.name)
                prefs[equippedKey] = equipped
            }
            bought = true
        }
        return bought
    }

    suspend fun toggleEquip(skillId: SkillId) {
        context.shopDataStore.edit { prefs ->
            val owned = prefs[ownedKey] ?: emptySet()
            if (skillId.name !in owned) return@edit
            val equipped = (prefs[equippedKey] ?: emptySet()).toMutableSet()
            if (skillId.name in equipped) {
                equipped.remove(skillId.name)
            } else if (equipped.size < SkillCatalog.MAX_EQUIPPED) {
                equipped.add(skillId.name)
            }
            prefs[equippedKey] = equipped
        }
    }
}

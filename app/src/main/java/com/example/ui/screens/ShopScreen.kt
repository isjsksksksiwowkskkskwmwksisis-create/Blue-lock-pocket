package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.model.*
import com.example.ui.theme.*

@Composable
fun ShopScreen(
    inventory: PlayerInventory,
    onBuySkill: (ShopSkill) -> Unit,
    onToggleEquip: (SkillId) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedCategory by remember { mutableStateOf<SkillCategory?>(null) }
    var inspectedSkill by remember { mutableStateOf(SkillCatalog.all.first()) }

    val filteredSkills = remember(selectedCategory) {
        if (selectedCategory == null) SkillCatalog.all
        else SkillCatalog.all.filter { it.category == selectedCategory }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PitchVoid)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Top Header with Back, Title, Slots, and Ego Coin Wallet
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .testTag("shop_back_button")
                        .minimumInteractiveComponentSize()
                        .background(PanelNavy)
                        .border(2.dp, TurfGlowLine)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = PixelWhite
                    )
                }
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ShoppingBag,
                            contentDescription = null,
                            tint = FlowGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "EGO SKILL SHOP",
                            style = MaterialTheme.typography.headlineMedium,
                            color = FlowGold
                        )
                    }
                    Text(
                        text = "BUY & EQUIP UP TO 3 SKILLS FOR MATCHES",
                        style = MaterialTheme.typography.bodyMedium,
                        color = PixelSilver
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .background(PanelNavy)
                        .border(2.dp, EgoCyan)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "SLOTS ${inventory.equippedSkillIds.size}/${SkillCatalog.MAX_EQUIPPED}",
                        style = MaterialTheme.typography.labelSmall,
                        color = EgoCyan
                    )
                }

                Box(
                    modifier = Modifier
                        .testTag("shop_coins_badge")
                        .background(PanelNavyElevated)
                        .border(2.dp, FlowGold)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "${inventory.egoCoins} EG",
                        style = MaterialTheme.typography.labelLarge,
                        color = FlowGold
                    )
                }
            }
        }

        // Category Filter Row
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CategoryChip(
                label = "ALL",
                selected = selectedCategory == null,
                onClick = { selectedCategory = null },
                tag = "shop_cat_all"
            )
            SkillCategory.entries.forEach { cat ->
                CategoryChip(
                    label = cat.label,
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    tag = "shop_cat_${cat.name.lowercase()}"
                )
            }
        }

        // Split Landscape Body: Left = 2-Col Skill Grid, Right = Inspected Skill + Active Loadout
        Row(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .weight(1.2f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredSkills, key = { it.id.name }) { skill ->
                    val isOwned = skill.id in inventory.ownedSkillIds
                    val isEquipped = skill.id in inventory.equippedSkillIds
                    val isSelected = inspectedSkill.id == skill.id

                    ShopSkillCard(
                        skill = skill,
                        isOwned = isOwned,
                        isEquipped = isEquipped,
                        isInspected = isSelected,
                        canAfford = inventory.egoCoins >= skill.price,
                        onClick = { inspectedSkill = skill }
                    )
                }
            }

            // Right Detail & Purchase Panel
            val isOwned = inspectedSkill.id in inventory.ownedSkillIds
            val isEquipped = inspectedSkill.id in inventory.equippedSkillIds
            val canAfford = inventory.egoCoins >= inspectedSkill.price
            val slotsFull = inventory.equippedSkillIds.size >= SkillCatalog.MAX_EQUIPPED

            PixelPanel(
                borderColor = inspectedSkill.accentColor,
                modifier = Modifier
                    .weight(0.8f)
                    .fillMaxHeight()
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .background(inspectedSkill.accentColor)
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = inspectedSkill.category.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PitchVoid
                                )
                            }
                            Text(
                                text = inspectedSkill.shortTag,
                                style = MaterialTheme.typography.labelSmall,
                                color = inspectedSkill.accentColor
                            )
                        }

                        Text(
                            text = inspectedSkill.name,
                            style = MaterialTheme.typography.headlineMedium,
                            color = PixelWhite
                        )

                        Text(
                            text = inspectedSkill.description,
                            style = MaterialTheme.typography.bodyLarge,
                            color = PixelSilver
                        )
                    }

                    // Active Loadout Summary
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "ACTIVE LOADOUT (${inventory.equippedSkillIds.size}/${SkillCatalog.MAX_EQUIPPED})",
                            style = MaterialTheme.typography.labelSmall,
                            color = EgoCyan
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val equippedList = inventory.equippedSkillIds.map { SkillCatalog.byId(it) }
                            for (slot in 0 until SkillCatalog.MAX_EQUIPPED) {
                                val eq = equippedList.getOrNull(slot)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .background(PitchVoid)
                                        .border(1.dp, eq?.accentColor ?: TurfGlowLine)
                                        .padding(horizontal = 6.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = eq?.name?.split(" ")?.firstOrNull() ?: "EMPTY",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp),
                                        color = eq?.accentColor ?: PixelMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Buy / Equip CTA
                    when {
                        !isOwned -> {
                            PixelButton(
                                text = if (canAfford) "BUY ${inspectedSkill.price} EG" else "NEED ${inspectedSkill.price} EG",
                                onClick = { onBuySkill(inspectedSkill) },
                                tag = "shop_buy_button",
                                enabled = canAfford,
                                containerColor = FlowGold,
                                contentColor = PitchVoid,
                                borderColor = PixelWhite,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        isEquipped -> {
                            PixelButton(
                                text = "UNEQUIP SKILL",
                                onClick = { onToggleEquip(inspectedSkill.id) },
                                tag = "shop_unequip_button",
                                containerColor = PanelNavyElevated,
                                contentColor = RivalCrimson,
                                borderColor = RivalCrimson,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        else -> {
                            PixelButton(
                                text = if (slotsFull) "SLOTS FULL (3/3)" else "EQUIP SKILL",
                                onClick = { onToggleEquip(inspectedSkill.id) },
                                tag = "shop_equip_button",
                                enabled = !slotsFull,
                                containerColor = DirectLime,
                                contentColor = PitchVoid,
                                borderColor = PixelWhite,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    Box(
        modifier = Modifier
            .testTag(tag)
            .minimumInteractiveComponentSize()
            .background(if (selected) EgoCyan else PanelNavy)
            .border(2.dp, if (selected) PixelWhite else TurfGlowLine)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) PitchVoid else PixelSilver
        )
    }
}

@Composable
private fun ShopSkillCard(
    skill: ShopSkill,
    isOwned: Boolean,
    isEquipped: Boolean,
    isInspected: Boolean,
    canAfford: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .testTag("shop_card_${skill.id.name.lowercase()}")
            .fillMaxWidth()
            .background(if (isInspected) PanelNavyElevated else PanelNavy)
            .border(
                width = if (isInspected) 2.5.dp else 1.5.dp,
                color = if (isInspected) skill.accentColor else TurfGlowLine
            )
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = skill.category.label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp),
                color = skill.accentColor
            )
            when {
                isEquipped -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Equipped",
                            tint = DirectLime,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "EQUIPPED",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp),
                            color = DirectLime
                        )
                    }
                }
                isOwned -> {
                    Text(
                        text = "OWNED",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp),
                        color = EgoCyan
                    )
                }
                else -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = if (canAfford) Icons.Default.Bolt else Icons.Default.Lock,
                            contentDescription = null,
                            tint = if (canAfford) FlowGold else PixelMuted,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "${skill.price} EG",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp),
                            color = if (canAfford) FlowGold else PixelMuted
                        )
                    }
                }
            }
        }

        Text(
            text = skill.name,
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 10.sp),
            color = PixelWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Text(
            text = skill.shortTag,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
            color = PixelSilver,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

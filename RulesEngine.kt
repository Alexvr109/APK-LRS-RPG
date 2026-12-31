package de.lrspenandpaper.app

import kotlin.random.Random

/**
 * Zentrale, reine Spielregeln. Keine Android-Abhängigkeiten.
 * Dadurch kann die Engine später unabhängig von der Oberfläche getestet werden.
 */
object RulesEngine {
    data class CheckInput(
        val attributeModifier: Int,
        val skillBonus: Int = 0,
        val stateModifier: Int = 0,
        val difficulty: Int
    )

    enum class CheckResult { FAILURE, SUCCESS, STRONG_SUCCESS, LUCKY_STRIKE, STUMBLE }

    data class CheckOutput(
        val die: Int,
        val total: Int,
        val difficulty: Int,
        val result: CheckResult,
        val explanation: String
    )

    enum class DamageType(val base: Int, val dieSides: Int) {
        LIGHT(2, 2),
        MEDIUM(3, 3),
        HEAVY(5, 4)
    }

    data class Attackant(
        val name: String,
        val attributeModifier: Int,
        val skillBonus: Int = 0,
        val stateModifier: Int = 0
    )

    data class Defender(
        val name: String,
        val attributeModifier: Int,
        val skillBonus: Int = 0,
        val armorBonus: Int = 0,
        val stateModifier: Int = 0,
        val armorReduction: Int = 0
    )

    enum class AttackResult { HIT, GRAZE, PARRIED }

    data class AttackOutput(
        val attackRoll: Int,
        val defenseRoll: Int,
        val attackTotal: Int,
        val defenseTotal: Int,
        val result: AttackResult,
        val rolledDamage: Int,
        val armorReduction: Int,
        val finalDamage: Int,
        val explanation: String
    )

    fun modifierFor(attribute: Int): Int = when (attribute) {
        in 6..7 -> -2
        in 8..9 -> -1
        in 10..11 -> 0
        in 12..13 -> 1
        in 14..15 -> 2
        else -> 0
    }

    fun maxLp(baseLp: Int, constitution: Int): Int =
        maxOf(10, baseLp + modifierFor(constitution) * 3)

    fun skillBonus(level: Int): Int = when (level) {
        1 -> 2
        2 -> 4
        3 -> 6
        else -> 0
    }

    fun rollCheck(input: CheckInput, random: Random = Random): CheckOutput {
        val die = random.nextInt(1, 21)
        val total = die + input.attributeModifier + input.skillBonus + input.stateModifier
        val result = when {
            die == 1 -> CheckResult.STUMBLE
            die == 20 -> CheckResult.LUCKY_STRIKE
            total >= input.difficulty + 5 -> CheckResult.STRONG_SUCCESS
            total >= input.difficulty -> CheckResult.SUCCESS
            else -> CheckResult.FAILURE
        }
        val explanation = when (result) {
            CheckResult.STUMBLE -> "Stolperstein: Es entsteht eine kleine Komplikation. Die Geschichte bleibt spielbar."
            CheckResult.LUCKY_STRIKE -> "Glückstreffer: Die Aktion gelingt mindestens. Meist entsteht ein zusätzlicher Vorteil."
            CheckResult.STRONG_SUCCESS -> "Besonders guter Erfolg: Das Ziel gelingt mit einem zusätzlichen Vorteil."
            CheckResult.SUCCESS -> "Erfolg: Das Ziel wird erreicht."
            CheckResult.FAILURE -> "Kein Erfolg: Es entsteht eine Folge oder eine neue Möglichkeit. Die Geschichte wird nicht blockiert."
        }
        return CheckOutput(die, total, input.difficulty, result, explanation)
    }

    fun rollAttack(
        attacker: Attackant,
        defender: Defender,
        damageType: DamageType,
        random: Random = Random
    ): AttackOutput {
        val attackDie = random.nextInt(1, 21)
        val defenseDie = random.nextInt(1, 21)
        val attackTotal = attackDie + attacker.attributeModifier + attacker.skillBonus + attacker.stateModifier
        val defenseTotal = defenseDie + defender.attributeModifier + defender.skillBonus +
            defender.armorBonus + defender.stateModifier

        // Die vereinbarte aktive Gegenüberstellung: Gleichstand = genau 1 LP Streifschaden.
        val result = when {
            attackTotal > defenseTotal -> AttackResult.HIT
            attackTotal == defenseTotal -> AttackResult.GRAZE
            else -> AttackResult.PARRIED
        }

        val rolledDamage = when (damageType) {
            DamageType.LIGHT -> damageType.base + random.nextInt(1, damageType.dieSides + 1)
            DamageType.MEDIUM -> damageType.base + random.nextInt(1, damageType.dieSides + 1)
            DamageType.HEAVY -> damageType.base + random.nextInt(1, damageType.dieSides + 1)
        }

        val finalDamage = when (result) {
            AttackResult.PARRIED -> 0
            AttackResult.GRAZE -> 1 // Streifschaden wird nie durch Rüstung reduziert.
            AttackResult.HIT -> maxOf(0, rolledDamage - defender.armorReduction)
        }

        val explanation = when (result) {
            AttackResult.HIT -> "Treffer: $rolledDamage Schaden, Rüstung fängt ${rolledDamage - finalDamage} LP ab."
            AttackResult.GRAZE -> "Gleichstand: genau 1 LP Streifschaden. Rüstung verändert diesen Schaden nicht."
            AttackResult.PARRIED -> "Abgewehrt: Der Verteidigungswurf ist höher. Kein Schaden."
        }

        return AttackOutput(
            attackDie, defenseDie, attackTotal, defenseTotal,
            result, rolledDamage, defender.armorReduction, finalDamage, explanation
        )
    }

    fun applyDamage(currentLp: Int, damage: Int): Int =
        (currentLp - damage.coerceAtLeast(0)).coerceAtLeast(0)

    fun heal(currentLp: Int, maxLp: Int, amount: Int): Int =
        (currentLp + amount.coerceAtLeast(0)).coerceAtMost(maxLp)
}

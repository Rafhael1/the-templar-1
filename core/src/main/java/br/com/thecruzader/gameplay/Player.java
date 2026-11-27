package br.com.thecruzader.gameplay;

import br.com.thecruzader.level.Bounds;
import br.com.thecruzader.level.LevelData;

import java.util.List;

public final class Player {
    public enum DamageCause {MELEE, HEAVY, ARROW, SPEAR, COMMANDER_ARROW, CHARGE, FIRE, POT, FALL, THIRST, HUNGER, HEAT}

    DamageCause lastDamageCause;
    double damageNotice;

    void recordDamage(DamageCause cause) {
        lastDamageCause = cause;
        damageNotice = 3;
    }

    public DamageCause lastDamageCause() {
        return lastDamageCause;
    }

    public double damageNotice() {
        return damageNotice;
    }

    public static final double WIDTH = LevelData.PLAYER_WIDTH, HEIGHT = LevelData.PLAYER_HEIGHT, DODGE_COOLDOWN = 1.4;
    private final int maxHealth;
    private List<SpecialAbility> abilities = List.of();
    private final int[] charges = new int[2];
    SpecialAbility attackAbility;
    private int nockedArrowSlot = -1;

    void equip(List<SpecialAbility> selected) {
        abilities = List.copyOf(selected);
        refillSpecialCharges();
    }

    void refillSpecialCharges() {
        for (int i = 0; i < abilities.size(); i++) charges[i] = abilities.get(i).charges();
    }

    void equipUnlockedBow() {
        if (abilities.contains(SpecialAbility.BOW) || abilities.size() == charges.length) return;
        var loadout = new java.util.ArrayList<>(abilities);
        charges[abilities.size()] = SpecialAbility.BOW.charges();
        loadout.add(SpecialAbility.BOW);
        abilities = List.copyOf(loadout);
    }

    void restoreLoadout(Player previous) {
        equip(previous.abilities);
        int bowSlot = abilities.indexOf(SpecialAbility.BOW);
        if (bowSlot >= 0) charges[bowSlot] = previous.charges[bowSlot];
    }

    public List<SpecialAbility> abilities() {
        return abilities;
    }

    public int specialCharges(int slot) {
        return charges[slot];
    }

    boolean collectArrow() {
        int slot = abilities.indexOf(SpecialAbility.BOW);
        if (slot < 0 || charges[slot] >= SpecialAbility.BOW.charges()) return false;
        charges[slot]++;
        return true;
    }

    public boolean goldenStrike() {
        return attack.running() && attackAbility == SpecialAbility.GOLDEN_STRIKE;
    }

    public boolean drawingBow() {
        return attack.running() && attackAbility == SpecialAbility.BOW;
    }

    boolean releaseArrow(List<Arrow> arrows) {
        if (!drawingBow() || attack.phase() != Attack.Phase.ACTIVE || nockedArrowSlot < 0 || health <= 0)
            return false;
        double origin = x + WIDTH / 2;
        arrows.add(new Arrow(origin, y + 32, origin + facing, y + 32, Arrow.Kind.PLAYER));
        charges[nockedArrowSlot]--;
        nockedArrowSlot = -1;
        return true;
    }

    double attackDamageMultiplier() {
        return attackAbility == null ? 1 : attackAbility.damageMultiplier();
    }

    boolean startSpecial(int slot) {
        if (slot < 0 || slot >= abilities.size() || charges[slot] == 0
            || blocking || dodging() || !attack.start()) return false;
        attackAbility = abilities.get(slot);
        if (attackAbility == SpecialAbility.BOW) nockedArrowSlot = slot;
        else charges[slot]--;
        attackBuffer = 0;
        attackDirection = AttackDirection.SIDE;
        bounced = false;
        return true;
    }
    double previousX, previousY;
    double x, y, vx, vy, invulnerable, dodge, dodgeCooldown, coyote, jumpBuffer;
    int facing = 1, health;
    public enum AttackDirection { SIDE, DOWN }

    boolean grounded, blocking;
    double blockFlash, hurtFlash;
    double parryWindow, parryFlash, attackBuffer;
    boolean shieldHeld, bufferedDown, bounced, downwardAttackUsed;
    AttackDirection attackDirection = AttackDirection.SIDE;
    final Attack attack = new Attack(0.10, 0.12, 0.22);

    Player(LevelData.Point point) {
        this(point, GameRules.DEFAULT);
    }

    Player(LevelData.Point point, GameRules rules) {
        maxHealth = rules.playerHearts();
        health = maxHealth;
        previousX = x = point.x();
        previousY = y = point.y();
    }

    public double interpolatedX(double alpha) { return previousX + (x - previousX) * alpha; }
    public double interpolatedY(double alpha) { return previousY + (y - previousY) * alpha; }

    public double x() {
        return x;
    }

    public double y() {
        return y;
    }

    public double speed() {
        return vx;
    }

    public int facing() {
        return facing;
    }

    public int maxHealth() {
        return maxHealth;
    }

    public int health() {
        return health;
    }

    public boolean grounded() {
        return grounded;
    }

    public boolean dodging() {
        return dodge > 0;
    }

    public double dodgeCooldown() {
        return dodgeCooldown;
    }

    public double invulnerable() {
        return invulnerable;
    }

    public Attack attack() {
        return attack;
    }

    public boolean blocking() {
        return blocking;
    }

    public double blockFlash() {
        return blockFlash;
    }

    public double hurtFlash() {
        return hurtFlash;
    }

    public double parryFlash() {
        return parryFlash;
    }

    public AttackDirection attackDirection() {
        return attackDirection;
    }

    public Bounds weaponBounds() {
        return attackDirection == AttackDirection.DOWN
                ? new Bounds(x - 6, y - 48, WIDTH + 12, 52)
                : new Bounds(facing > 0 ? x + 18 : x - 64, y + 9, 74, 39);
    }

    public Bounds bounds() {
        return new Bounds(x, y, WIDTH, HEIGHT);
    }
}

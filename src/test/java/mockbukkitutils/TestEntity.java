package mockbukkitutils;

import org.mockbukkit.mockbukkit.entity.EntityMock;

/**
 * A custom EntityMock class that attempts to override so-called missing functions that are present in the real Entity class. This is to avoid errors when running tests that rely on these functions.
 */
public class TestEntity extends EntityMock {
    public TestEntity(org.mockbukkit.mockbukkit.ServerMock server, String name, java.util.UUID uuid) {
        super(server, uuid);
    }

    public double getLastDamage() {
        return 0;
    }

    /* Entity methods added by the 26.4 API, which the MockBukkit 26.3 EntityMock doesn't implement (no @Override, so this
     * class also compiles against the 26.3 API). */
    public boolean isAlliedTo(org.bukkit.entity.Entity other) { return false; }
    public boolean isInvulnerableTo(org.bukkit.damage.DamageSource source) { return false; }
    public boolean isMarkedInvulnerable() { return false; }
    public double getDefaultGravity() { return 0.08D; }
    public double getGravity() { return 0.08D; }
    public float getAirDrag() { return 0.02F; }
    public int getInvulnerableTime() { return 0; }
    public void setInvulnerableTime(int ticks) { }
    public java.util.Map<net.kyori.adventure.key.Key, java.util.function.Predicate<org.bukkit.entity.Entity>> getAdditionalAlliedRules() { return java.util.Collections.emptyMap(); }
    public void addAdditionalAlliedRule(net.kyori.adventure.key.Key key, java.util.function.Predicate<org.bukkit.entity.Entity> rule) { }
    public void removeAdditionalAlliedRule(net.kyori.adventure.key.Key key) { }
    public void removeAdditionalAlliedRule(net.kyori.adventure.key.Namespaced key) { }
}

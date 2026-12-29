package com.neighborsbear.notsofriendlyships.sail;

import com.talhanation.smallships.api.ShipBridge;
import com.talhanation.smallships.world.entity.ship.Ship;
import com.talhanation.smallships.world.wind.Wind;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 배 한 척의 키. 플레이어가 누르는 키(W, S, A, D, 돛)만 누른다.
 *
 * 먼 길은 {@link Route}가 정하고, 여기서는 몇 초 앞을 내다보며 부딪히지 않는 쪽 가운데 가장 빠른 쪽으로 돈다.
 */
public final class Helm {
    private static final int THINK = 4, LOOK_TICKS = 140, LOOK_STEP = 7, REROUTE = 50;

    private final ServerLevel level;
    private final Ship ship;
    private Hull hull;
    private SeaChart chart;
    private List<Vec3> route = List.of();
    private long routed = Long.MIN_VALUE / 2;
    private float turn;
    private int stuck, backing, sail;
    private boolean cramped, ahead;
    private Vec3 lastSpot = Vec3.ZERO;

    public Helm(ServerLevel level, Ship ship) {
        this.level = level;
        this.ship = ship;
        this.hull = Hull.of(ship);
    }

    public Hull hull() {
        return hull;
    }

    @Nullable
    public SeaChart chart() {
        return chart;
    }

    /** 길이 막혀 오래 나아가지 못했는지 */
    public boolean isStuck() {
        return stuck > 30;
    }

    public static float yawTo(double dx, double dz) {
        return (float) Math.toDegrees(Math.atan2(-dx, dz));
    }

    public static Vec3 heading(float yaw) {
        return new Vec3(-Mth.sin(yaw * Mth.DEG_TO_RAD), 0, Mth.cos(yaw * Mth.DEG_TO_RAD));
    }

    /**
     * 매 틱 부른다.
     *
     * @param goal   가고 싶은 곳. 멀면 길을 찾아간다.
     * @param facing 목표가 가까울 때 뱃머리를 둘 방향. 없으면 목표를 향한다.
     * @param power  돛을 얼마나 펼지 0에서 4. 0이면 돛을 접고 제자리에서 뱃머리만 돌린다.
     * @param mind   비켜 갈 다른 배
     */
    public void sail(Vec3 goal, @Nullable Float facing, int power, List<Ship> mind) {
        long time = level.getGameTime();
        if ((time + ship.getId()) % THINK == 0) think(goal, facing, power, mind, time);
        press();
    }

    private void think(Vec3 goal, @Nullable Float facing, int power, List<Ship> mind, long time) {
        if (chart == null || time % 100 < THINK) {
            hull = Hull.of(ship);
            int water = SeaChart.waterAt(level, ship.getX(), ship.getY(), ship.getZ());
            if (water != Integer.MIN_VALUE) chart = new SeaChart(level, water, hull.depth());
            if (chart == null) return;
        }
        Vec3 at = ship.position();
        float wanted = facing != null ? facing : yawTo(aim(at, goal, time).subtract(at));
        turn = choose(at, wanted, mind);
        sail = cramped ? 0 : power;

        // 제자리에 묶였으면 뒤로 물러났다가 다시 간다
        if (power > 0 && at.distanceToSqr(lastSpot) < 0.04) stuck++;
        else if (stuck > 0) stuck--;
        lastSpot = at;
        if (power > 0 && stuck > 10 && !ahead && backing <= 0) backing = 160;
        if (backing > 0) backing -= THINK;
    }

    private static float yawTo(Vec3 d) {
        return yawTo(d.x, d.z);
    }

    /** 곧장 갈 수 있으면 목표, 아니면 뱃길에서 곧장 갈 수 있는 가장 먼 길목 */
    private Vec3 aim(Vec3 at, Vec3 goal, long time) {
        double wide = hull.beam() / 2 + 2, far = at.distanceTo(goal);
        Vec3 near = far > 96 ? at.add(goal.subtract(at).scale(96 / far)) : goal;
        if (chart.straight(at.x, at.z, near.x, near.z, wide)) {
            route = List.of();
            return goal;
        }
        if (time - routed > REROUTE) {
            routed = time;
            route = Route.find(chart, at, goal, wide + 1);
        }
        for (int i = route.size() - 1; i >= 0; i--) {
            Vec3 point = route.get(i);
            if (chart.straight(at.x, at.z, point.x, point.z, wide)) return point;
        }
        return route.isEmpty() ? goal : route.get(0);
    }

    /** 지금부터 얼마나 돌지 고른다. 양수는 우현. */
    private float choose(Vec3 at, float wanted, List<Ship> mind) {
        float yaw = ship.getYRot(), off = Mth.wrapDegrees(wanted - yaw), best = 0;
        double top = -Double.MAX_VALUE;
        int clear = 0;
        Wind wind = ship.getWind();
        for (int i = -10; i <= 11; i++) {
            float angle = i == 11 ? Mth.clamp(off, -150, 150) : i * 15;
            int hit = clearFor(at, yaw, angle, mind);
            float after = Mth.wrapDegrees(off - angle);
            double score = Mth.cos(after * Mth.DEG_TO_RAD) * (0.2 + 0.8 * windFactor(wind, yaw + angle)) - Math.abs(angle) * 0.0006
                    - (hit < LOOK_TICKS ? 3.0 * (1 - (double) hit / LOOK_TICKS) + 0.3 : 0) - Math.abs(Mth.wrapDegrees(angle - turn)) * 0.0004;
            if (score > top) {
                top = score;
                best = angle;
                clear = hit;
            }
        }
        // 어디로 돌아도 곧 부딪히면 돛을 접는다
        cramped = clear < 45;
        ahead = clearFor(at, yaw, 0, mind) >= LOOK_TICKS;
        return best;
    }

    private float windFactor(Wind wind, float yaw) {
        float zone = switch (wind.getZone(yaw)) {
            case HEAD_WIND -> hull.headWind();
            case SIDE_WIND -> hull.sideWind();
            case TAIL_WIND -> hull.tailWind();
        };
        return 1 + (zone - 1) * wind.strength();
    }

    /** angle만큼 돌고 곧장 갈 때 몇 틱 동안 부딪히지 않는지 */
    private int clearFor(Vec3 at, float yaw, float angle, List<Ship> mind) {
        double x = at.x, z = at.z;
        float speed = Math.max(ship.getSpeed(), 0.16F), rot = ship.getRotSpeed(), left = angle;
        for (int t = LOOK_STEP; t <= LOOK_TICKS; t += LOOK_STEP) {
            float target = Math.signum(left) * hull.maxTurn();
            rot += Mth.clamp(target - rot, -hull.turnStep() * LOOK_STEP, hull.turnStep() * LOOK_STEP);
            float step = Mth.abs(left) < 0.01F ? 0 : Math.signum(left) * Math.min(Math.abs(left), Math.max(0.05F, Math.abs(rot)) * LOOK_STEP);
            yaw += step;
            left -= step;
            Vec3 dir = heading(yaw);
            x += dir.x * speed * LOOK_STEP;
            z += dir.z * speed * LOOK_STEP;
            double half = hull.half(), side = hull.beam() / 2 + 0.5;
            if (!chart.open(x + dir.x * (half + 1.5), z + dir.z * (half + 1.5)) || !chart.open(x - dir.x * half, z - dir.z * half)
                    || !chart.open(x - dir.z * side, z + dir.x * side) || !chart.open(x + dir.z * side, z - dir.x * side)) return t;
            for (Ship other : mind) {
                Vec3 there = other.position().add(heading(other.getYRot()).scale(other.getSpeed() * t));
                double reach = half * 0.7 + other.getParts().stream().filter(part -> !part.mast()).mapToDouble(part -> Math.abs(part.v())).max().orElse(2) * 0.7 + 3;
                if (Math.abs(there.x - x) < reach && Math.abs(there.z - z) < reach && Math.hypot(there.x - x, there.z - z) < reach) return t;
            }
        }
        return LOOK_TICKS;
    }

    private void press() {
        int now = ShipBridge.getSailState(ship);
        float rot = ship.getRotSpeed();
        // 키를 놓아도 더 도는 만큼 미리 놓는다
        float coast = rot * Math.abs(rot) / (2 * hull.turnDecay());
        float left = turn - coast;
        boolean right = left > 2.5F, port = left < -2.5F;
        if (backing > 0) {
            if (now > 0) ShipBridge.pressSailKey(ship);
            // 뒤로 갈 때도 뱃머리는 키를 누른 쪽으로 돈다
            ShipBridge.pressKeys(ship, false, true, port, right);
            return;
        }
        if (sail == 0) {
            if (now > 0) ShipBridge.pressSailKey(ship);
            // 좁은 곳에서는 삿대로 천천히 간다
            ShipBridge.pressKeys(ship, cramped && stuck < 6, cramped && stuck >= 6, port, right);
            return;
        }
        if (now == 0 && ShipBridge.getSailCooldown(ship) == 0) ShipBridge.pressSailKey(ship);
        boolean ready = ShipBridge.getSailCooldown(ship) == 0;
        ShipBridge.pressKeys(ship, now > 0 && now < sail && ready, now > sail && ready, port, right);
    }

    /** 돛을 접고 멈춘다 */
    public void heaveTo() {
        if (ShipBridge.getSailState(ship) > 0) ShipBridge.pressSailKey(ship);
        ShipBridge.pressKeys(ship, false, false, false, false);
        turn = 0;
    }

    /** 뱃머리, 가운데, 고물이 모두 깊은 물에 들어가는 자리인지 */
    public static boolean fits(SeaChart chart, Hull hull, double x, double z, float yaw) {
        Vec3 dir = heading(yaw);
        for (double v = -hull.half() - 2; v <= hull.half() + 2; v += 2)
            for (double h : new double[]{-hull.beam() / 2 - 1, 0, hull.beam() / 2 + 1})
                if (!chart.open(x + dir.x * v - dir.z * h, z + dir.z * v + dir.x * h)) return false;
        return true;
    }

    public AABB reach(double far) {
        return ship.getBoundingBox().inflate(far, 32, far);
    }
}

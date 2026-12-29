package com.neighborsbear.notsofriendlyships.ship;

import com.neighborsbear.notsofriendlyships.sail.Helm;
import com.talhanation.smallships.api.ShipBridge;
import com.talhanation.smallships.world.entity.projectile.AbstractCannonBall;
import com.talhanation.smallships.world.entity.cannon.Cannon;
import com.talhanation.smallships.world.entity.ship.Ship;
import com.talhanation.smallships.world.item.CannonBallItem;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** 뱃전 대포를 겨누는 계산. 포탄은 플레이어의 것과 똑같이 난다. */
public final class Gunnery {
    /** 심지에 불을 붙이고 포탄이 나갈 때까지의 평균 */
    private static final int FUZE = Cannon.FUZE_MIN_TICKS + Cannon.FUZE_RANDOM_TICKS / 2;
    private static final float PITCH_MIN = -10, PITCH_MAX = 30, SWING = 10;

    /** @param bears 포가 그쪽까지 돌아가는지 */
    public record Aim(boolean starboard, float pitch, float rotation, boolean bears) {}

    /** 한쪽 뱃전으로 배를 겨눈다. ahead는 뱃머리 앞으로 일부러 빗나가게 할 거리. */
    @Nullable
    public static Aim aim(Ship ship, Ship target, CannonBallItem.Type ammo, double range, double ahead) {
        Vec3 way = Helm.heading(target.getYRot()).scale(target.getSpeed());
        Vec3 own = Helm.heading(ship.getYRot()).scale(ship.getSpeed());
        Vec3 to = target.position().subtract(ship.position());
        boolean starboard = Mth.wrapDegrees(Helm.yawTo(to.x, to.z) - ship.getYRot()) > 0;
        Vec3 muzzle = muzzle(ship, starboard);
        if (muzzle == null) return null;
        float speed = Cannon.BASE_SPEED * ammo.speedMultiplier;
        double time = 10, height = target.getY() + 1.2;
        Vec3 spot = target.position();
        float pitch = 0;
        for (int i = 0; i < 3; i++) {
            spot = target.position().add(way.scale(time + FUZE)).add(Helm.heading(target.getYRot()).scale(ahead)).subtract(own.scale(FUZE));
            double far = Math.hypot(spot.x - muzzle.x, spot.z - muzzle.z);
            if (far > range) return null;
            double[] shot = pitchFor(far, height - muzzle.y, speed);
            if (shot == null) return null;
            pitch = (float) shot[0];
            time = shot[1];
        }
        // 심지가 타는 동안 배가 도는 만큼
        float yaw = ship.getYRot() + ship.getRotSpeed() * FUZE;
        float off = Mth.wrapDegrees(Helm.yawTo(spot.x - muzzle.x, spot.z - muzzle.z) - yaw - (starboard ? 90 : -90));
        float rotation = starboard ? off : -off;
        // 배는 길어서 조금 어긋나도 맞는다
        double slack = ahead > 0 ? 6 : Math.toDegrees(Math.atan2(1.5, Math.hypot(spot.x - muzzle.x, spot.z - muzzle.z)));
        return new Aim(starboard, pitch, Mth.clamp(rotation, -SWING, SWING), Math.abs(rotation) <= SWING + slack);
    }

    @Nullable
    private static Vec3 muzzle(Ship ship, boolean starboard) {
        ListTag guns = ShipBridge.getCannons(ship);
        Vec3 sum = Vec3.ZERO;
        int count = 0;
        for (int i = 0; i < guns.size(); i++) {
            CompoundTag gun = guns.getCompound(i);
            if (gun.getBoolean("Starboard") != starboard) continue;
            sum = sum.add(gun.getDouble("X"), gun.getDouble("Y"), gun.getDouble("Z"));
            count++;
        }
        return count == 0 ? null : sum.scale(1.0 / count);
    }

    /** 이 거리에서 그 높이를 맞히는 각도와 날아가는 시간. 닿지 않으면 없음. */
    @Nullable
    static double[] pitchFor(double far, double rise, float speed) {
        double low = PITCH_MIN, high = PITCH_MAX;
        double[] end = heightAt(far, high, speed);
        if (end == null || end[0] < rise) return null;
        for (int i = 0; i < 14; i++) {
            double mid = (low + high) / 2;
            double[] shot = heightAt(far, mid, speed);
            if (shot == null || shot[0] < rise) low = mid;
            else {
                high = mid;
                end = shot;
            }
        }
        return new double[]{high, end[1]};
    }

    @Nullable
    private static double[] heightAt(double far, double pitch, float speed) {
        double vx = speed * Math.cos(Math.toRadians(pitch)), vy = speed * Math.sin(Math.toRadians(pitch)), x = 0, y = 0;
        for (int t = 1; t < 120; t++) {
            if (x + vx >= far) return new double[]{y + vy * (far - x) / vx, t};
            x += vx;
            y += vy;
            vx *= AbstractCannonBall.DRAG;
            vy = vy * AbstractCannonBall.DRAG - AbstractCannonBall.GRAVITY;
        }
        return null;
    }

    private Gunnery() {
    }
}

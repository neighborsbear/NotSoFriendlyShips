package com.neighborsbear.notsofriendlyships.sail;

import it.unimi.dsi.fastutil.ints.Int2ByteOpenHashMap;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

/** 섬을 돌아가는 뱃길. 8블록 칸으로 나눈 바다에서 찾는다. */
public final class Route {
    private static final int CELL = 8, REACH = 22, SIDE = REACH * 2 + 1, LIMIT = 1600;

    /** 목표까지의 길목들. 목표에 닿을 수 없으면 가장 가까이 갈 수 있는 곳까지. */
    public static List<Vec3> find(SeaChart chart, Vec3 from, Vec3 to, double radius) {
        Int2ByteOpenHashMap known = new Int2ByteOpenHashMap();
        int gx = Mth.clamp(Mth.floor((to.x - from.x) / CELL + 0.5), -REACH, REACH), gz = Mth.clamp(Mth.floor((to.z - from.z) / CELL + 0.5), -REACH, REACH);
        float[] cost = new float[SIDE * SIDE];
        int[] back = new int[SIDE * SIDE];
        Arrays.fill(cost, Float.MAX_VALUE);
        PriorityQueue<float[]> open = new PriorityQueue<>(Comparator.comparingDouble(node -> node[0]));
        int start = index(0, 0), best = start;
        double nearest = Math.hypot(gx, gz);
        cost[start] = 0;
        back[start] = -1;
        open.add(new float[]{(float) nearest, start});
        for (int n = 0; n < LIMIT && !open.isEmpty(); n++) {
            float[] node = open.poll();
            int at = (int) node[1], x = at % SIDE - REACH, z = at / SIDE - REACH;
            double left = Math.hypot(gx - x, gz - z);
            if (node[0] > cost[at] + left + 0.01) continue;
            if (left < nearest) {
                nearest = left;
                best = at;
            }
            if (left < 0.5) break;
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                int nx = x + dx, nz = z + dz;
                if (dx == 0 && dz == 0 || Math.abs(nx) > REACH || Math.abs(nz) > REACH) continue;
                int next = index(nx, nz);
                byte state = known.get(next);
                if (state == 0) known.put(next, state = chart.open(from.x + nx * CELL, from.z + nz * CELL, radius) ? (byte) 1 : 2);
                if (state == 2) continue;
                float sum = cost[at] + (dx != 0 && dz != 0 ? 1.4143F : 1);
                if (sum >= cost[next]) continue;
                cost[next] = sum;
                back[next] = at;
                open.add(new float[]{(float) (sum + Math.hypot(gx - nx, gz - nz)), next});
            }
        }
        List<Vec3> out = new ArrayList<>();
        for (int at = best; at != start && at >= 0; at = back[at]) out.add(new Vec3(from.x + (at % SIDE - REACH) * CELL, from.y, from.z + (at / SIDE - REACH) * CELL));
        java.util.Collections.reverse(out);
        return out;
    }

    private static int index(int x, int z) {
        return (z + REACH) * SIDE + x + REACH;
    }

    private Route() {
    }
}

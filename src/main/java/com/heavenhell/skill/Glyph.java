package com.heavenhell.skill;

import com.heavenhell.entity.BarrierEntity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * Reconoce el trazo: línea (abierto y recto), o una figura cerrada según cuánto de su rectángulo mínimo llena
 * (triángulo cerca de 0.5, círculo 0.79, cuadrado 1.0).
 */
final class Glyph {

    final int shape;
    /** Lado mayor del trazo, en grados de vista. */
    final float size;
    /** 0 a 1: qué tan bien hecho está. */
    final float precision;

    private Glyph(int shape, float size, float precision) {
        this.shape = shape;
        this.size = size;
        this.precision = Math.max(0.0F, Math.min(1.0F, precision));
    }

    static Glyph read(float[] p) {
        if (p == null || p.length < 8) {
            return null;
        }
        int n = p.length / 2;
        List<double[]> points = new ArrayList<>(n);
        double length = 0.0D;
        for (int i = 0; i < n; i++) {
            points.add(new double[]{p[2 * i], p[2 * i + 1]});
            if (i > 0) {
                length += dist(points.get(i - 1), points.get(i));
            }
        }
        if (length < 8.0D) {
            return null;
        }
        double gap = dist(points.get(0), points.get(n - 1));
        if (gap > 0.3D * length) {
            double straight = gap / length;
            return straight > 0.85D ? new Glyph(BarrierEntity.WALL, (float) gap, (float) ((straight - 0.85D) / 0.14D)) : null;
        }
        List<double[]> hull = hull(points);
        if (hull.size() < 3) {
            return null;
        }
        double area = 0.0D;
        for (int i = 0; i < hull.size(); i++) {
            double[] a = hull.get(i);
            double[] b = hull.get((i + 1) % hull.size());
            area += a[0] * b[1] - b[0] * a[1];
        }
        area = Math.abs(area) / 2.0D;
        double best = Double.MAX_VALUE;
        double side = 0.0D;
        double thin = 0.0D;
        for (int i = 0; i < hull.size(); i++) {
            double[] a = hull.get(i);
            double[] b = hull.get((i + 1) % hull.size());
            double len = dist(a, b);
            if (len < 1.0E-6D) {
                continue;
            }
            double ux = (b[0] - a[0]) / len;
            double uy = (b[1] - a[1]) / len;
            double minU = Double.MAX_VALUE, maxU = -Double.MAX_VALUE, minV = Double.MAX_VALUE, maxV = -Double.MAX_VALUE;
            for (double[] q : hull) {
                double u = q[0] * ux + q[1] * uy;
                double v = -q[0] * uy + q[1] * ux;
                minU = Math.min(minU, u);
                maxU = Math.max(maxU, u);
                minV = Math.min(minV, v);
                maxV = Math.max(maxV, v);
            }
            double rect = (maxU - minU) * (maxV - minV);
            if (rect < best) {
                best = rect;
                side = Math.max(maxU - minU, maxV - minV);
                thin = Math.min(maxU - minU, maxV - minV);
            }
        }
        if (side < 5.0D || thin < side * 0.3D) {
            return null;
        }
        double fill = area / best;
        int shape = fill < 0.64D ? BarrierEntity.PRISM : fill < 0.87D ? BarrierEntity.DOME : BarrierEntity.CAGE;
        double ideal = shape == BarrierEntity.PRISM ? 0.5D : shape == BarrierEntity.DOME ? 0.785D : 1.0D;
        double closing = gap / length;
        return new Glyph(shape, (float) side, (float) (1.0D - Math.abs(fill - ideal) * 3.5D - closing * 0.8D));
    }

    private static double dist(double[] a, double[] b) {
        return Math.hypot(a[0] - b[0], a[1] - b[1]);
    }

    /** Envolvente convexa (cadena monótona). */
    private static List<double[]> hull(List<double[]> points) {
        double[][] s = points.toArray(new double[0][]);
        Arrays.sort(s, Comparator.<double[]>comparingDouble(a -> a[0]).thenComparingDouble(a -> a[1]));
        double[][] h = new double[s.length * 2][];
        int k = 0;
        for (double[] q : s) {
            while (k >= 2 && cross(h[k - 2], h[k - 1], q) <= 0) {
                k--;
            }
            h[k++] = q;
        }
        for (int i = s.length - 2, t = k + 1; i >= 0; i--) {
            while (k >= t && cross(h[k - 2], h[k - 1], s[i]) <= 0) {
                k--;
            }
            h[k++] = s[i];
        }
        return new ArrayList<>(Arrays.asList(h).subList(0, Math.max(0, k - 1)));
    }

    private static double cross(double[] o, double[] a, double[] b) {
        return (a[0] - o[0]) * (b[1] - o[1]) - (a[1] - o[1]) * (b[0] - o[0]);
    }
}

"""Escribe SwordPoses.java a partir de poses.py.   python3 tools/anim/generar.py"""
import os
import poses

PARTS = ['ra', 'la', 'rl', 'll', 'body', 'item', 'head']
OUT = os.path.join(os.path.dirname(__file__), '../../src/main/java/com/heavenhell/client/anim/SwordPoses.java')


def num(v):
    return ('%g' % round(v, 3)) + 'F'


def main():
    blocks = []
    for name, keys in poses.ANIMS.items():
        rows = []
        for tick, curve, pose in keys:
            values = [num(x) for part in PARTS for x in pose[part]] + [num(pose['h'][0])]
            rows.append('                k(%s, Ease.%s, %s)' % (num(tick), EASES[curve], ', '.join(values)))
        blocks.append('        put(SwordAnim.%s,\n%s);' % (name, ',\n'.join(rows)))
    with open(OUT, 'w') as f:
        f.write(TEMPLATE.replace('//DATA', '\n'.join(blocks)))


EASES = {'SOFT': 'INOUTSINE', 'RISE': 'OUTCUBIC', 'SNAP': 'OUTEXPO', 'WIND': 'INCUBIC', 'LINE': 'LINEAR'}

TEMPLATE = '''package com.heavenhell.client.anim;

import com.heavenhell.skill.SwordAnim;
import dev.kosmx.playerAnim.core.data.AnimationFormat;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.core.util.Ease;

import java.util.Map;

/**
 * Cuerpo entero de cada corte en tercera persona. GENERADO por tools/anim/generar.py: las poses se editan en
 * tools/anim/poses.py.
 */
final class SwordPoses {

    /** tick, curva de llegada y 22 valores: brazos, piernas, cuerpo, espada y cabeza (grados) más la altura. */
    private record Key(float tick, Ease ease, float[] v) {
    }

    private static Map<SwordAnim, KeyframeAnimation> target;

    private SwordPoses() {
    }

    static void register(Map<SwordAnim, KeyframeAnimation> poses) {
        target = poses;
//DATA
        target = null;
    }

    private static Key k(float tick, Ease ease, float... v) {
        return new Key(tick, ease, v);
    }

    private static void put(SwordAnim anim, Key... keys) {
        KeyframeAnimation.AnimationBuilder b = new KeyframeAnimation.AnimationBuilder(AnimationFormat.JSON_EMOTECRAFT);
        int end = Math.round(keys[keys.length - 1].tick());
        b.beginTick = 0;
        b.endTick = end;
        b.stopTick = end;
        b.isEasingBefore = true;       // la curva es la de la pose a la que se llega
        KeyframeAnimation.StateCollection[] parts = {b.rightArm, b.leftArm, b.rightLeg, b.leftLeg, b.body, b.rightItem, b.head};
        for (Key key : keys) {
            int tick = Math.round(key.tick());
            for (int i = 0; i < parts.length; i++) {
                KeyframeAnimation.StateCollection part = parts[i];
                part.pitch.setEnabled(true);
                part.yaw.setEnabled(true);
                part.roll.setEnabled(true);
                part.pitch.addKeyFrame(tick, (float) Math.toRadians(key.v()[i * 3]), key.ease());
                part.yaw.addKeyFrame(tick, (float) Math.toRadians(key.v()[i * 3 + 1]), key.ease());
                part.roll.addKeyFrame(tick, (float) Math.toRadians(key.v()[i * 3 + 2]), key.ease());
            }
            b.body.y.setEnabled(true);
            b.body.y.addKeyFrame(tick, key.v()[21], key.ease());
        }
        target.put(anim, b.build());
    }
}
'''

if __name__ == '__main__':
    main()

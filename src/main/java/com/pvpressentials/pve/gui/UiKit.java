package com.pvpressentials.pve.gui;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

public final class UiKit {
    public static final int ACCENT = 0xFF00E676;
    public static final int ACCENT_ALT = 0xFF00B8D9;
    public static final int BG_TOP = 0xFF0B0E16;
    public static final int BG_BOTTOM = 0xFF141A2E;
    public static final int PANEL = 0xED12192C;
    public static final int PANEL_BORDER = 0xFF2A3350;
    public static final int CARD = 0x103A465F;
    public static final int CARD_HOVER = 0x245A6B8C;
    public static final int TEXT = 0xFFF2F4F8;
    public static final int TEXT_DIM = 0xFF8B93A7;
    public static final int PILL_OFF = 0xFF232A3D;
    public static final int PILL_ON = 0xFF0E3D2E;
    public static final int TRACK = 0xFF2E3852;
    public static final int GREEN = 0xFF55FF55;
    public static final int YELLOW = 0xFFFFFF55;
    public static final int RED = 0xFFFF5555;

    public static final int[] PALETTE = {
            0xFFFFFFFF, 0xFFE0E0E0, 0xFF40C4FF, 0xFF40FF81,
            0xFFFFA040, 0xFFB388FF, 0xFFFFE57F, 0xFFFF4050,
            0xFF00E676, 0xFF00B8D9, 0xFFFF8A65, 0xFF69F0AE
    };

    private UiKit() {
    }

    public static int hsla(float hueDeg, float sat, float light, int alpha) {
        float h = ((hueDeg % 360f) + 360f) % 360f / 360f;
        float r;
        float g;
        float b;
        if (sat <= 0f) {
            r = g = b = light;
        } else {
            float q = light < 0.5f ? light * (1f + sat) : light + sat - light * sat;
            float p = 2f * light - q;
            r = hueToRgb(p, q, h + 1f / 3f);
            g = hueToRgb(p, q, h);
            b = hueToRgb(p, q, h - 1f / 3f);
        }
        return (alpha << 24) | ((int) (r * 255) << 16) | ((int) (g * 255) << 8) | (int) (b * 255);
    }

    private static float hueToRgb(float p, float q, float t) {
        if (t < 0f) {
            t += 1f;
        }
        if (t > 1f) {
            t -= 1f;
        }
        if (t < 1f / 6f) {
            return p + (q - p) * 6f * t;
        }
        if (t < 1f / 2f) {
            return q;
        }
        if (t < 2f / 3f) {
            return p + (q - p) * (2f / 3f - t) * 6f;
        }
        return p;
    }

    public static void roundedRect(DrawContext context, int x, int y, int w, int h, int radius, int color) {
        int r = Math.min(radius, Math.min(w, h) / 2);
        context.fill(x + r, y, x + w - r, y + h, color);
        context.fill(x, y + r, x + r, y + h - r, color);
        context.fill(x + w - r, y + r, x + w, y + h - r, color);
        for (int dy = 0; dy < r; dy++) {
            int inset = r - 1 - dy;
            context.fill(x + inset, y + dy, x + w - inset, y + dy + 1, color);
            context.fill(x + inset, y + h - dy - 1, x + w - inset, y + h - dy, color);
        }
    }

    public static int alpha(int color, int a) {
        return ((a & 0xFF) << 24) | (color & 0xFFFFFF);
    }

    public static void pill(DrawContext context, int x, int y, int w, int h, boolean on, int accent) {
        roundedRect(context, x, y, w, h, Math.min(7, h / 2), on ? PILL_ON : PILL_OFF);
        int k = h - 4;
        int ky = y + (h - k) / 2;
        if (on) {
            context.fill(x + w - k - 2, ky, x + w - 2, ky + k, accent);
        } else {
            context.fill(x + 2, ky, x + 2 + k, ky + k, TEXT_DIM);
        }
    }

    public static void vGradient(DrawContext context, int x, int y, int w, int h, int from, int to) {
        int seg = Math.max(1, Math.min(32, h));
        for (int i = 0; i < seg; i++) {
            float t = (float) i / seg;
            float t2 = (float) (i + 1) / seg;
            context.fill(x, y + (i * h) / seg, x + w, y + ((i + 1) * h) / seg, lerpColor(from, to, (t + t2) / 2f));
        }
    }

    public static void circleFill(DrawContext context, int cx, int cy, int r, int color) {
        for (int dy = -r; dy <= r; dy++) {
            int w = (int) Math.round(Math.sqrt(r * r - dy * dy));
            context.fill(cx - w, cy + dy, cx + w + 1, cy + dy + 1, color);
        }
    }

    public static void circleRing(DrawContext context, int cx, int cy, int r, int thickness, int color) {
        for (int dy = -r; dy <= r; dy++) {
            int w = (int) Math.round(Math.sqrt(r * r - dy * dy));
            int inner = (int) Math.round(Math.sqrt(Math.max(0, (r - thickness) * (r - thickness) - dy * dy)));
            context.fill(cx - w, cy + dy, cx - inner, cy + dy + 1, color);
            context.fill(cx + inner, cy + dy, cx + w + 1, cy + dy + 1, color);
        }
    }

    public static void hGradient(DrawContext context, int x, int y, int w, int h, int from, int to) {
        int seg = Math.max(1, Math.min(16, w));
        for (int i = 0; i < seg; i++) {
            float t = (float) i / seg;
            float t2 = (float) (i + 1) / seg;
            context.fill(x + (i * w) / seg, y, x + ((i + 1) * w) / seg, y + h, lerpColor(from, to, (t + t2) / 2f));
        }
    }

    public static int lerpColor(int a, int b, float t) {
        int ar = (a >> 16) & 0xFF;
        int ag = (a >> 8) & 0xFF;
        int ab = a & 0xFF;
        int br = (b >> 16) & 0xFF;
        int bg = (b >> 8) & 0xFF;
        int bb = b & 0xFF;
        int alpha = ((a >> 24) & 0xFF) + Math.round((((b >> 24) & 0xFF) - ((a >> 24) & 0xFF)) * t);
        return (alpha << 24) | (Math.round(ar + (br - ar) * t) << 16) | (Math.round(ag + (bg - ag) * t) << 8) | Math.round(ab + (bb - ab) * t);
    }

    public static void glowRect(DrawContext context, int x, int y, int w, int h, int radius, int color, float strength) {
        int a = (color >> 24) & 0xFF;
        int halo = Math.round(a * strength * 0.4f);
        if (halo > 0) {
            roundedRect(context, x - 3, y - 3, w + 6, h + 6, radius + 2, alpha(color, halo));
            roundedRect(context, x - 1, y - 1, w + 2, h + 2, radius + 1, alpha(color, Math.round(a * strength * 0.7f)));
        }
        roundedRect(context, x, y, w, h, radius, color);
    }

    public static void bgParticles(DrawContext context, float time, int w, int h) {
        int count = 26;
        for (int i = 0; i < count; i++) {
            double seedX = i * 12.9898;
            double seedY = i * 78.233;
            double x = ((Math.sin(seedX) * 43758.5453) % 1.0 + 1.0) % 1.0 * w;
            double drift = ((Math.sin(seedY) * 12543.21) % 1.0 + 1.0) % 1.0 * 200;
            double y = ((((Math.sin(seedX + seedY) * 21312.7) % 1.0 + 1.0) % 1.0) * h + time * 8 + drift) % h;
            double tw = 0.5 + 0.5 * Math.sin(time * 1.7 + i * 1.3);
            int alpha = (int) (18 + 46 * tw);
            int r = 1 + (i % 3);
            int color = hsla((float) (i * 23.0), 0.65f, 0.66f, Math.min(255, alpha));
            context.fill((int) x, (int) y, (int) x + r, (int) y + r, color);
        }
    }

    public static void shimmerText(TextRenderer tr, DrawContext context, String text, int x, int y, float hue, float time) {
        int cx = x;
        for (int i = 0; i < text.length(); i++) {
            String ch = text.substring(i, i + 1);
            if (ch.equals(" ")) {
                cx += tr.getWidth(ch);
                continue;
            }
            int color = hsla(hue + i * 13f + time * 70f, 0.8f, 0.62f, 255);
            context.drawText(tr, Text.literal(ch), cx, y, color, true);
            cx += tr.getWidth(ch);
        }
    }
}

package com.makmirza.car;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.graphics.Typeface;
import android.view.View;

import java.util.Calendar;

/**
 * Luxury Swiss-style analogue watch dial for the idle screensaver.
 */
public class SwissWatchView extends View {
    private int accentColor = 0xFFD93829;
    private float cx, cy, r;

    private final Paint bezelOuterPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bezelInnerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dialPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tickPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint batonLightPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint batonDarkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint lumePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint brandPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint subBrandPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dateBoxBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dateBoxBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dateTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint secondPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint capPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint crystalPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Path hourLeft = new Path();
    private final Path hourRight = new Path();
    private final Path minLeft = new Path();
    private final Path minRight = new Path();
    private final RectF dateRect = new RectF();
    private final RectF crystalRect = new RectF();

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            invalidate();
            postDelayed(this, 80); // smooth mechanical sweep
        }
    };

    public SwissWatchView(Context context) {
        super(context);
        init();
    }

    private void init() {
        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setColor(0x38D4AF37);

        tickPaint.setStyle(Paint.Style.STROKE);
        tickPaint.setStrokeCap(Paint.Cap.ROUND);

        batonLightPaint.setStyle(Paint.Style.FILL);
        batonLightPaint.setColor(0xFFF3F5F8);

        batonDarkPaint.setStyle(Paint.Style.FILL);
        batonDarkPaint.setColor(0xFF8A94A3);

        lumePaint.setStyle(Paint.Style.STROKE);
        lumePaint.setStrokeCap(Paint.Cap.ROUND);
        lumePaint.setColor(0xFFE6FFF5);

        brandPaint.setColor(0xFFDCE2EA);
        brandPaint.setTextAlign(Paint.Align.CENTER);
        brandPaint.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD));

        subBrandPaint.setColor(0xFFC9A86A); // subtle champagne gold
        subBrandPaint.setTextAlign(Paint.Align.CENTER);
        subBrandPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));

        dateBoxBgPaint.setStyle(Paint.Style.FILL);
        dateBoxBgPaint.setColor(0xFF050608);

        dateBoxBorderPaint.setStyle(Paint.Style.STROKE);
        dateBoxBorderPaint.setColor(0xFFB4BCC8);

        dateTextPaint.setColor(0xFFF8FAFC);
        dateTextPaint.setTextAlign(Paint.Align.CENTER);
        dateTextPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));

        shadowPaint.setStyle(Paint.Style.FILL);
        shadowPaint.setColor(0x66000000);

        secondPaint.setStyle(Paint.Style.STROKE);
        secondPaint.setStrokeCap(Paint.Cap.ROUND);
        secondPaint.setColor(accentColor);

        capPaint.setStyle(Paint.Style.FILL);

        crystalPaint.setStyle(Paint.Style.FILL);
    }

    public void setAccentColor(int color) {
        this.accentColor = (color == 0) ? 0xFFD93829 : color;
        secondPaint.setColor(this.accentColor);
        invalidate();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        removeCallbacks(ticker);
        post(ticker);
    }

    @Override
    protected void onDetachedFromWindow() {
        removeCallbacks(ticker);
        super.onDetachedFromWindow();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        cx = w * 0.5f;
        cy = h * 0.5f;
        r = Math.min(w, h) * 0.47f;
        if (r <= 0) return;

        // Brushed metallic steel outer bezel
        bezelOuterPaint.setStyle(Paint.Style.FILL);
        bezelOuterPaint.setShader(new SweepGradient(cx, cy,
                new int[]{0xFF3A404A, 0xFFE5EAF2, 0xFF66707E, 0xFF1D2128, 0xFFD0D7E2, 0xFF3A404A},
                new float[]{0f, 0.18f, 0.40f, 0.62f, 0.84f, 1f}));

        // Chamfered inner rehaut
        bezelInnerPaint.setStyle(Paint.Style.FILL);
        bezelInnerPaint.setShader(new LinearGradient(cx - r, cy - r, cx + r, cy + r,
                0xFF0A0C10, 0xFF48505C, Shader.TileMode.CLAMP));

        // Obsidian sunburst dial
        dialPaint.setStyle(Paint.Style.FILL);
        dialPaint.setShader(new RadialGradient(cx, cy - r * 0.12f, r * 0.95f,
                new int[]{0xFF202630, 0xFF101319, 0xFF06070A},
                new float[]{0f, 0.58f, 1f}, Shader.TileMode.CLAMP));

        // Subtle sapphire glass sheen
        crystalPaint.setShader(new LinearGradient(cx - r * 0.7f, cy - r * 0.85f, cx + r * 0.25f, cy + r * 0.15f,
                0x1AFFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
        crystalRect.set(cx - r * 0.88f, cy - r * 0.88f, cx + r * 0.88f, cy + r * 0.88f);

        ringPaint.setStrokeWidth(Math.max(1f, r * 0.008f));
        dateBoxBorderPaint.setStrokeWidth(Math.max(1.2f, r * 0.011f));

        brandPaint.setTextSize(r * 0.095f);
        subBrandPaint.setTextSize(r * 0.062f);
        dateTextPaint.setTextSize(r * 0.125f);

        float dw = r * 0.23f;
        float dh = r * 0.175f;
        float dx = cx + r * 0.56f;
        dateRect.set(dx - dw * 0.5f, cy - dh * 0.5f, dx + dw * 0.5f, cy + dh * 0.5f);

        // Pre-build faceted Dauphine hour hand
        float hLen = r * 0.53f;
        float hTail = r * 0.13f;
        float hW = r * 0.056f;
        hourLeft.reset();
        hourLeft.moveTo(cx, cy + hTail);
        hourLeft.lineTo(cx - hW, cy);
        hourLeft.lineTo(cx, cy - hLen);
        hourLeft.close();

        hourRight.reset();
        hourRight.moveTo(cx, cy + hTail);
        hourRight.lineTo(cx + hW, cy);
        hourRight.lineTo(cx, cy - hLen);
        hourRight.close();

        // Pre-build faceted Dauphine minute hand
        float mLen = r * 0.77f;
        float mTail = r * 0.16f;
        float mW = r * 0.042f;
        minLeft.reset();
        minLeft.moveTo(cx, cy + mTail);
        minLeft.lineTo(cx - mW, cy);
        minLeft.lineTo(cx, cy - mLen);
        minLeft.close();

        minRight.reset();
        minRight.moveTo(cx, cy + mTail);
        minRight.lineTo(cx + mW, cy);
        minRight.lineTo(cx, cy - mLen);
        minRight.close();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (r <= 0) return;

        // 1. Metallic case bezel & obsidian dial
        canvas.drawCircle(cx, cy, r, bezelOuterPaint);
        canvas.drawCircle(cx, cy, r * 0.935f, bezelInnerPaint);
        canvas.drawCircle(cx, cy, r * 0.905f, dialPaint);

        // Subtle gold/champagne chapter ring
        canvas.drawCircle(cx, cy, r * 0.855f, ringPaint);
        canvas.drawCircle(cx, cy, r * 0.64f, ringPaint);

        // 2. 60-minute precision track
        for (int i = 0; i < 60; i++) {
            double ang = Math.toRadians(i * 6.0 - 90.0);
            boolean major = (i % 5 == 0);
            float outer = r * 0.888f;
            float inner = major ? r * 0.835f : r * 0.856f;
            tickPaint.setStrokeWidth(major ? Math.max(1.5f, r * 0.014f) : Math.max(1f, r * 0.008f));
            tickPaint.setColor(major ? 0xFFE2E8F0 : 0x7794A3B8);
            float cos = (float) Math.cos(ang);
            float sin = (float) Math.sin(ang);
            canvas.drawLine(cx + inner * cos, cy + inner * sin, cx + outer * cos, cy + outer * sin, tickPaint);
        }

        // 3. Faceted applied metallic hour batons (skip 3 o'clock for date window)
        for (int i = 0; i < 12; i++) {
            if (i == 3) continue;
            canvas.save();
            canvas.rotate(i * 30f, cx, cy);
            if (i == 0) {
                // Signature double baton at 12 o'clock
                drawBaton(canvas, cx - r * 0.036f, cy - r * 0.815f, r * 0.025f, r * 0.165f, true);
                drawBaton(canvas, cx + r * 0.036f, cy - r * 0.815f, r * 0.025f, r * 0.165f, true);
            } else if (i == 6 || i == 9) {
                drawBaton(canvas, cx, cy - r * 0.815f, r * 0.034f, r * 0.155f, true);
            } else {
                drawBaton(canvas, cx, cy - r * 0.815f, r * 0.024f, r * 0.130f, false);
            }
            canvas.restore();
        }

        // 4. Dial signature (minimalist luxury Swiss typography)
        // Small champagne diamond emblem below 12
        Path crest = new Path();
        float emY = cy - r * 0.45f;
        float emS = r * 0.034f;
        crest.moveTo(cx, emY - emS);
        crest.lineTo(cx + emS * 0.8f, emY);
        crest.lineTo(cx, emY + emS);
        crest.lineTo(cx - emS * 0.8f, emY);
        crest.close();
        Paint crestP = new Paint(Paint.ANTI_ALIAS_FLAG);
        crestP.setColor(0xFFC9A86A);
        canvas.drawPath(crest, crestP);

        canvas.drawText("MAKMIRZA", cx, cy - r * 0.30f, brandPaint);
        canvas.drawText("CHRONOMETER", cx, cy + r * 0.37f, subBrandPaint);
        subBrandPaint.setAlpha(175);
        canvas.drawText("AUTOMATIC", cx, cy + r * 0.46f, subBrandPaint);
        subBrandPaint.setAlpha(255);

        // 5. Recessed Date Window at 3 o'clock
        Calendar cal = Calendar.getInstance();
        int dayOfMonth = cal.get(Calendar.DAY_OF_MONTH);
        float cr = r * 0.022f;
        canvas.drawRoundRect(dateRect, cr, cr, dateBoxBgPaint);
        canvas.drawRoundRect(dateRect, cr, cr, dateBoxBorderPaint);
        Paint.FontMetrics fm = dateTextPaint.getFontMetrics();
        float textY = dateRect.centerY() - (fm.ascent + fm.descent) * 0.5f;
        canvas.drawText(String.valueOf(dayOfMonth), dateRect.centerX(), textY, dateTextPaint);

        // 6. Compute precise time angles
        int hour = cal.get(Calendar.HOUR);
        int minute = cal.get(Calendar.MINUTE);
        int second = cal.get(Calendar.SECOND);
        int millis = cal.get(Calendar.MILLISECOND);

        float secExact = second + millis / 1000f;
        float minExact = minute + secExact / 60f;
        float hourExact = hour + minExact / 60f;

        float hourAngle = hourExact * 30f;
        float minAngle = minExact * 6f;
        float secAngle = secExact * 6f;

        // 7. Draw Hour Hand (with subtle shadow + 3D facets + lume)
        drawDauphineHand(canvas, hourAngle, hourLeft, hourRight, r * 0.44f, r * 0.018f);

        // 8. Draw Minute Hand
        drawDauphineHand(canvas, minAngle, minLeft, minRight, r * 0.66f, r * 0.014f);

        // 9. Draw Sweeping Second Hand
        canvas.save();
        canvas.rotate(secAngle, cx, cy);
        secondPaint.setStrokeWidth(Math.max(1.6f, r * 0.013f));
        canvas.drawLine(cx, cy + r * 0.22f, cx, cy - r * 0.83f, secondPaint);
        // Counterweight circle on tail
        Paint tailDot = new Paint(Paint.ANTI_ALIAS_FLAG);
        tailDot.setColor(accentColor);
        canvas.drawCircle(cx, cy + r * 0.16f, r * 0.026f, tailDot);
        canvas.restore();

        // 10. Center Pinion Cap
        capPaint.setColor(0xFFE5EAF2);
        canvas.drawCircle(cx, cy, r * 0.044f, capPaint);
        capPaint.setColor(accentColor);
        canvas.drawCircle(cx, cy, r * 0.024f, capPaint);
        capPaint.setColor(0xFF0A0C10);
        canvas.drawCircle(cx, cy, r * 0.010f, capPaint);

        // 11. Subtle anti-reflective sapphire arc
        canvas.drawArc(crystalRect, 200f, 115f, true, crystalPaint);
    }

    private void drawBaton(Canvas canvas, float x, float topY, float halfW, float length, boolean withLume) {
        // Left bright metallic facet
        canvas.drawRect(x - halfW, topY, x, topY + length, batonLightPaint);
        // Right shaded metallic facet
        canvas.drawRect(x, topY, x + halfW, topY + length, batonDarkPaint);
        if (withLume) {
            lumePaint.setStrokeWidth(Math.max(1.5f, halfW * 0.55f));
            canvas.drawLine(x, topY + length * 0.18f, x, topY + length * 0.82f, lumePaint);
        }
    }

    private void drawDauphineHand(Canvas canvas, float angle, Path left, Path right, float lumeEnd, float lumeWidth) {
        // Subtle offset drop shadow
        canvas.save();
        canvas.translate(r * 0.014f, r * 0.020f);
        canvas.rotate(angle, cx, cy);
        canvas.drawPath(left, shadowPaint);
        canvas.drawPath(right, shadowPaint);
        canvas.restore();

        // Faceted metallic hand + Super-LumiNova core
        canvas.save();
        canvas.rotate(angle, cx, cy);
        canvas.drawPath(left, batonLightPaint);
        canvas.drawPath(right, batonDarkPaint);
        lumePaint.setStrokeWidth(Math.max(1.5f, lumeWidth));
        canvas.drawLine(cx, cy - r * 0.11f, cx, cy - lumeEnd, lumePaint);
        canvas.restore();
    }
}

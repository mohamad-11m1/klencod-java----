dding(0, 0, 0, 0);
            sizeBtn.setOnClickListener(v -> selectSize(index));

            LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(0, dp(42), 1f);
            sp.setMargins(dp(4), 0, dp(4), 0);
            sizeRow.addView(sizeBtn, sp);
            sizeButtons.add(sizeBtn);
        }

        // --- صف الحفظ ---
        Button saveBtn = new Button(this);
        saveBtn.setText("💾 حفظ الصورة");
        saveBtn.setTextSize(14);
        saveBtn.setAllCaps(false);
        saveBtn.setTextColor(Color.WHITE);
        saveBtn.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        GradientDrawable saveBg = new GradientDrawable();
        saveBg.setColor(0xFF238636);
        saveBg.setCornerRadius(dp(12));
        saveBg.setStroke(dp(1), 0xFF56D364);
        saveBtn.setBackground(saveBg);
        saveBtn.setElevation(dp(2));
        saveBtn.setOnClickListener(v -> saveImage());

        LinearLayout.LayoutParams saveParams = new LinearLayout.LayoutParams(-1, dp(50));
        saveParams.topMargin = dp(14);
        controls.addView(saveBtn, saveParams);

        root.addView(controls, new LinearLayout.LayoutParams(-1, -2));

        setContentView(root);

        // الاختيارات الافتراضية
        selectColor(currentColorIndex);
        selectSize(currentSizeIndex);
    }

    // ============================================================
    // دوال مساعدة للواجهة
    // ============================================================
    private Button makeTopButton(String text) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setTextSize(12);
        btn.setAllCaps(false);
        btn.setTextColor(COLOR_TEXT);
        btn.setPadding(dp(12), 0, dp(12), 0);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(COLOR_SURFACE_ALT);
        bg.setCornerRadius(dp(10));
        bg.setStroke(dp(1), COLOR_BORDER);
        btn.setBackground(bg);
        return btn;
    }

    private GradientDrawable makeCircleDrawable(int color) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(color);
        d.setStroke(dp(2), COLOR_BORDER);
        return d;
    }

    private GradientDrawable makeSelectedCircleDrawable(int color) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(color);
        d.setStroke(dp(3), COLOR_PRIMARY_LIGHT);
        return d;
    }

    private GradientDrawable makeSizeButtonDrawable(boolean selected) {
        GradientDrawable d = new GradientDrawable();
        d.setCornerRadius(dp(10));
        d.setColor(selected ? COLOR_PRIMARY : COLOR_SURFACE_ALT);
        d.setStroke(dp(1), selected ? COLOR_PRIMARY_LIGHT : COLOR_BORDER);
        return d;
    }

    private void selectColor(int index) {
        currentColorIndex = index;
        drawingView.setColor(PALETTE[index]);

        for (int i = 0; i < colorButtons.size(); i++) {
            Button b = colorButtons.get(i);
            if (i == index) {
                b.setBackground(makeSelectedCircleDrawable(PALETTE[i]));
            } else {
                b.setBackground(makeCircleDrawable(PALETTE[i]));
            }
        }
    }

    private void selectSize(int index) {
        currentSizeIndex = index;
        drawingView.setStrokeWidth(BRUSH_SIZES[index]);

        for (int i = 0; i < sizeButtons.size(); i++) {
            Button b = sizeButtons.get(i);
            b.setBackground(makeSizeButtonDrawable(i == index));
            b.setTextColor(i == index ? Color.WHITE : COLOR_TEXT);
        }
    }

    // ============================================================
    // حفظ الصورة
    // ============================================================
    private void saveImage() {
        try {
            Bitmap bitmap = drawingView.exportBitmap();
            if (bitmap == null) {
                Toast.makeText(this, "لا يوجد شيء لحفظه", Toast.LENGTH_SHORT).show();
                return;
            }

            String timestamp = new SimpleDateFormat(
                    "yyyyMMdd_HHmmss", Locale.US).format(new Date());
            String fileName = "drawing_" + timestamp + ".png";

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContentValues values = new ContentValues();
                values.put(MediaStore.Images.Media.DISPLAY_NAME, fileName);
                values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
                values.put(MediaStore.Images.Media.RELATIVE_PATH,
                        Environment.DIRECTORY_PICTURES + "/KlencodDrawings");

                Uri uri = getContentResolver().insert(
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);

                if (uri == null) {
                    Toast.makeText(this, "تعذر إنشاء ملف", Toast.LENGTH_SHORT).show();
                    return;
                }

                OutputStream out = getContentResolver().openOutputStream(uri);
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
                if (out != null) out.close();
                bitmap.recycle();

                Toast.makeText(this,
                        "✅ تم حفظ الصورة في:\nPictures/KlencodDrawings/" + fileName,
                        Toast.LENGTH_LONG).show();
            } else {
                Toast.makeText(this,
                        "يحتاج Android 10+ للحفظ",
                        Toast.LENGTH_LONG).show();
            }
        } catch (Exception e) {
            Toast.makeText(this, "خطأ: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void confirmClear() {
        new AlertDialog.Builder(this)
                .setTitle("مسح اللوحة")
                .setMessage("هل أنت متأكد من مسح كل الرسم؟")
                .setPositiveButton("مسح", (d, w) -> drawingView.clear())
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // ============================================================
    // DrawingView — Canvas مخصص
    // ============================================================
    private static class DrawingView extends View {

        private final ArrayList<Stroke> strokes = new ArrayList<>();
        private Stroke currentStroke;

        private int currentColor = Color.RED;
        private float currentStrokeWidth = 10f;

        public DrawingView(Activity context) {
            super(context);
            setFocusable(true);
            setBackgroundColor(Color.WHITE);
        }

        public void setColor(int color) {
            this.currentColor = color;
        }

        public void setStrokeWidth(float width) {
            this.currentStrokeWidth = width;
        }

        public void clear() {
            strokes.clear();
            currentStroke = null;
            invalidate();
        }

        public void undo() {
            if (strokes.isEmpty()) return;
            strokes.remove(strokes.size() - 1);
            invalidate();
        }

        public Bitmap exportBitmap() {
            if (getWidth() <= 0 || getHeight() <= 0) return null;
            Bitmap bmp = Bitmap.createBitmap(
                    getWidth(), getHeight(), Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bmp);
            canvas.drawColor(Color.WHITE);

            for (Stroke stroke : strokes) {
                stroke.draw(canvas);
            }
            if (currentStroke != null) {
                currentStroke.draw(canvas);
            }
            return bmp;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);

            for (Stroke stroke : strokes) {
                stroke.draw(canvas);
            }

            if (currentStroke != null) {
                currentStroke.draw(canvas);
            }
        }

        @Override
        publipackage com.ahmed.app;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

public class MainActivity extends Activity {

    private WebView webView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        webView = new WebView(this);
        setContentView(webView);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(true);

        webView.setWebViewClient(new WebViewClient());
        webView.setWebChromeClient(new WebChromeClient());

        webView.loadUrl("file:///android_asset/index.html");
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }
}
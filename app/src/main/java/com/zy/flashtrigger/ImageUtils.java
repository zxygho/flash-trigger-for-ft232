package com.zy.flashtrigger;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

/** 按钮图片：相册选图拷贝到私有目录，解码为中心正方形并裁成圆形。 */
public final class ImageUtils {

    private ImageUtils() {}

    /** 把相册 Uri 拷贝到私有目录 files/button_images/<btn>.jpg，返回路径；失败返回空串。 */
    public static String saveImageFromUri(Context ctx, Uri uri, String btn) {
        File dir = new File(ctx.getFilesDir(), "button_images");
        if (!dir.exists()) dir.mkdirs();
        File out = new File(dir, btn + ".jpg");
        try (InputStream in = ctx.getContentResolver().openInputStream(uri);
             FileOutputStream fos = new FileOutputStream(out)) {
            if (in == null) return "";
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) fos.write(buf, 0, n);
            return out.getAbsolutePath();
        } catch (IOException e) {
            return "";
        }
    }

    /** 读取图片并裁成圆形 Bitmap；文件不存在或解码失败返回 null。 */
    public static Bitmap decodeCircular(String path) {
        if (path == null || path.isEmpty()) return null;
        Bitmap src = BitmapFactory.decodeFile(path);
        if (src == null) return null;
        int side = Math.min(src.getWidth(), src.getHeight());
        int x = (src.getWidth() - side) / 2;
        int y = (src.getHeight() - side) / 2;
        Bitmap square = Bitmap.createBitmap(src, x, y, side, side);
        Bitmap out = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        Path clip = new Path();
        clip.addCircle(side / 2f, side / 2f, side / 2f, Path.Direction.CW);
        canvas.clipPath(clip);
        canvas.drawBitmap(square, 0, 0, paint);
        return out;
    }
}

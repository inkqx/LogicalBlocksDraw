package com.lxy.logicalblockdrawing;

import android.app.Activity;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;

/**
 * 界面公共处理。
 */
final class Ui {

    private Ui() {
    }

    /**
     * 背景图在不同分辨率下会被拉伸，默认的双线性过滤会让像素块边缘发虚。
     * 关闭过滤后按最近邻绘制，像素边缘保持锐利。
     */
    static void sharpenBackground(Activity activity) {
        ViewGroup content = (ViewGroup) activity.findViewById(android.R.id.content);
        if (content == null || content.getChildCount() == 0) {
            return;
        }
        View root = content.getChildAt(0);
        Drawable background = root.getBackground();
        if (!(background instanceof BitmapDrawable)) {
            return;
        }
        BitmapDrawable bitmapDrawable = (BitmapDrawable) background.mutate();
        bitmapDrawable.setFilterBitmap(false);
        bitmapDrawable.setDither(false);
        root.invalidate();
    }
}

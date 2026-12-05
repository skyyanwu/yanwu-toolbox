/*
 * 作者：sky言午
 */

package com.example.networktoggler;

import android.content.Context;
import android.content.Intent;
import android.view.View;

/**
 * 主界面「手势自定义」区块入口按钮的点击监听器。
 */
public class OpenGestureSettingsListener implements View.OnClickListener {

    public OpenGestureSettingsListener() {
    }

    @Override
    public void onClick(View v) {
        try {
            Context c = v.getContext();
            Intent i = new Intent(c, GestureSettingsActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
        } catch (Exception ignored) {
        }
    }
}

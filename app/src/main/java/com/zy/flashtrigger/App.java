package com.zy.flashtrigger;

import android.app.Application;
import android.content.Context;

/** 应用入口：在最早期就应用持久化的语言设置。 */
public class App extends Application {

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(LocaleHelper.wrap(base));
    }
}

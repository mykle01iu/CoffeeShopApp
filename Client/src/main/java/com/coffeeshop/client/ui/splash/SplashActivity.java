package com.coffeeshop.client.ui.splash;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;
import com.coffeeshop.client.BuildConfig;
import com.coffeeshop.client.R;
import com.coffeeshop.client.catalog.data.CatalogStore;
import com.coffeeshop.client.data.session.SessionManager;
import com.coffeeshop.client.ui.auth.EmailLoginActivity;
import com.coffeeshop.client.ui.auth.OnboardingActivity;
import com.coffeeshop.client.ui.common.FontUtils;
import com.coffeeshop.client.ui.home.HomeActivity;

public class SplashActivity extends Activity {
    public static final String EXTRA_DEBUG_SHOW_ONBOARDING = "debug_show_onboarding";
    private final Handler handler=new Handler(Looper.getMainLooper());
    @Override protected void onCreate(Bundle state){super.onCreate(state);setContentView(R.layout.activity_splash);getWindow().setStatusBarColor(android.graphics.Color.TRANSPARENT);getWindow().setNavigationBarColor(android.graphics.Color.TRANSPARENT);getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);FontUtils.applyInter(findViewById(android.R.id.content));((TextView)findViewById(R.id.splashBrandName)).setTypeface(FontUtils.italianno(this));((TextView)findViewById(R.id.splashTagline)).setTypeface(FontUtils.beVietnamPro(this,500));if(!CatalogStore.isLoaded())CatalogStore.load(this,null);handler.postDelayed(()->{if(isFinishing()||isDestroyed())return;boolean debugOnboarding=BuildConfig.DEBUG&&getIntent().getBooleanExtra(EXTRA_DEBUG_SHOW_ONBOARDING,false);boolean seen=getSharedPreferences("moc_mien_onboarding",MODE_PRIVATE).getBoolean("seen",false);Class<?> next=debugOnboarding?OnboardingActivity.class:(SessionManager.isLoggedIn(this)?HomeActivity.class:(seen?EmailLoginActivity.class:OnboardingActivity.class));startActivity(new Intent(this,next));finish();},1500L);}
    @Override protected void onDestroy(){handler.removeCallbacksAndMessages(null);super.onDestroy();}
}

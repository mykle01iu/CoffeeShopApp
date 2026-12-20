package com.coffeeshop.client.ui.auth;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import com.coffeeshop.client.ui.common.AuthExpiredHelper;

/** Compatibility entry point retained for legacy callers and result based reauthentication. */
public class LoginActivity extends Activity {
    public static final String EXTRA_RETURN_AFTER_LOGIN = "RETURN_AFTER_LOGIN";
    private static final int REQUEST_EMAIL_FLOW = 704;
    @Override protected void onCreate(Bundle state){super.onCreate(state);Intent next=new Intent(this,EmailLoginActivity.class);String email=getIntent().getStringExtra(LocalAuthRepository.EXTRA_IDENTIFIER);if(email!=null)next.putExtra(LocalAuthRepository.EXTRA_IDENTIFIER,email);if(getIntent().getBooleanExtra(EXTRA_RETURN_AFTER_LOGIN,false))next.putExtra(EXTRA_RETURN_AFTER_LOGIN,true);startActivityForResult(next,REQUEST_EMAIL_FLOW);}
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==REQUEST_EMAIL_FLOW){if(result==RESULT_OK)setResult(RESULT_OK);finish();}}
    @Override protected void onDestroy(){if(isFinishing())AuthExpiredHelper.onLoginFinished();super.onDestroy();}
}

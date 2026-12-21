package com.coffeeshop.client.ui.auth;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;
import com.coffeeshop.client.R;
import com.coffeeshop.client.data.AuthRepository;
import com.coffeeshop.client.ui.common.FontUtils;
import com.coffeeshop.client.ui.common.SystemInsets;
import com.coffeeshop.client.ui.common.UiGuard;
import com.coffeeshop.client.ui.home.HomeActivity;

public class PasswordActivity extends Activity {
    private static final int REQUEST_REGISTER = 711;
    private boolean inFlight;
    @Override protected void onCreate(Bundle state){super.onCreate(state);setContentView(R.layout.activity_password);getWindow().setStatusBarColor(android.graphics.Color.TRANSPARENT);getWindow().setNavigationBarColor(android.graphics.Color.TRANSPARENT);getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);SystemInsets.applyTopMargin(findViewById(R.id.passwordBackButton));SystemInsets.applyBottomImeMargin(findViewById(R.id.passwordFormContainer));FontUtils.applyInter(findViewById(android.R.id.content));((TextView)findViewById(R.id.passwordTag)).setTypeface(FontUtils.beVietnamPro(this,700));((TextView)findViewById(R.id.passwordTitle)).setTypeface(FontUtils.beVietnamPro(this,700));((TextView)findViewById(R.id.passwordResetAction)).setTypeface(FontUtils.beVietnamPro(this,600));((TextView)findViewById(R.id.passwordConfirmButton)).setTypeface(FontUtils.beVietnamPro(this,700));String email=getIntent().getStringExtra(LocalAuthRepository.EXTRA_IDENTIFIER);if(!AuthValidation.isValidIdentifier(email)){startActivity(new Intent(this,EmailLoginActivity.class));finish();return;}String backendEmail=AuthValidation.normalizeIdentifier(email);EditText password=findViewById(R.id.passwordInput);TextView error=findViewById(R.id.passwordError);View confirm=findViewById(R.id.passwordConfirmButton);ImageButton eye=findViewById(R.id.passwordVisibilityButton);findViewById(R.id.passwordBackButton).setOnClickListener(v->finish());findViewById(R.id.passwordResetAction).setOnClickListener(v->Toast.makeText(this,R.string.password_reset_unavailable,Toast.LENGTH_SHORT).show());eye.setOnClickListener(v->{int cursor=password.getSelectionStart();boolean showing=password.getTransformationMethod() instanceof HideReturnsTransformationMethod;if(showing){password.setTransformationMethod(PasswordTransformationMethod.getInstance());eye.setImageResource(R.drawable.ic_visibility);}else{password.setTransformationMethod(HideReturnsTransformationMethod.getInstance());eye.setImageResource(R.drawable.ic_visibility_off);}if(cursor>=0)password.setSelection(cursor);});findViewById(R.id.passwordRegisterAction).setOnClickListener(v->{Intent i=new Intent(this,RegisterActivity.class).putExtra(LocalAuthRepository.EXTRA_IDENTIFIER,email);if(getIntent().getBooleanExtra(LoginActivity.EXTRA_RETURN_AFTER_LOGIN,false))i.putExtra(LoginActivity.EXTRA_RETURN_AFTER_LOGIN,true);startActivityForResult(i,REQUEST_REGISTER);});confirm.setOnClickListener(v->{if(inFlight)return;String value=password.getText().toString();if(value.isEmpty()){error.setText(R.string.login_error_password_required);error.setVisibility(View.VISIBLE);return;}inFlight=true;confirm.setEnabled(false);error.setVisibility(View.GONE);AuthRepository.login(this,backendEmail,value,new AuthRepository.Callback(){public void onSuccess(){if(!UiGuard.isAlive(PasswordActivity.this))return;inFlight=false;if(getIntent().getBooleanExtra(LoginActivity.EXTRA_RETURN_AFTER_LOGIN,false)){setResult(RESULT_OK);finish();return;}Intent home=new Intent(PasswordActivity.this,HomeActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK);startActivity(home);finish();}public void onError(String message){if(!UiGuard.isAlive(PasswordActivity.this))return;inFlight=false;confirm.setEnabled(true);error.setText(message);error.setVisibility(View.VISIBLE);if(getString(R.string.login_error_fallback).equals(message))findViewById(R.id.passwordRegisterAction).setVisibility(View.VISIBLE);}});});password.setOnEditorActionListener((v,action,event)->{if(action==EditorInfo.IME_ACTION_DONE){confirm.performClick();return true;}return false;});}
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==REQUEST_REGISTER){if(result==RESULT_OK)setResult(RESULT_OK);finish();}}
}

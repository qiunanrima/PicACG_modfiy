package com.picacomic.fregata.b;

import android.content.Context;
import com.picacomic.fregata.R;
import com.picacomic.fregata.activities.SplashActivity;
import com.picacomic.fregata.utils.NetworkSecurityHelper;
import com.picacomic.fregata.utils.g;
import okhttp3.OkHttpClient;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/* JADX INFO: compiled from: RestWakaClient.java */
/* JADX INFO: loaded from: classes.dex */
public class e {
    public static final String TAG = "e";
    public static String tu;
    public static String tv;
    public static String version;
    private a ty;

    public e(Context context) {
        Retrofit retrofitBuild;
        tu = g.au(context);
        version = context.getString(R.string.app_version);
        tv = context.getString(R.string.app_build_version);
        OkHttpClient okHttpClientBuild = NetworkSecurityHelper.applySystemTls(new OkHttpClient.Builder()).build();
        // These legacy endpoints have no verified HTTPS or response-signing contract.
        // System TLS protects HTTPS redirects, but does not authenticate the HTTP config.
        if (!SplashActivity.iV) {
            retrofitBuild = new Retrofit.Builder().baseUrl("http://68.183.234.72/").addConverterFactory(GsonConverterFactory.create()).client(okHttpClientBuild).build();
        } else {
            retrofitBuild = new Retrofit.Builder().baseUrl("http://206.189.95.169/").addConverterFactory(GsonConverterFactory.create()).client(okHttpClientBuild).build();
        }
        this.ty = (a) retrofitBuild.create(a.class);
    }

    public a dO() {
        return this.ty;
    }
}

package com.picacomic.fregata.b;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.util.Log;
import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.picacomic.fregata.a_pkg.g;
import com.picacomic.fregata.activities.LoginActivity;
import com.picacomic.fregata.objects.NetworkErrorObject;
import com.picacomic.fregata.utils.views.AlertDialogCenter;

/* JADX INFO: compiled from: NetworkErrorHandler.java */
/* JADX INFO: loaded from: classes.dex */
public class c {
    public static final String TAG = "c";
    public int code;
    public String ta;
    public NetworkErrorObject tb;
    public g tc;
    public g td;
    public g te;
    public g tf;
    public g tg;
    public g th;
    public g ti;
    public g tj;
    public g tk;
    public g tl;
    public g tm;
    public g tn;
    public g tp;
    public g tq;
    public g tr;
    public g ts;

    public c(final Context context, int i, String str) {
        this.code = i;
        this.ta = str;
        this.tb = av(this.ta);
        this.tc = new g() { // from class: com.picacomic.fregata.b.c.1
            @Override // com.picacomic.fregata.a_pkg.g
            public void a(int i2, NetworkErrorObject networkErrorObject) {
                com.picacomic.fregata.utils.f.aA("Run default Alert");
                if (networkErrorObject != null) {
                    String error = c.this.tb.getError() == null ? "" : c.this.tb.getError();
                    String message = c.this.tb.getMessage() == null ? "" : c.this.tb.getMessage();
                    String detail = c.this.tb.getDetail() == null ? "" : c.this.tb.getDetail();
                    AlertDialogCenter.generalError(context, error + " " + message, detail);
                    return;
                }
                AlertDialogCenter.generalError(context);
            }
        };
        t(context);
    }

    public c(final Context context) {
        this.tc = new g() { // from class: com.picacomic.fregata.b.c.10
            @Override // com.picacomic.fregata.a_pkg.g
            public void a(int i, NetworkErrorObject networkErrorObject) {
                AlertDialogCenter.generalError(context);
            }
        };
    }

    public c(Context context, int i, String str, g gVar) {
        this.code = i;
        this.ta = str;
        this.tb = av(this.ta);
        this.tc = gVar;
        t(context);
    }

    public void t(final Context context) {
        this.td = new g() { // from class: com.picacomic.fregata.b.c.11
            @Override // com.picacomic.fregata.a_pkg.g
            public void a(int i, NetworkErrorObject networkErrorObject) {
                AlertDialogCenter.validation(context);
            }
        };
        this.te = new g() { // from class: com.picacomic.fregata.b.c.12
            @Override // com.picacomic.fregata.a_pkg.g
            public void a(int i, NetworkErrorObject networkErrorObject) {
                AlertDialogCenter.invalidEmailOrPassword(context);
            }
        };
        this.tf = new g() { // from class: com.picacomic.fregata.b.c.13
            @Override // com.picacomic.fregata.a_pkg.g
            public void a(int i, NetworkErrorObject networkErrorObject) {
                com.picacomic.fregata.utils.e.h(context, "");
                if (context instanceof Activity) {
                    context.startActivity(new Intent(context, (Class<?>) LoginActivity.class));
                    ((Activity) context).finish();
                }
            }
        };
        this.tg = new g() { // from class: com.picacomic.fregata.b.c.14
            @Override // com.picacomic.fregata.a_pkg.g
            public void a(int i, NetworkErrorObject networkErrorObject) {
                AlertDialogCenter.accountNotActivated(context);
            }
        };
        this.th = new g() { // from class: com.picacomic.fregata.b.c.15
            @Override // com.picacomic.fregata.a_pkg.g
            public void a(int i, NetworkErrorObject networkErrorObject) {
                AlertDialogCenter.notFound(context);
            }
        };
        this.ti = new g() { // from class: com.picacomic.fregata.b.c.16
            @Override // com.picacomic.fregata.a_pkg.g
            public void a(int i, NetworkErrorObject networkErrorObject) {
                AlertDialogCenter.emailExist(context);
            }
        };
        this.tj = new g() { // from class: com.picacomic.fregata.b.c.17
            @Override // com.picacomic.fregata.a_pkg.g
            public void a(int i, NetworkErrorObject networkErrorObject) {
                AlertDialogCenter.usernameExist(context);
            }
        };
        this.tk = new g() { // from class: com.picacomic.fregata.b.c.2
            @Override // com.picacomic.fregata.a_pkg.g
            public void a(int i, NetworkErrorObject networkErrorObject) {
                AlertDialogCenter.invalidEmailOrPassword(context);
            }
        };
        this.tl = new g() { // from class: com.picacomic.fregata.b.c.3
            @Override // com.picacomic.fregata.a_pkg.g
            public void a(int i, NetworkErrorObject networkErrorObject) {
                AlertDialogCenter.underReview(context);
            }
        };
        this.tm = new g() { // from class: com.picacomic.fregata.b.c.4
            @Override // com.picacomic.fregata.a_pkg.g
            public void a(int i, NetworkErrorObject networkErrorObject) {
                AlertDialogCenter.cannotComment(context);
            }
        };
        this.tn = new g() { // from class: com.picacomic.fregata.b.c.5
            @Override // com.picacomic.fregata.a_pkg.g
            public void a(int i, NetworkErrorObject networkErrorObject) {
                AlertDialogCenter.tooManyRequests(context);
            }
        };
        this.tp = new g() { // from class: com.picacomic.fregata.b.c.6
            @Override // com.picacomic.fregata.a_pkg.g
            public void a(int i, NetworkErrorObject networkErrorObject) {
                AlertDialogCenter.notSupportEmail(context);
            }
        };
        this.tq = new g() { // from class: com.picacomic.fregata.b.c.7
            @Override // com.picacomic.fregata.a_pkg.g
            public void a(int i, NetworkErrorObject networkErrorObject) {
                AlertDialogCenter.cannotStartWithPica(context);
            }
        };
        this.tr = new g() { // from class: com.picacomic.fregata.b.c.8
            @Override // com.picacomic.fregata.a_pkg.g
            public void a(int i, NetworkErrorObject networkErrorObject) {
                AlertDialogCenter.fakeEmail(context);
            }
        };
        this.ts = new g() { // from class: com.picacomic.fregata.b.c.9
            @Override // com.picacomic.fregata.a_pkg.g
            public void a(int i, NetworkErrorObject networkErrorObject) {
                AlertDialogCenter.timeIsNotSynchronize(context);
            }
        };
    }

    public NetworkErrorObject av(String str) {
        if (str != null && !str.trim().isEmpty()) {
            try {
                return new Gson().fromJson(str, NetworkErrorObject.class);
            } catch (JsonParseException ignored) {
                // Gateways may return HTML or another JSON shape instead of an API error.
            }
        }
        return null;
    }

    public void dN() {
        if (this.code != 200 && this.tb != null) {
            String error = this.tb.getError();
            switch (error == null ? "" : error) {
                case "1002":
                    a(this.td);
                    break;
                case "1004":
                    a(this.te);
                    break;
                case "1005":
                    a(this.tf);
                    break;
                case "1006":
                    a(this.tg);
                    break;
                case "1007":
                    a(this.th);
                    break;
                case "1008":
                    a(this.ti);
                    break;
                case "1009":
                    a(this.tj);
                    break;
                case "1010":
                    a(this.tk);
                    break;
                case "1014":
                    a(this.tl);
                    break;
                case "1023":
                    a(this.tn);
                    break;
                case "1019":
                    a(this.tm);
                    break;
                case "1024":
                    a(this.tp);
                    break;
                case "1025":
                    a(this.tq);
                    break;
                case "1026":
                    a(this.tr);
                    break;
                case "1029":
                    a(this.ts);
                    break;
                default:
                    if (this.code == 400) {
                        this.tc.a(444, this.tb);
                    } else {
                        this.tc.a(444, null);
                    }
                    break;
            }
            Log.e(TAG, this.tb.getCode() + "\n" + this.tb.getError() + "\n" + this.tb.getMessage() + "\n" + this.tb.getDetail());
            return;
        }
        this.tc.a(444, null);
    }

    public void a(g gVar) {
        if (gVar == null) {
            this.tc.a(this.code, this.tb);
        } else {
            gVar.a(this.code, this.tb);
        }
    }
}

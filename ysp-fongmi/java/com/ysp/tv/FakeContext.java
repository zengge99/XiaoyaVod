package com.ysp.tv;

import android.content.Context;
import android.content.ContextWrapper;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;

public class FakeContext extends ContextWrapper {
    private static final String OFF = "com.cctv.yangshipin.app.androidp";
    private PackageManager fakePm;

    public FakeContext(Context context) {
        super(context);
        this.fakePm = new FakePm(context.getPackageManager());
    }

    @Override // android.content.ContextWrapper, android.content.Context
    public String getPackageName() {
        return OFF;
    }

    @Override // android.content.ContextWrapper, android.content.Context
    public Context getApplicationContext() {
        return this;
    }

    @Override // android.content.ContextWrapper
    public Context getBaseContext() {
        return this;
    }

    @Override // android.content.ContextWrapper, android.content.Context
    public ApplicationInfo getApplicationInfo() {
        ApplicationInfo applicationInfo = super.getApplicationInfo();
        if (applicationInfo != null) {
            applicationInfo.packageName = OFF;
        }
        return applicationInfo;
    }

    @Override // android.content.ContextWrapper, android.content.Context
    public PackageManager getPackageManager() {
        return this.fakePm;
    }
}

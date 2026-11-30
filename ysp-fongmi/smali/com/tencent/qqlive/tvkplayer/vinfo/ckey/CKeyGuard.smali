.class public final Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard;
.super Ljava/lang/Object;
.source "CKeyGuard.kt"


# annotations
.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard$GuardMode;,
        Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard$WhenMappings;
    }
.end annotation

.annotation system Ldalvik/annotation/SourceDebugExtension;
    value = "SMAP\nCKeyGuard.kt\nKotlin\n*S Kotlin\n*F\n+ 1 CKeyGuard.kt\ncom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard\n+ 2 fake.kt\nkotlin/jvm/internal/FakeKt\n*L\n1#1,220:1\n1#2:221\n*E\n"
.end annotation

.annotation runtime Lkotlin/Metadata;
    d1 = {
        "\u0000H\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\u0008\u0003\n\u0002\u0010\u000e\n\u0002\u0008\u0002\n\u0002\u0010\u000b\n\u0002\u0008\u0006\n\u0002\u0010\u0008\n\u0002\u0008\u0007\n\u0002\u0010\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\u0008\u0005\n\u0002\u0018\u0002\n\u0002\u0008\u000c\n\u0002\u0010\u0012\n\u0000\n\u0002\u0010\t\n\u0002\u0008\t\u0008\u00c7\u0002\u0018\u00002\u00020\u0001:\u00016B\t\u0008\u0003\u00a2\u0006\u0004\u0008\u0002\u0010\u0003J\u0016\u0010\u0016\u001a\u00020\u00172\u0006\u0010\u0018\u001a\u00020\u00192\u0006\u0010\u001a\u001a\u00020\u0005J\u0018\u0010\u001b\u001a\u00020\u00172\u0006\u0010\u0018\u001a\u00020\u00192\u0006\u0010\u001a\u001a\u00020\u0005H\u0002J\u000e\u0010\u001c\u001a\u00020\u00052\u0006\u0010\u0018\u001a\u00020\u0019J\u0010\u0010\u001d\u001a\u00020\u00052\u0006\u0010\u0018\u001a\u00020\u0019H\u0002J\u0016\u0010\'\u001a\u00020\u00052\u0006\u0010\u0018\u001a\u00020\u00192\u0006\u0010(\u001a\u00020\u0005J\u0010\u0010)\u001a\u00020\u00052\u0006\u0010\u0018\u001a\u00020\u0019H\u0002J\u0010\u0010*\u001a\u00020\u00052\u0006\u0010\u0018\u001a\u00020\u0019H\u0003J)\u0010+\u001a\u00020,2\u0006\u0010\u0018\u001a\u00020\u00192\u0006\u0010-\u001a\u00020.2\u0006\u0010*\u001a\u00020\u00052\u0006\u0010(\u001a\u00020\u0005H\u0082 J!\u0010/\u001a\u00020\u00172\u0006\u0010\u0018\u001a\u00020\u00192\u0006\u0010*\u001a\u00020\u00052\u0006\u00100\u001a\u00020\u0005H\u0082 J)\u00101\u001a\u00020\u000f2\u0006\u0010\u001a\u001a\u00020\u00052\u0006\u00102\u001a\u00020\u00052\u0006\u00103\u001a\u00020,2\u0006\u00104\u001a\u00020\u0005H\u0082 J\t\u00105\u001a\u00020\u0005H\u0082 R\u000e\u0010\u0004\u001a\u00020\u0005X\u0082T\u00a2\u0006\u0002\n\u0000R\u0010\u0010\u0006\u001a\u0004\u0018\u00010\u0005X\u0082\u000e\u00a2\u0006\u0002\n\u0000R\u001b\u0010\u0007\u001a\u00020\u00088BX\u0082\u0084\u0002\u00a2\u0006\u000c\n\u0004\u0008\u000b\u0010\u000c\u001a\u0004\u0008\t\u0010\nR\u000e\u0010\r\u001a\u00020\u0008X\u0082\u000e\u00a2\u0006\u0002\n\u0000R\u001e\u0010\u0010\u001a\u00020\u000f2\u0006\u0010\u000e\u001a\u00020\u000f@BX\u0086\u000e\u00a2\u0006\u0008\n\u0000\u001a\u0004\u0008\u0011\u0010\u0012R\u0011\u0010\u0013\u001a\u00020\u00058F\u00a2\u0006\u0006\u001a\u0004\u0008\u0014\u0010\u0015R\u001a\u0010\u001e\u001a\u00020\u001fX\u0086\u000e\u00a2\u0006\u000e\n\u0000\u001a\u0004\u0008 \u0010!\"\u0004\u0008\"\u0010#R\u001e\u0010$\u001a\u00020\u00052\u0006\u0010\u000e\u001a\u00020\u0005@BX\u0086\u000e\u00a2\u0006\u0008\n\u0000\u001a\u0004\u0008%\u0010\u0015R\u000e\u0010&\u001a\u00020\u0005X\u0082T\u00a2\u0006\u0002\n\u0000\u00a8\u00067"
    }
    d2 = {
        "Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard;",
        "",
        "<init>",
        "()V",
        "TAG",
        "",
        "loadError",
        "loaded",
        "",
        "getLoaded",
        "()Z",
        "loaded$delegate",
        "Lkotlin/Lazy;",
        "inited",
        "value",
        "",
        "lastGuardLen",
        "getLastGuardLen",
        "()I",
        "status",
        "getStatus",
        "()Ljava/lang/String;",
        "init",
        "",
        "context",
        "Landroid/content/Context;",
        "versionName",
        "registerEst",
        "estId",
        "deviceInfo",
        "mode",
        "Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard$GuardMode;",
        "getMode",
        "()Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard$GuardMode;",
        "setMode",
        "(Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard$GuardMode;)V",
        "lastGuardInfo",
        "getLastGuardInfo",
        "ORIG_PKG",
        "genGuard",
        "appVer",
        "tvKey1",
        "androidId",
        "sGuard",
        "",
        "timeSec",
        "",
        "sGuardInit",
        "extra",
        "registerEstId",
        "deviceId",
        "gzip",
        "estPath",
        "sVersion",
        "GuardMode",
        "app_release"
    }
    k = 0x1
    mv = {
        0x2,
        0x0,
        0x0
    }
    xi = 0x30
.end annotation


# static fields
.field public static final $stable:I

.field public static final INSTANCE:Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard;

.field private static final ORIG_PKG:Ljava/lang/String; = "com.cctv.yangshipin.app.androidp"

.field private static final TAG:Ljava/lang/String; = "CKeyGuard"

.field private static volatile inited:Z

.field private static volatile lastGuardInfo:Ljava/lang/String;

.field private static volatile lastGuardLen:I

.field private static volatile loadError:Ljava/lang/String;

.field private static final loaded$delegate:Lkotlin/Lazy;

.field private static volatile mode:Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard$GuardMode;


# direct methods
.method public static synthetic $r8$lambda$fi-BxsCPpkHeiPCdHnZQ9IisSsY()Z
    .registers 1

    invoke-static {}, Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard;->loaded_delegate$lambda$0()Z

    move-result v0

    return v0
.end method

.method static constructor <clinit>()V
    .registers 1

    new-instance v0, Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard;

    invoke-direct {v0}, Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard;-><init>()V

    sput-object v0, Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard;->INSTANCE:Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard;

    .line 36
    new-instance v0, Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard$$ExternalSyntheticLambda0;

    invoke-direct {v0}, Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard$$ExternalSyntheticLambda0;-><init>()V

    invoke-static {v0}, Lkotlin/LazyKt;->lazy(Lkotlin/jvm/functions/Function0;)Lkotlin/Lazy;

    move-result-object v0

    sput-object v0, Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard;->loaded$delegate:Lkotlin/Lazy;

    const/4 v0, -0x1

    .line 51
    sput v0, Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard;->lastGuardLen:I

    .line 148
    sget-object v0, Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard$GuardMode;->SYNTH_ORIG:Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard$GuardMode;

    sput-object v0, Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard;->mode:Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard$GuardMode;

    .line 151
    const-string v0, ""

    sput-object v0, Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard;->lastGuardInfo:Ljava/lang/String;

    const/16 v0, 0x8

    sput v0, Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard;->$stable:I

    return-void
.end method

.method private constructor <init>()V
    .registers 1

    .line 29
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method private final androidId(Landroid/content/Context;)Ljava/lang/String;
    .registers 3

    .line 205
    :try_start_0
    sget-object v0, Lkotlin/Result;->Companion:Lkotlin/Result$Companion;

    move-object v0, p0

    check-cast v0, Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard;

    .line 206
    invoke-virtual {p1}, Landroid/content/Context;->getContentResolver()Landroid/content/ContentResolver;

    move-result-object p1

    const-string v0, "android_id"

    invoke-static {p1, v0}, Landroid/provider/Settings$Secure;->getString(Landroid/content/ContentResolver;Ljava/lang/String;)Ljava/lang/String;

    move-result-object p1

    .line 205
    invoke-static {p1}, Lkotlin/Result;->constructor-impl(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p1
    :try_end_13
    .catchall {:try_start_0 .. :try_end_13} :catchall_14

    goto :goto_1f

    :catchall_14
    move-exception p1

    sget-object v0, Lkotlin/Result;->Companion:Lkotlin/Result$Companion;

    invoke-static {p1}, Lkotlin/ResultKt;->createFailure(Ljava/lang/Throwable;)Ljava/lang/Object;

    move-result-object p1

    invoke-static {p1}, Lkotlin/Result;->constructor-impl(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p1

    .line 207
    :goto_1f
    invoke-static {p1}, Lkotlin/Result;->isFailure-impl(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_26

    const/4 p1, 0x0

    :cond_26
    check-cast p1, Ljava/lang/String;

    if-nez p1, :cond_2c

    const-string p1, ""

    :cond_2c
    return-object p1
.end method

.method private final deviceInfo(Landroid/content/Context;)Ljava/lang/String;
    .registers 12

    .line 113
    invoke-static {}, Ljava/util/TimeZone;->getDefault()Ljava/util/TimeZone;

    move-result-object v0

    invoke-virtual {v0}, Ljava/util/TimeZone;->getID()Ljava/lang/String;

    move-result-object v0

    invoke-static {v0}, Ljava/lang/String;->valueOf(Ljava/lang/Object;)Ljava/lang/String;

    move-result-object v0

    .line 114
    const-string v1, "http.agent"

    invoke-static {v1}, Ljava/lang/System;->getProperty(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v1

    const-string v2, ""

    if-nez v1, :cond_17

    move-object v1, v2

    .line 115
    :cond_17
    invoke-virtual {p1}, Landroid/content/Context;->getResources()Landroid/content/res/Resources;

    move-result-object v3

    invoke-virtual {v3}, Landroid/content/res/Resources;->getDisplayMetrics()Landroid/util/DisplayMetrics;

    move-result-object v3

    .line 116
    :try_start_1f
    sget-object v4, Lkotlin/Result;->Companion:Lkotlin/Result$Companion;

    move-object v4, p0

    check-cast v4, Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard;

    .line 117
    new-instance v4, Landroid/app/ActivityManager$MemoryInfo;

    invoke-direct {v4}, Landroid/app/ActivityManager$MemoryInfo;-><init>()V

    .line 118
    const-string v5, "activity"

    invoke-virtual {p1, v5}, Landroid/content/Context;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object p1

    const-string v5, "null cannot be cast to non-null type android.app.ActivityManager"

    invoke-static {p1, v5}, Lkotlin/jvm/internal/Intrinsics;->checkNotNull(Ljava/lang/Object;Ljava/lang/String;)V

    check-cast p1, Landroid/app/ActivityManager;

    .line 119
    invoke-virtual {p1, v4}, Landroid/app/ActivityManager;->getMemoryInfo(Landroid/app/ActivityManager$MemoryInfo;)V

    .line 120
    const-string p1, "%.2f GB"

    sget-object v5, Ljava/util/Locale;->US:Ljava/util/Locale;

    iget-wide v6, v4, Landroid/app/ActivityManager$MemoryInfo;->totalMem:J

    long-to-double v6, v6

    const-wide/high16 v8, 0x41d0000000000000L    # 1.073741824E9

    div-double/2addr v6, v8

    invoke-static {v6, v7}, Ljava/lang/Double;->valueOf(D)Ljava/lang/Double;

    move-result-object v4

    const/4 v6, 0x1

    new-array v7, v6, [Ljava/lang/Object;

    const/4 v8, 0x0

    aput-object v4, v7, v8

    invoke-static {v7, v6}, Ljava/util/Arrays;->copyOf([Ljava/lang/Object;I)[Ljava/lang/Object;

    move-result-object v4

    invoke-static {v5, p1, v4}, Ljava/lang/String;->format(Ljava/util/Locale;Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;

    move-result-object p1

    const-string v4, "format(...)"

    invoke-static {p1, v4}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullExpressionValue(Ljava/lang/Object;Ljava/lang/String;)V

    .line 116
    invoke-static {p1}, Lkotlin/Result;->constructor-impl(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p1
    :try_end_5e
    .catchall {:try_start_1f .. :try_end_5e} :catchall_5f

    goto :goto_6a

    :catchall_5f
    move-exception p1

    sget-object v4, Lkotlin/Result;->Companion:Lkotlin/Result$Companion;

    invoke-static {p1}, Lkotlin/ResultKt;->createFailure(Ljava/lang/Throwable;)Ljava/lang/Object;

    move-result-object p1

    invoke-static {p1}, Lkotlin/Result;->constructor-impl(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p1

    .line 121
    :goto_6a
    invoke-static {p1}, Lkotlin/Result;->isFailure-impl(Ljava/lang/Object;)Z

    move-result v4

    if-eqz v4, :cond_71

    goto :goto_72

    :cond_71
    move-object v2, p1

    :goto_72
    check-cast v2, Ljava/lang/String;

    .line 122
    new-instance p1, Lorg/json/JSONObject;

    invoke-direct {p1}, Lorg/json/JSONObject;-><init>()V

    .line 123
    new-instance v4, Ljava/lang/StringBuilder;

    const-string v5, "["

    invoke-direct {v4, v5}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v4, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string v0, "]"

    invoke-virtual {v4, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v4}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v4

    const-string v6, "k71"

    invoke-virtual {p1, v6, v4}, Lorg/json/JSONObject;->put(Ljava/lang/String;Ljava/lang/Object;)Lorg/json/JSONObject;

    .line 124
    const-string v4, "k70"

    invoke-virtual {p1, v4, v1}, Lorg/json/JSONObject;->put(Ljava/lang/String;Ljava/lang/Object;)Lorg/json/JSONObject;

    .line 125
    sget v1, Landroid/os/Build$VERSION;->SDK_INT:I

    invoke-static {v1}, Ljava/lang/String;->valueOf(I)Ljava/lang/String;

    move-result-object v1

    const-string v4, "k73"

    invoke-virtual {p1, v4, v1}, Lorg/json/JSONObject;->put(Ljava/lang/String;Ljava/lang/Object;)Lorg/json/JSONObject;

    .line 126
    iget v1, v3, Landroid/util/DisplayMetrics;->density:F

    iget v4, v3, Landroid/util/DisplayMetrics;->widthPixels:I

    iget v3, v3, Landroid/util/DisplayMetrics;->heightPixels:I

    new-instance v6, Ljava/lang/StringBuilder;

    invoke-direct {v6, v5}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v6, v1}, Ljava/lang/StringBuilder;->append(F)Ljava/lang/StringBuilder;

    const-string v1, ","

    invoke-virtual {v6, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v6, v4}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    invoke-virtual {v6, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v6, v3}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    invoke-virtual {v6, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v6}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    const-string v1, "k72"

    invoke-virtual {p1, v1, v0}, Lorg/json/JSONObject;->put(Ljava/lang/String;Ljava/lang/Object;)Lorg/json/JSONObject;

    .line 127
    const-string v0, "k31"

    const-string v1, "a=-1&b=-1&c=0&s=0"

    invoke-virtual {p1, v0, v1}, Lorg/json/JSONObject;->put(Ljava/lang/String;Ljava/lang/Object;)Lorg/json/JSONObject;

    .line 128
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v0

    invoke-static {v0, v1}, Ljava/lang/String;->valueOf(J)Ljava/lang/String;

    move-result-object v0

    const-string v1, "k75"

    invoke-virtual {p1, v1, v0}, Lorg/json/JSONObject;->put(Ljava/lang/String;Ljava/lang/Object;)Lorg/json/JSONObject;

    .line 129
    const-string v0, "k30"

    const-string v1, "0"

    invoke-virtual {p1, v0, v1}, Lorg/json/JSONObject;->put(Ljava/lang/String;Ljava/lang/Object;)Lorg/json/JSONObject;

    .line 130
    const-string v0, "k74"

    const-string v1, "48"

    invoke-virtual {p1, v0, v1}, Lorg/json/JSONObject;->put(Ljava/lang/String;Ljava/lang/Object;)Lorg/json/JSONObject;

    .line 131
    const-string v0, "k33"

    const-string v1, "B14=17506&q=610532474"

    invoke-virtual {p1, v0, v1}, Lorg/json/JSONObject;->put(Ljava/lang/String;Ljava/lang/Object;)Lorg/json/JSONObject;

    .line 132
    const-string v0, "k77"

    invoke-virtual {p1, v0, v2}, Lorg/json/JSONObject;->put(Ljava/lang/String;Ljava/lang/Object;)Lorg/json/JSONObject;

    .line 134
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v0

    const/16 v2, 0x3e8

    int-to-long v2, v2

    div-long/2addr v0, v2

    new-instance v2, Ljava/lang/StringBuilder;

    const-string v3, "d=1&e=1&f=1567542329&g=ABSENT,ABSENT&h=&i=&r=&j=&k=&t=wlan0&l=0&m="

    invoke-direct {v2, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2, v0, v1}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    const-string v0, "&n=0&u=13&v="

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    .line 133
    const-string v1, "k32"

    invoke-virtual {p1, v1, v0}, Lorg/json/JSONObject;->put(Ljava/lang/String;Ljava/lang/Object;)Lorg/json/JSONObject;

    .line 135
    invoke-virtual {p1}, Lorg/json/JSONObject;->toString()Ljava/lang/String;

    move-result-object p1

    const-string v0, "toString(...)"

    invoke-static {p1, v0}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullExpressionValue(Ljava/lang/Object;Ljava/lang/String;)V

    return-object p1
.end method

.method private final getLoaded()Z
    .registers 2

    .line 36
    sget-object v0, Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard;->loaded$delegate:Lkotlin/Lazy;

    invoke-interface {v0}, Lkotlin/Lazy;->getValue()Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Ljava/lang/Boolean;

    invoke-virtual {v0}, Ljava/lang/Boolean;->booleanValue()Z

    move-result v0

    return v0
.end method

.method private static final loaded_delegate$lambda$0()Z
    .registers 1

    const/4 v0, 0x1

    return v0
.end method

.method private final registerEst(Landroid/content/Context;Ljava/lang/String;)V
    .registers 12

    .line 83
    const-string v0, "CKeyGuard"

    .line 0
    const-string v1, "est="

    const-string v2, "registerEstId code="

    .line 84
    :try_start_6
    new-instance v3, Ljava/io/File;

    invoke-virtual {p1}, Landroid/content/Context;->getFilesDir()Ljava/io/File;

    move-result-object v4

    const-string v5, "est"

    invoke-direct {v3, v4, v5}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    .line 85
    invoke-virtual {v3}, Ljava/io/File;->exists()Z

    move-result v4

    if-eqz v4, :cond_1d

    .line 86
    const-string p1, "est \u5df2\u5b58\u5728\uff0c\u8df3\u8fc7 registerEst"

    invoke-static {v0, p1}, Landroid/util/Log;->i(Ljava/lang/String;Ljava/lang/String;)I

    return-void

    .line 89
    :cond_1d
    invoke-direct {p0, p1}, Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard;->deviceInfo(Landroid/content/Context;)Ljava/lang/String;

    move-result-object v4

    sget-object v5, Lkotlin/text/Charsets;->UTF_8:Ljava/nio/charset/Charset;

    invoke-virtual {v4, v5}, Ljava/lang/String;->getBytes(Ljava/nio/charset/Charset;)[B

    move-result-object v4

    const-string v5, "getBytes(...)"

    invoke-static {v4, v5}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullExpressionValue(Ljava/lang/Object;Ljava/lang/String;)V

    .line 90
    new-instance v5, Ljava/io/ByteArrayOutputStream;

    invoke-direct {v5}, Ljava/io/ByteArrayOutputStream;-><init>()V

    check-cast v5, Ljava/io/Closeable;
    :try_end_33
    .catchall {:try_start_6 .. :try_end_33} :catchall_e4

    :try_start_33
    move-object v6, v5

    check-cast v6, Ljava/io/ByteArrayOutputStream;

    .line 91
    new-instance v7, Ljava/util/zip/GZIPOutputStream;

    move-object v8, v6

    check-cast v8, Ljava/io/OutputStream;

    invoke-direct {v7, v8}, Ljava/util/zip/GZIPOutputStream;-><init>(Ljava/io/OutputStream;)V

    check-cast v7, Ljava/io/Closeable;
    :try_end_40
    .catchall {:try_start_33 .. :try_end_40} :catchall_dd

    :try_start_40
    move-object v8, v7

    check-cast v8, Ljava/util/zip/GZIPOutputStream;

    invoke-virtual {v8, v4}, Ljava/util/zip/GZIPOutputStream;->write([B)V

    sget-object v4, Lkotlin/Unit;->INSTANCE:Lkotlin/Unit;
    :try_end_48
    .catchall {:try_start_40 .. :try_end_48} :catchall_d6

    const/4 v4, 0x0

    :try_start_49
    invoke-static {v7, v4}, Lkotlin/io/CloseableKt;->closeFinally(Ljava/io/Closeable;Ljava/lang/Throwable;)V
    :try_end_4c
    .catchall {:try_start_49 .. :try_end_4c} :catchall_dd

    .line 90
    :try_start_4c
    invoke-static {v5, v4}, Lkotlin/io/CloseableKt;->closeFinally(Ljava/io/Closeable;Ljava/lang/Throwable;)V

    .line 93
    invoke-virtual {v6}, Ljava/io/ByteArrayOutputStream;->toByteArray()[B

    move-result-object v5

    .line 94
    new-instance v6, Ljava/io/FileOutputStream;

    new-instance v7, Ljava/io/File;

    invoke-virtual {p1}, Landroid/content/Context;->getFilesDir()Ljava/io/File;

    move-result-object p1

    const-string v8, "estInfoGzip"

    invoke-direct {v7, p1, v8}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    invoke-direct {v6, v7}, Ljava/io/FileOutputStream;-><init>(Ljava/io/File;)V

    check-cast v6, Ljava/io/Closeable;
    :try_end_65
    .catchall {:try_start_4c .. :try_end_65} :catchall_e4

    :try_start_65
    move-object p1, v6

    check-cast p1, Ljava/io/FileOutputStream;

    invoke-virtual {p1, v5}, Ljava/io/FileOutputStream;->write([B)V

    sget-object p1, Lkotlin/Unit;->INSTANCE:Lkotlin/Unit;
    :try_end_6d
    .catchall {:try_start_65 .. :try_end_6d} :catchall_cf

    :try_start_6d
    invoke-static {v6, v4}, Lkotlin/io/CloseableKt;->closeFinally(Ljava/io/Closeable;Ljava/lang/Throwable;)V

    .line 95
    const-string p1, ""

    invoke-static {v5}, Lkotlin/jvm/internal/Intrinsics;->checkNotNull(Ljava/lang/Object;)V

    invoke-virtual {v3}, Ljava/io/File;->getAbsolutePath()Ljava/lang/String;

    move-result-object v6

    const-string v7, "getAbsolutePath(...)"

    invoke-static {v6, v7}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullExpressionValue(Ljava/lang/Object;Ljava/lang/String;)V

    invoke-direct {p0, p2, p1, v5, v6}, Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard;->registerEstId(Ljava/lang/String;Ljava/lang/String;[BLjava/lang/String;)I

    move-result p1

    .line 96
    invoke-virtual {v3}, Ljava/io/File;->exists()Z

    move-result p2

    invoke-virtual {v3}, Ljava/io/File;->length()J

    move-result-wide v5

    new-instance v7, Ljava/lang/StringBuilder;

    invoke-direct {v7, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v7, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string p1, " est="

    invoke-virtual {v7, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v7, p2}, Ljava/lang/StringBuilder;->append(Z)Ljava/lang/StringBuilder;

    const-string p1, " len="

    invoke-virtual {v7, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v7, v5, v6}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;

    invoke-virtual {v7}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-static {v0, p1}, Landroid/util/Log;->i(Ljava/lang/String;Ljava/lang/String;)I

    .line 97
    invoke-virtual {v3}, Ljava/io/File;->exists()Z

    move-result p1

    if-eqz p1, :cond_ea

    const/4 p1, 0x1

    .line 98
    invoke-static {v3, v4, p1, v4}, Lkotlin/io/FilesKt;->readText$default(Ljava/io/File;Ljava/nio/charset/Charset;ILjava/lang/Object;)Ljava/lang/String;

    move-result-object p1

    const/16 p2, 0x14

    invoke-static {p1, p2}, Lkotlin/text/StringsKt;->take(Ljava/lang/String;I)Ljava/lang/String;

    move-result-object p1

    new-instance p2, Ljava/lang/StringBuilder;

    invoke-direct {p2, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p1, "\u2026"

    invoke-virtual {p2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {p2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-static {v0, p1}, Landroid/util/Log;->i(Ljava/lang/String;Ljava/lang/String;)I
    :try_end_ce
    .catchall {:try_start_6d .. :try_end_ce} :catchall_e4

    goto :goto_ea

    :catchall_cf
    move-exception p1

    .line 94
    :try_start_d0
    throw p1
    :try_end_d1
    .catchall {:try_start_d0 .. :try_end_d1} :catchall_d1

    :catchall_d1
    move-exception p2

    :try_start_d2
    invoke-static {v6, p1}, Lkotlin/io/CloseableKt;->closeFinally(Ljava/io/Closeable;Ljava/lang/Throwable;)V

    throw p2
    :try_end_d6
    .catchall {:try_start_d2 .. :try_end_d6} :catchall_e4

    :catchall_d6
    move-exception p1

    .line 91
    :try_start_d7
    throw p1
    :try_end_d8
    .catchall {:try_start_d7 .. :try_end_d8} :catchall_d8

    :catchall_d8
    move-exception p2

    :try_start_d9
    invoke-static {v7, p1}, Lkotlin/io/CloseableKt;->closeFinally(Ljava/io/Closeable;Ljava/lang/Throwable;)V

    throw p2
    :try_end_dd
    .catchall {:try_start_d9 .. :try_end_dd} :catchall_dd

    :catchall_dd
    move-exception p1

    .line 90
    :try_start_de
    throw p1
    :try_end_df
    .catchall {:try_start_de .. :try_end_df} :catchall_df

    :catchall_df
    move-exception p2

    :try_start_e0
    invoke-static {v5, p1}, Lkotlin/io/CloseableKt;->closeFinally(Ljava/io/Closeable;Ljava/lang/Throwable;)V

    throw p2
    :try_end_e4
    .catchall {:try_start_e0 .. :try_end_e4} :catchall_e4

    :catchall_e4
    move-exception p1

    .line 101
    const-string p2, "registerEst failed"

    invoke-static {v0, p2, p1}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I

    :cond_ea
    :goto_ea
    return-void
.end method

.method private final native registerEstId(Ljava/lang/String;Ljava/lang/String;[BLjava/lang/String;)I
.end method

.method private final native sGuard(Landroid/content/Context;JLjava/lang/String;Ljava/lang/String;)[B
.end method

.method private final native sGuardInit(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;)V
.end method

.method private final native sRevoi(Landroid/content/Context;Ljava/lang/String;)Ljava/lang/String;
.end method

.method private final native sVersion()Ljava/lang/String;
.end method

.method private final tvKey1(Landroid/content/Context;)Ljava/lang/String;
    .registers 3

    .line 198
    const-string p1, "com.cctv.yangshipin.app.androidp"

    .line 200
    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    const-string p1, "angshipin.app.androidp"

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    return-object p1
.end method


# virtual methods
.method public final estId(Landroid/content/Context;)Ljava/lang/String;
    .registers 9

    const-string v0, ""

    const-string v1, "context"

    invoke-static {p1, v1}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullParameter(Ljava/lang/Object;Ljava/lang/String;)V

    .line 106
    :try_start_7
    sget-object v1, Lkotlin/Result;->Companion:Lkotlin/Result$Companion;

    move-object v1, p0

    check-cast v1, Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard;

    .line 107
    new-instance v1, Ljava/io/File;

    invoke-virtual {p1}, Landroid/content/Context;->getFilesDir()Ljava/io/File;

    move-result-object p1

    const-string v2, "est"

    invoke-direct {v1, p1, v2}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    .line 108
    invoke-virtual {v1}, Ljava/io/File;->exists()Z

    move-result p1

    if-eqz p1, :cond_46

    const/4 p1, 0x1

    const/4 v2, 0x0

    invoke-static {v1, v2, p1, v2}, Lkotlin/io/FilesKt;->readText$default(Ljava/io/File;Ljava/nio/charset/Charset;ILjava/lang/Object;)Ljava/lang/String;

    move-result-object p1

    move-object v1, p1

    check-cast v1, Ljava/lang/CharSequence;

    const-string p1, "\r\n"

    filled-new-array {p1}, [Ljava/lang/String;

    move-result-object v2

    const/4 v5, 0x6

    const/4 v6, 0x0

    const/4 v3, 0x0

    const/4 v4, 0x0

    invoke-static/range {v1 .. v6}, Lkotlin/text/StringsKt;->split$default(Ljava/lang/CharSequence;[Ljava/lang/String;ZIILjava/lang/Object;)Ljava/util/List;

    move-result-object p1

    const/4 v1, 0x0

    invoke-interface {p1, v1}, Ljava/util/List;->get(I)Ljava/lang/Object;

    move-result-object p1

    check-cast p1, Ljava/lang/String;

    check-cast p1, Ljava/lang/CharSequence;

    invoke-static {p1}, Lkotlin/text/StringsKt;->trim(Ljava/lang/CharSequence;)Ljava/lang/CharSequence;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/Object;->toString()Ljava/lang/String;

    move-result-object p1

    goto :goto_47

    :cond_46
    move-object p1, v0

    .line 106
    :goto_47
    invoke-static {p1}, Lkotlin/Result;->constructor-impl(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p1
    :try_end_4b
    .catchall {:try_start_7 .. :try_end_4b} :catchall_4c

    goto :goto_57

    :catchall_4c
    move-exception p1

    sget-object v1, Lkotlin/Result;->Companion:Lkotlin/Result$Companion;

    invoke-static {p1}, Lkotlin/ResultKt;->createFailure(Ljava/lang/Throwable;)Ljava/lang/Object;

    move-result-object p1

    invoke-static {p1}, Lkotlin/Result;->constructor-impl(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p1

    .line 109
    :goto_57
    invoke-static {p1}, Lkotlin/Result;->isFailure-impl(Ljava/lang/Object;)Z

    move-result v1

    if-eqz v1, :cond_5e

    goto :goto_5f

    :cond_5e
    move-object v0, p1

    :goto_5f
    check-cast v0, Ljava/lang/String;

    return-object v0
.end method

.method public final genGuard(Landroid/content/Context;Ljava/lang/String;)Ljava/lang/String;
    .registers 24

    const-string v0, "genGuard mode="

    const-string v1, "context"

    move-object/from16 v2, p1

    invoke-static {v2, v1}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullParameter(Ljava/lang/Object;Ljava/lang/String;)V

    const-string v1, "appVer"

    move-object/from16 v8, p2

    invoke-static {v8, v1}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullParameter(Ljava/lang/Object;Ljava/lang/String;)V

    .line 158
    invoke-direct/range {p0 .. p0}, Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard;->getLoaded()Z

    move-result v1

    const-string v9, ""

    const-string v10, "CKeyGuard"

    if-nez v1, :cond_20

    .line 159
    const-string v0, "genGuard \u8df3\u8fc7\uff1a\u5e93\u672a\u52a0\u8f7d"

    invoke-static {v10, v0}, Landroid/util/Log;->w(Ljava/lang/String;Ljava/lang/String;)I

    return-object v9

    .line 162
    :cond_20
    invoke-static {}, Ljava/lang/System;->currentTimeMillis()J

    move-result-wide v3

    const/16 v1, 0x3e8

    int-to-long v5, v1

    div-long v12, v3, v5

    .line 163
    invoke-direct/range {p0 .. p1}, Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard;->androidId(Landroid/content/Context;)Ljava/lang/String;

    move-result-object v14

    .line 165
    :try_start_2d
    invoke-virtual/range {p1 .. p1}, Landroid/content/Context;->getApplicationContext()Landroid/content/Context;

    move-result-object v4

    const-string v1, "getApplicationContext(...)"

    invoke-static {v4, v1}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullExpressionValue(Ljava/lang/Object;Ljava/lang/String;)V

    move-object/from16 v3, p0

    move-wide v5, v12

    move-object v7, v14

    move-object/from16 v8, p2

    invoke-direct/range {v3 .. v8}, Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard;->sGuard(Landroid/content/Context;JLjava/lang/String;Ljava/lang/String;)[B

    move-result-object v1

    new-instance v3, Ljava/lang/String;

    .line 166
    sget-object v4, Lkotlin/text/Charsets;->UTF_8:Ljava/nio/charset/Charset;

    invoke-direct {v3, v1, v4}, Ljava/lang/String;-><init>([BLjava/nio/charset/Charset;)V

    .line 167
    sget-object v1, Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard;->mode:Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard$GuardMode;

    sget-object v4, Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard$WhenMappings;->$EnumSwitchMapping$0:[I

    invoke-virtual {v1}, Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard$GuardMode;->ordinal()I

    move-result v1

    aget v1, v4, v1
    :try_end_51
    .catchall {:try_start_2d .. :try_end_51} :catchall_100

    const/4 v4, 0x1

    if-eq v1, v4, :cond_99

    const/4 v4, 0x2

    const-string v5, "getPackageName(...)"

    if-eq v1, v4, :cond_7f

    const/4 v4, 0x3

    if-ne v1, v4, :cond_79

    .line 175
    :try_start_5c
    sget-object v11, Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/GuardCodec;->INSTANCE:Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/GuardCodec;

    .line 176
    const-string v14, ""

    .line 177
    const-string v15, "com.cctv.yangshipin.app.androidp"

    invoke-static {v15, v5}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullExpressionValue(Ljava/lang/Object;Ljava/lang/String;)V

    .line 178
    const-string v1, "com.cctv.yangshipin.app.androidp"

    invoke-static {v1, v5}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullExpressionValue(Ljava/lang/Object;Ljava/lang/String;)V

    .line 179
    const-string v17, "1100"

    const/16 v19, 0x20

    const/16 v20, 0x0

    const/16 v18, 0x0

    move-object/from16 v16, v1

    .line 175
    invoke-static/range {v11 .. v20}, Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/GuardCodec;->encode$default(Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/GuardCodec;JLjava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Lkotlin/random/Random;ILjava/lang/Object;)Ljava/lang/String;

    move-result-object v1

    goto :goto_9a

    .line 167
    :cond_79
    new-instance v0, Lkotlin/NoWhenBranchMatchedException;

    invoke-direct {v0}, Lkotlin/NoWhenBranchMatchedException;-><init>()V

    throw v0

    .line 169
    :cond_7f
    sget-object v11, Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/GuardCodec;->INSTANCE:Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/GuardCodec;

    .line 171
    invoke-direct/range {p0 .. p1}, Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard;->tvKey1(Landroid/content/Context;)Ljava/lang/String;

    move-result-object v15

    .line 172
    const-string v1, "com.cctv.yangshipin.app.androidp"

    invoke-static {v1, v5}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullExpressionValue(Ljava/lang/Object;Ljava/lang/String;)V

    .line 173
    const-string v17, "1100"

    const/16 v19, 0x20

    const/16 v20, 0x0

    const/16 v18, 0x0

    move-object/from16 v16, v1

    .line 169
    invoke-static/range {v11 .. v20}, Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/GuardCodec;->encode$default(Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/GuardCodec;JLjava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Lkotlin/random/Random;ILjava/lang/Object;)Ljava/lang/String;

    move-result-object v1

    goto :goto_9a

    :cond_99
    move-object v1, v3

    .line 182
    :goto_9a
    invoke-virtual {v1}, Ljava/lang/String;->length()I

    move-result v2

    sput v2, Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard;->lastGuardLen:I

    .line 183
    sget-object v2, Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard;->mode:Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard$GuardMode;

    invoke-virtual {v3}, Ljava/lang/String;->length()I

    move-result v4

    invoke-virtual {v1}, Ljava/lang/String;->length()I

    move-result v5

    new-instance v6, Ljava/lang/StringBuilder;

    invoke-direct {v6}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v6, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    const-string v2, " native="

    invoke-virtual {v6, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v6, v4}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v2, " out="

    invoke-virtual {v6, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v6, v5}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    invoke-virtual {v6}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    sput-object v2, Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard;->lastGuardInfo:Ljava/lang/String;

    .line 184
    sget-object v2, Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard;->mode:Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard$GuardMode;

    invoke-virtual {v3}, Ljava/lang/String;->length()I

    move-result v3

    invoke-virtual {v1}, Ljava/lang/String;->length()I

    move-result v4

    const/4 v5, 0x6

    invoke-static {v1, v5}, Lkotlin/text/StringsKt;->take(Ljava/lang/String;I)Ljava/lang/String;

    move-result-object v5

    new-instance v6, Ljava/lang/StringBuilder;

    invoke-direct {v6, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v6, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    const-string v0, " nativeLen="

    invoke-virtual {v6, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v6, v3}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v0, " outLen="

    invoke-virtual {v6, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v6, v4}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    const-string v0, " head="

    invoke-virtual {v6, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v6, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v6}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-static {v10, v0}, Landroid/util/Log;->i(Ljava/lang/String;Ljava/lang/String;)I
    :try_end_fe
    .catchall {:try_start_5c .. :try_end_fe} :catchall_100

    move-object v9, v1

    goto :goto_106

    :catchall_100
    move-exception v0

    .line 187
    const-string v1, "genGuard failed"

    invoke-static {v10, v1, v0}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I

    :goto_106
    return-object v9
.end method

.method public final getLastGuardInfo()Ljava/lang/String;
    .registers 2

    .line 150
    sget-object v0, Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard;->lastGuardInfo:Ljava/lang/String;

    return-object v0
.end method

.method public final getLastGuardLen()I
    .registers 2

    .line 50
    sget v0, Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard;->lastGuardLen:I

    return v0
.end method

.method public final getMode()Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard$GuardMode;
    .registers 2

    .line 147
    sget-object v0, Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard;->mode:Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard$GuardMode;

    return-object v0
.end method

.method public final getRevoi(Landroid/content/Context;Ljava/lang/String;)Ljava/lang/String;
    .registers 3

    if-nez p2, :cond_5

    const-string p1, ""

    return-object p1

    :cond_5
    :try_start_5
    invoke-direct {p0, p1, p2}, Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard;->sRevoi(Landroid/content/Context;Ljava/lang/String;)Ljava/lang/String;

    move-result-object p1
    :try_end_9
    .catch Ljava/lang/Throwable; {:try_start_5 .. :try_end_9} :catch_a

    goto :goto_d

    :catch_a
    move-exception p1

    const-string p1, ""

    :goto_d
    if-nez p1, :cond_11

    const-string p1, ""

    :cond_11
    return-object p1
.end method

.method public final getStatus()Ljava/lang/String;
    .registers 4

    .line 56
    invoke-direct {p0}, Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard;->getLoaded()Z

    move-result v0

    if-nez v0, :cond_1b

    sget-object v0, Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard;->loadError:Ljava/lang/String;

    if-nez v0, :cond_c

    const-string v0, "unknown"

    :cond_c
    new-instance v1, Ljava/lang/StringBuilder;

    const-string v2, "guard \u5e93\u52a0\u8f7d\u5931\u8d25: "

    invoke-direct {v1, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    goto :goto_24

    .line 57
    :cond_1b
    sget-boolean v0, Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard;->inited:Z

    if-nez v0, :cond_22

    const-string v0, "guard \u672a\u521d\u59cb\u5316"

    goto :goto_24

    .line 58
    :cond_22
    const-string v0, "guard \u5c31\u7eea"

    :goto_24
    return-object v0
.end method

.method public final init(Landroid/content/Context;Ljava/lang/String;)V
    .registers 7

    const-string v0, "CKeyGuard"

    const-string v1, "sGuardInit ok, version="

    const-string v2, "context"

    invoke-static {p1, v2}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullParameter(Ljava/lang/Object;Ljava/lang/String;)V

    const-string v2, "versionName"

    invoke-static {p2, v2}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullParameter(Ljava/lang/Object;Ljava/lang/String;)V

    .line 63
    invoke-direct {p0}, Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard;->getLoaded()Z

    move-result v2

    if-nez v2, :cond_15

    return-void

    .line 64
    :cond_15
    invoke-virtual {p1}, Landroid/content/Context;->getApplicationContext()Landroid/content/Context;

    move-result-object p1

    .line 68
    :try_start_19
    invoke-static {p1}, Lkotlin/jvm/internal/Intrinsics;->checkNotNull(Ljava/lang/Object;)V

    const-string v2, "ffff"

    invoke-direct {p0, p1, v2, p2}, Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard;->sGuardInit(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;)V

    const/4 v2, 0x1

    .line 69
    sput-boolean v2, Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard;->inited:Z
    :try_end_24
    .catchall {:try_start_19 .. :try_end_24} :catchall_54

    .line 70
    :try_start_24
    sget-object v2, Lkotlin/Result;->Companion:Lkotlin/Result$Companion;

    move-object v2, p0

    check-cast v2, Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard;

    invoke-direct {p0}, Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard;->sVersion()Ljava/lang/String;

    move-result-object v2

    invoke-static {v2}, Lkotlin/Result;->constructor-impl(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v2
    :try_end_31
    .catchall {:try_start_24 .. :try_end_31} :catchall_32

    goto :goto_3d

    :catchall_32
    move-exception v2

    :try_start_33
    sget-object v3, Lkotlin/Result;->Companion:Lkotlin/Result$Companion;

    invoke-static {v2}, Lkotlin/ResultKt;->createFailure(Ljava/lang/Throwable;)Ljava/lang/Object;

    move-result-object v2

    invoke-static {v2}, Lkotlin/Result;->constructor-impl(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v2

    :goto_3d
    invoke-static {v2}, Lkotlin/Result;->isFailure-impl(Ljava/lang/Object;)Z

    move-result v3

    if-eqz v3, :cond_44

    const/4 v2, 0x0

    :cond_44
    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v3, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    invoke-static {v0, v1}, Landroid/util/Log;->i(Ljava/lang/String;Ljava/lang/String;)I
    :try_end_53
    .catchall {:try_start_33 .. :try_end_53} :catchall_54

    goto :goto_5a

    :catchall_54
    move-exception v1

    .line 72
    const-string v2, "sGuardInit failed"

    invoke-static {v0, v2, v1}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I

    .line 74
    :goto_5a
    invoke-static {p1}, Lkotlin/jvm/internal/Intrinsics;->checkNotNull(Ljava/lang/Object;)V

    invoke-direct {p0, p1, p2}, Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard;->registerEst(Landroid/content/Context;Ljava/lang/String;)V

    return-void
.end method

.method public final setMode(Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard$GuardMode;)V
    .registers 3

    const-string v0, "<set-?>"

    invoke-static {p1, v0}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullParameter(Ljava/lang/Object;Ljava/lang/String;)V

    .line 147
    sput-object p1, Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard;->mode:Lcom/tencent/qqlive/tvkplayer/vinfo/ckey/CKeyGuard$GuardMode;

    return-void
.end method

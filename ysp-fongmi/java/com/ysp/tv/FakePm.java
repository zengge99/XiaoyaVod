package com.ysp.tv;

import android.app.Application;
import android.content.ComponentName;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.ChangedPackages;
import android.content.pm.FeatureInfo;
import android.content.pm.InstrumentationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.content.pm.PermissionGroupInfo;
import android.content.pm.PermissionInfo;
import android.content.pm.ProviderInfo;
import android.content.pm.ResolveInfo;
import android.content.pm.ServiceInfo;
import android.content.pm.SharedLibraryInfo;
import android.content.pm.Signature;
import android.content.pm.VersionedPackage;
import android.content.res.Resources;
import android.content.res.XmlResourceParser;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.os.UserHandle;
import java.util.List;

public class FakePm extends PackageManager {
    private static final String MY = "com.myownapp0000.tvtest000000000";
    private static final String OFF = "com.cctv.yangshipin.app.androidp";
    private final PackageManager real;

    private static Signature[] officialSign() {
        byte[] bArr = new byte[1375];
        // fill-array-data instruction
        bArr[0] = 48;
        bArr[1] = -126;
        bArr[2] = 3;
        bArr[3] = 95;
        bArr[4] = 48;
        bArr[5] = -126;
        bArr[6] = 2;
        bArr[7] = 71;
        bArr[8] = -96;
        bArr[9] = 3;
        bArr[10] = 2;
        bArr[11] = 1;
        bArr[12] = 2;
        bArr[13] = 2;
        bArr[14] = 8;
        bArr[15] = 121;
        bArr[16] = 93;
        bArr[17] = 25;
        bArr[18] = 27;
        bArr[19] = -12;
        bArr[20] = -127;
        bArr[21] = 112;
        bArr[22] = -110;
        bArr[23] = 48;
        bArr[24] = 13;
        bArr[25] = 6;
        bArr[26] = 9;
        bArr[27] = 42;
        bArr[28] = -122;
        bArr[29] = 72;
        bArr[30] = -122;
        bArr[31] = -9;
        bArr[32] = 13;
        bArr[33] = 1;
        bArr[34] = 1;
        bArr[35] = 12;
        bArr[36] = 5;
        bArr[37] = 0;
        bArr[38] = 48;
        bArr[39] = 93;
        bArr[40] = 49;
        bArr[41] = 11;
        bArr[42] = 48;
        bArr[43] = 9;
        bArr[44] = 6;
        bArr[45] = 3;
        bArr[46] = 85;
        bArr[47] = 4;
        bArr[48] = 6;
        bArr[49] = 19;
        bArr[50] = 2;
        bArr[51] = 67;
        bArr[52] = 78;
        bArr[53] = 49;
        bArr[54] = 16;
        bArr[55] = 48;
        bArr[56] = 14;
        bArr[57] = 6;
        bArr[58] = 3;
        bArr[59] = 85;
        bArr[60] = 4;
        bArr[61] = 8;
        bArr[62] = 19;
        bArr[63] = 7;
        bArr[64] = 66;
        bArr[65] = 101;
        bArr[66] = 105;
        bArr[67] = 106;
        bArr[68] = 105;
        bArr[69] = 110;
        bArr[70] = 103;
        bArr[71] = 49;
        bArr[72] = 16;
        bArr[73] = 48;
        bArr[74] = 14;
        bArr[75] = 6;
        bArr[76] = 3;
        bArr[77] = 85;
        bArr[78] = 4;
        bArr[79] = 7;
        bArr[80] = 19;
        bArr[81] = 7;
        bArr[82] = 66;
        bArr[83] = 101;
        bArr[84] = 105;
        bArr[85] = 106;
        bArr[86] = 105;
        bArr[87] = 110;
        bArr[88] = 103;
        bArr[89] = 49;
        bArr[90] = 12;
        bArr[91] = 48;
        bArr[92] = 10;
        bArr[93] = 6;
        bArr[94] = 3;
        bArr[95] = 85;
        bArr[96] = 4;
        bArr[97] = 10;
        bArr[98] = 19;
        bArr[99] = 3;
        bArr[100] = 100;
        bArr[101] = 101;
        bArr[102] = 118;
        bArr[103] = 49;
        bArr[104] = 12;
        bArr[105] = 48;
        bArr[106] = 10;
        bArr[107] = 6;
        bArr[108] = 3;
        bArr[109] = 85;
        bArr[110] = 4;
        bArr[111] = 11;
        bArr[112] = 19;
        bArr[113] = 3;
        bArr[114] = 100;
        bArr[115] = 101;
        bArr[116] = 118;
        bArr[117] = 49;
        bArr[118] = 14;
        bArr[119] = 48;
        bArr[120] = 12;
        bArr[121] = 6;
        bArr[122] = 3;
        bArr[123] = 85;
        bArr[124] = 4;
        bArr[125] = 3;
        bArr[126] = 19;
        bArr[127] = 5;
        bArr[128] = 89;
        bArr[129] = 115;
        bArr[130] = 112;
        bArr[131] = 84;
        bArr[132] = 118;
        bArr[133] = 48;
        bArr[134] = 32;
        bArr[135] = 23;
        bArr[136] = 13;
        bArr[137] = 50;
        bArr[138] = 54;
        bArr[139] = 49;
        bArr[140] = 48;
        bArr[141] = 50;
        bArr[142] = 55;
        bArr[143] = 49;
        bArr[144] = 53;
        bArr[145] = 51;
        bArr[146] = 54;
        bArr[147] = 48;
        bArr[148] = 49;
        bArr[149] = 90;
        bArr[150] = 24;
        bArr[151] = 15;
        bArr[152] = 50;
        bArr[153] = 48;
        bArr[154] = 53;
        bArr[155] = 52;
        bArr[156] = 48;
        bArr[157] = 51;
        bArr[158] = 49;
        bArr[159] = 52;
        bArr[160] = 49;
        bArr[161] = 53;
        bArr[162] = 51;
        bArr[163] = 54;
        bArr[164] = 48;
        bArr[165] = 49;
        bArr[166] = 90;
        bArr[167] = 48;
        bArr[168] = 93;
        bArr[169] = 49;
        bArr[170] = 11;
        bArr[171] = 48;
        bArr[172] = 9;
        bArr[173] = 6;
        bArr[174] = 3;
        bArr[175] = 85;
        bArr[176] = 4;
        bArr[177] = 6;
        bArr[178] = 19;
        bArr[179] = 2;
        bArr[180] = 67;
        bArr[181] = 78;
        bArr[182] = 49;
        bArr[183] = 16;
        bArr[184] = 48;
        bArr[185] = 14;
        bArr[186] = 6;
        bArr[187] = 3;
        bArr[188] = 85;
        bArr[189] = 4;
        bArr[190] = 8;
        bArr[191] = 19;
        bArr[192] = 7;
        bArr[193] = 66;
        bArr[194] = 101;
        bArr[195] = 105;
        bArr[196] = 106;
        bArr[197] = 105;
        bArr[198] = 110;
        bArr[199] = 103;
        bArr[200] = 49;
        bArr[201] = 16;
        bArr[202] = 48;
        bArr[203] = 14;
        bArr[204] = 6;
        bArr[205] = 3;
        bArr[206] = 85;
        bArr[207] = 4;
        bArr[208] = 7;
        bArr[209] = 19;
        bArr[210] = 7;
        bArr[211] = 66;
        bArr[212] = 101;
        bArr[213] = 105;
        bArr[214] = 106;
        bArr[215] = 105;
        bArr[216] = 110;
        bArr[217] = 103;
        bArr[218] = 49;
        bArr[219] = 12;
        bArr[220] = 48;
        bArr[221] = 10;
        bArr[222] = 6;
        bArr[223] = 3;
        bArr[224] = 85;
        bArr[225] = 4;
        bArr[226] = 10;
        bArr[227] = 19;
        bArr[228] = 3;
        bArr[229] = 100;
        bArr[230] = 101;
        bArr[231] = 118;
        bArr[232] = 49;
        bArr[233] = 12;
        bArr[234] = 48;
        bArr[235] = 10;
        bArr[236] = 6;
        bArr[237] = 3;
        bArr[238] = 85;
        bArr[239] = 4;
        bArr[240] = 11;
        bArr[241] = 19;
        bArr[242] = 3;
        bArr[243] = 100;
        bArr[244] = 101;
        bArr[245] = 118;
        bArr[246] = 49;
        bArr[247] = 14;
        bArr[248] = 48;
        bArr[249] = 12;
        bArr[250] = 6;
        bArr[251] = 3;
        bArr[252] = 85;
        bArr[253] = 4;
        bArr[254] = 3;
        bArr[255] = 19;
        bArr[256] = 5;
        bArr[257] = 89;
        bArr[258] = 115;
        bArr[259] = 112;
        bArr[260] = 84;
        bArr[261] = 118;
        bArr[262] = 48;
        bArr[263] = -126;
        bArr[264] = 1;
        bArr[265] = 34;
        bArr[266] = 48;
        bArr[267] = 13;
        bArr[268] = 6;
        bArr[269] = 9;
        bArr[270] = 42;
        bArr[271] = -122;
        bArr[272] = 72;
        bArr[273] = -122;
        bArr[274] = -9;
        bArr[275] = 13;
        bArr[276] = 1;
        bArr[277] = 1;
        bArr[278] = 1;
        bArr[279] = 5;
        bArr[280] = 0;
        bArr[281] = 3;
        bArr[282] = -126;
        bArr[283] = 1;
        bArr[284] = 15;
        bArr[285] = 0;
        bArr[286] = 48;
        bArr[287] = -126;
        bArr[288] = 1;
        bArr[289] = 10;
        bArr[290] = 2;
        bArr[291] = -126;
        bArr[292] = 1;
        bArr[293] = 1;
        bArr[294] = 0;
        bArr[295] = -93;
        bArr[296] = -23;
        bArr[297] = Byte.MAX_VALUE;
        bArr[298] = 121;
        bArr[299] = -76;
        bArr[300] = -117;
        bArr[301] = -2;
        bArr[302] = -13;
        bArr[303] = 26;
        bArr[304] = -53;
        bArr[305] = -50;
        bArr[306] = 80;
        bArr[307] = 64;
        bArr[308] = 25;
        bArr[309] = 39;
        bArr[310] = -16;
        bArr[311] = -31;
        bArr[312] = -49;
        bArr[313] = -32;
        bArr[314] = -41;
        bArr[315] = -100;
        bArr[316] = -89;
        bArr[317] = 68;
        bArr[318] = -71;
        bArr[319] = -33;
        bArr[320] = 61;
        bArr[321] = -3;
        bArr[322] = -26;
        bArr[323] = 6;
        bArr[324] = -15;
        bArr[325] = -81;
        bArr[326] = -77;
        bArr[327] = -66;
        bArr[328] = -62;
        bArr[329] = -86;
        bArr[330] = -12;
        bArr[331] = -103;
        bArr[332] = 1;
        bArr[333] = -43;
        bArr[334] = -65;
        bArr[335] = -81;
        bArr[336] = -90;
        bArr[337] = -7;
        bArr[338] = 82;
        bArr[339] = 108;
        bArr[340] = 20;
        bArr[341] = 110;
        bArr[342] = 124;
        bArr[343] = 94;
        bArr[344] = -79;
        bArr[345] = 48;
        bArr[346] = 79;
        bArr[347] = 17;
        bArr[348] = 66;
        bArr[349] = -83;
        bArr[350] = 73;
        bArr[351] = -64;
        bArr[352] = -121;
        bArr[353] = -85;
        bArr[354] = -57;
        bArr[355] = 47;
        bArr[356] = -64;
        bArr[357] = -119;
        bArr[358] = -84;
        bArr[359] = 54;
        bArr[360] = 71;
        bArr[361] = -72;
        bArr[362] = 93;
        bArr[363] = -46;
        bArr[364] = -15;
        bArr[365] = -109;
        bArr[366] = 63;
        bArr[367] = -34;
        bArr[368] = 94;
        bArr[369] = 99;
        bArr[370] = 2;
        bArr[371] = -89;
        bArr[372] = -56;
        bArr[373] = -55;
        bArr[374] = -100;
        bArr[375] = -24;
        bArr[376] = 22;
        bArr[377] = -30;
        bArr[378] = 89;
        bArr[379] = -23;
        bArr[380] = -85;
        bArr[381] = 100;
        bArr[382] = -50;
        bArr[383] = -108;
        bArr[384] = -7;
        bArr[385] = -9;
        bArr[386] = -40;
        bArr[387] = 38;
        bArr[388] = 33;
        bArr[389] = -117;
        bArr[390] = 104;
        bArr[391] = 68;
        bArr[392] = -112;
        bArr[393] = 113;
        bArr[394] = -121;
        bArr[395] = -38;
        bArr[396] = -23;
        bArr[397] = -5;
        bArr[398] = 105;
        bArr[399] = 59;
        bArr[400] = 84;
        bArr[401] = -117;
        bArr[402] = 70;
        bArr[403] = -29;
        bArr[404] = 51;
        bArr[405] = 10;
        bArr[406] = -54;
        bArr[407] = -16;
        bArr[408] = 37;
        bArr[409] = -65;
        bArr[410] = -114;
        bArr[411] = 15;
        bArr[412] = -125;
        bArr[413] = -45;
        bArr[414] = -83;
        bArr[415] = 65;
        bArr[416] = -95;
        bArr[417] = 82;
        bArr[418] = 7;
        bArr[419] = -114;
        bArr[420] = 57;
        bArr[421] = 22;
        bArr[422] = 99;
        bArr[423] = -51;
        bArr[424] = 67;
        bArr[425] = 54;
        bArr[426] = -124;
        bArr[427] = -62;
        bArr[428] = -95;
        bArr[429] = 90;
        bArr[430] = -73;
        bArr[431] = -39;
        bArr[432] = 32;
        bArr[433] = -15;
        bArr[434] = -61;
        bArr[435] = -66;
        bArr[436] = -13;
        bArr[437] = -115;
        bArr[438] = 71;
        bArr[439] = 34;
        bArr[440] = 49;
        bArr[441] = -96;
        bArr[442] = 22;
        bArr[443] = 85;
        bArr[444] = -118;
        bArr[445] = -81;
        bArr[446] = 52;
        bArr[447] = 52;
        bArr[448] = 104;
        bArr[449] = 14;
        bArr[450] = 96;
        bArr[451] = 26;
        bArr[452] = 42;
        bArr[453] = -50;
        bArr[454] = -113;
        bArr[455] = -82;
        bArr[456] = 75;
        bArr[457] = -70;
        bArr[458] = -61;
        bArr[459] = 109;
        bArr[460] = 46;
        bArr[461] = 9;
        bArr[462] = -6;
        bArr[463] = 103;
        bArr[464] = 22;
        bArr[465] = 118;
        bArr[466] = 100;
        bArr[467] = -49;
        bArr[468] = -127;
        bArr[469] = -35;
        bArr[470] = 76;
        bArr[471] = -54;
        bArr[472] = -92;
        bArr[473] = 25;
        bArr[474] = -26;
        bArr[475] = 27;
        bArr[476] = 41;
        bArr[477] = -11;
        bArr[478] = -62;
        bArr[479] = -81;
        bArr[480] = 29;
        bArr[481] = -5;
        bArr[482] = -3;
        bArr[483] = -39;
        bArr[484] = -100;
        bArr[485] = 108;
        bArr[486] = 48;
        bArr[487] = 74;
        bArr[488] = 69;
        bArr[489] = 30;
        bArr[490] = 6;
        bArr[491] = 42;
        bArr[492] = 39;
        bArr[493] = -1;
        bArr[494] = -53;
        bArr[495] = 102;
        bArr[496] = 73;
        bArr[497] = 26;
        bArr[498] = 84;
        bArr[499] = 101;
        bArr[500] = -85;
        bArr[501] = 88;
        bArr[502] = -83;
        bArr[503] = -91;
        bArr[504] = -28;
        bArr[505] = -80;
        bArr[506] = -24;
        bArr[507] = 107;
        bArr[508] = 114;
        bArr[509] = 2;
        bArr[510] = -95;
        bArr[511] = 79;
        bArr[512] = -70;
        bArr[513] = 105;
        bArr[514] = 68;
        bArr[515] = -54;
        bArr[516] = -125;
        bArr[517] = -52;
        bArr[518] = 89;
        bArr[519] = 120;
        bArr[520] = -82;
        bArr[521] = 77;
        bArr[522] = -95;
        bArr[523] = Byte.MIN_VALUE;
        bArr[524] = -21;
        bArr[525] = 9;
        bArr[526] = -94;
        bArr[527] = -21;
        bArr[528] = 97;
        bArr[529] = 81;
        bArr[530] = 21;
        bArr[531] = 118;
        bArr[532] = 54;
        bArr[533] = 12;
        bArr[534] = 4;
        bArr[535] = -31;
        bArr[536] = 79;
        bArr[537] = 115;
        bArr[538] = 20;
        bArr[539] = 108;
        bArr[540] = 95;
        bArr[541] = 92;
        bArr[542] = -111;
        bArr[543] = 94;
        bArr[544] = 19;
        bArr[545] = 40;
        bArr[546] = -112;
        bArr[547] = -100;
        bArr[548] = -41;
        bArr[549] = 109;
        bArr[550] = 123;
        bArr[551] = 2;
        bArr[552] = 3;
        bArr[553] = 1;
        bArr[554] = 0;
        bArr[555] = 1;
        bArr[556] = -93;
        bArr[557] = 33;
        bArr[558] = 48;
        bArr[559] = 31;
        bArr[560] = 48;
        bArr[561] = 29;
        bArr[562] = 6;
        bArr[563] = 3;
        bArr[564] = 85;
        bArr[565] = 29;
        bArr[566] = 14;
        bArr[567] = 4;
        bArr[568] = 22;
        bArr[569] = 4;
        bArr[570] = 20;
        bArr[571] = -55;
        bArr[572] = -12;
        bArr[573] = -42;
        bArr[574] = 52;
        bArr[575] = -47;
        bArr[576] = -80;
        bArr[577] = -8;
        bArr[578] = 16;
        bArr[579] = 39;
        bArr[580] = 110;
        bArr[581] = 72;
        bArr[582] = -79;
        bArr[583] = -82;
        bArr[584] = -119;
        bArr[585] = 121;
        bArr[586] = 33;
        bArr[587] = -41;
        bArr[588] = 8;
        bArr[589] = -56;
        bArr[590] = 89;
        bArr[591] = 48;
        bArr[592] = 13;
        bArr[593] = 6;
        bArr[594] = 9;
        bArr[595] = 42;
        bArr[596] = -122;
        bArr[597] = 72;
        bArr[598] = -122;
        bArr[599] = -9;
        bArr[600] = 13;
        bArr[601] = 1;
        bArr[602] = 1;
        bArr[603] = 12;
        bArr[604] = 5;
        bArr[605] = 0;
        bArr[606] = 3;
        bArr[607] = -126;
        bArr[608] = 1;
        bArr[609] = 1;
        bArr[610] = 0;
        bArr[611] = -103;
        bArr[612] = -110;
        bArr[613] = 4;
        bArr[614] = -31;
        bArr[615] = -104;
        bArr[616] = 122;
        bArr[617] = 83;
        bArr[618] = -98;
        bArr[619] = 19;
        bArr[620] = -26;
        bArr[621] = 38;
        bArr[622] = -74;
        bArr[623] = 22;
        bArr[624] = -28;
        bArr[625] = -91;
        bArr[626] = 13;
        bArr[627] = 4;
        bArr[628] = -13;
        bArr[629] = -38;
        bArr[630] = 47;
        bArr[631] = 59;
        bArr[632] = 23;
        bArr[633] = 118;
        bArr[634] = -66;
        bArr[635] = 49;
        bArr[636] = 123;
        bArr[637] = -118;
        bArr[638] = 114;
        bArr[639] = 69;
        bArr[640] = 54;
        bArr[641] = 95;
        bArr[642] = -95;
        bArr[643] = 97;
        bArr[644] = 24;
        bArr[645] = 119;
        bArr[646] = -113;
        bArr[647] = 62;
        bArr[648] = 95;
        bArr[649] = -65;
        bArr[650] = 115;
        bArr[651] = 18;
        bArr[652] = 102;
        bArr[653] = Byte.MAX_VALUE;
        bArr[654] = 83;
        bArr[655] = -55;
        bArr[656] = 85;
        bArr[657] = -114;
        bArr[658] = -32;
        bArr[659] = 37;
        bArr[660] = -19;
        bArr[661] = 33;
        bArr[662] = -66;
        bArr[663] = -111;
        bArr[664] = 28;
        bArr[665] = -29;
        bArr[666] = -110;
        bArr[667] = -10;
        bArr[668] = 123;
        bArr[669] = 12;
        bArr[670] = -102;
        bArr[671] = 124;
        bArr[672] = 72;
        bArr[673] = 103;
        bArr[674] = -43;
        bArr[675] = 116;
        bArr[676] = -75;
        bArr[677] = -87;
        bArr[678] = 8;
        bArr[679] = 96;
        bArr[680] = 59;
        bArr[681] = -27;
        bArr[682] = 119;
        bArr[683] = -67;
        bArr[684] = 28;
        bArr[685] = 76;
        bArr[686] = -103;
        bArr[687] = 53;
        bArr[688] = -120;
        bArr[689] = -108;
        bArr[690] = -114;
        bArr[691] = 13;
        bArr[692] = 96;
        bArr[693] = -100;
        bArr[694] = 79;
        bArr[695] = -67;
        bArr[696] = 68;
        bArr[697] = -79;
        bArr[698] = -95;
        bArr[699] = -82;
        bArr[700] = -67;
        bArr[701] = -2;
        bArr[702] = -42;
        bArr[703] = -85;
        bArr[704] = -127;
        bArr[705] = 7;
        bArr[706] = 56;
        bArr[707] = -81;
        bArr[708] = 52;
        bArr[709] = 107;
        bArr[710] = 48;
        bArr[711] = 6;
        bArr[712] = -113;
        bArr[713] = 100;
        bArr[714] = -79;
        bArr[715] = -97;
        bArr[716] = 89;
        bArr[717] = -25;
        bArr[718] = 14;
        bArr[719] = 83;
        bArr[720] = 29;
        bArr[721] = 50;
        bArr[722] = 47;
        bArr[723] = -57;
        bArr[724] = 40;
        bArr[725] = -80;
        bArr[726] = -67;
        bArr[727] = -15;
        bArr[728] = 91;
        bArr[729] = Byte.MAX_VALUE;
        bArr[730] = -1;
        bArr[731] = -65;
        bArr[732] = 73;
        bArr[733] = 44;
        bArr[734] = -88;
        bArr[735] = -41;
        bArr[736] = 40;
        bArr[737] = -70;
        bArr[738] = -4;
        bArr[739] = 56;
        bArr[740] = -50;
        bArr[741] = 69;
        bArr[742] = 93;
        bArr[743] = -61;
        bArr[744] = -56;
        bArr[745] = -17;
        bArr[746] = -118;
        bArr[747] = 16;
        bArr[748] = -114;
        bArr[749] = 35;
        bArr[750] = -77;
        bArr[751] = 81;
        bArr[752] = -2;
        bArr[753] = 6;
        bArr[754] = 27;
        bArr[755] = -96;
        bArr[756] = 96;
        bArr[757] = -15;
        bArr[758] = 17;
        bArr[759] = -14;
        bArr[760] = -97;
        bArr[761] = -18;
        bArr[762] = 86;
        bArr[763] = 50;
        bArr[764] = 38;
        bArr[765] = -37;
        bArr[766] = -53;
        bArr[767] = -22;
        bArr[768] = -49;
        bArr[769] = -100;
        bArr[770] = 2;
        bArr[771] = 1;
        bArr[772] = 54;
        bArr[773] = -74;
        bArr[774] = 31;
        bArr[775] = -90;
        bArr[776] = 40;
        bArr[777] = -6;
        bArr[778] = 62;
        bArr[779] = 81;
        bArr[780] = 7;
        bArr[781] = -11;
        bArr[782] = -22;
        bArr[783] = -104;
        bArr[784] = 74;
        bArr[785] = 81;
        bArr[786] = 44;
        bArr[787] = -60;
        bArr[788] = 120;
        bArr[789] = -119;
        bArr[790] = -97;
        bArr[791] = -91;
        bArr[792] = -88;
        bArr[793] = 26;
        bArr[794] = -98;
        bArr[795] = 59;
        bArr[796] = 122;
        bArr[797] = -53;
        bArr[798] = -36;
        bArr[799] = -117;
        bArr[800] = -58;
        bArr[801] = -10;
        bArr[802] = Byte.MAX_VALUE;
        bArr[803] = -60;
        bArr[804] = 39;
        bArr[805] = -52;
        bArr[806] = -77;
        bArr[807] = -15;
        bArr[808] = 11;
        bArr[809] = -71;
        bArr[810] = 15;
        bArr[811] = -24;
        bArr[812] = 33;
        bArr[813] = -27;
        bArr[814] = -120;
        bArr[815] = 72;
        bArr[816] = Byte.MIN_VALUE;
        bArr[817] = -65;
        bArr[818] = 7;
        bArr[819] = 100;
        bArr[820] = -27;
        bArr[821] = 20;
        bArr[822] = -115;
        bArr[823] = -62;
        bArr[824] = -115;
        bArr[825] = -39;
        bArr[826] = -88;
        bArr[827] = 22;
        bArr[828] = 27;
        bArr[829] = 102;
        bArr[830] = 9;
        bArr[831] = -46;
        bArr[832] = 49;
        bArr[833] = -125;
        bArr[834] = -44;
        bArr[835] = 100;
        bArr[836] = -44;
        bArr[837] = -53;
        bArr[838] = 95;
        bArr[839] = -52;
        bArr[840] = 119;
        bArr[841] = -76;
        bArr[842] = 93;
        bArr[843] = -49;
        bArr[844] = -42;
        bArr[845] = -112;
        bArr[846] = 118;
        bArr[847] = 34;
        bArr[848] = 83;
        bArr[849] = -14;
        bArr[850] = -123;
        bArr[851] = -18;
        bArr[852] = 101;
        bArr[853] = 46;
        bArr[854] = 27;
        bArr[855] = -19;
        bArr[856] = 28;
        bArr[857] = 96;
        bArr[858] = 101;
        bArr[859] = -117;
        bArr[860] = 64;
        bArr[861] = 119;
        bArr[862] = 43;
        bArr[863] = -126;
        bArr[864] = 121;
        bArr[865] = 89;
        bArr[866] = 26;
        return new Signature[]{new Signature(bArr)};
    }

    @Override // android.content.pm.PackageManager
    public PackageInfo getPackageInfo(String str, int i) throws PackageManager.NameNotFoundException {
        PackageInfo packageInfo;
        try {
            packageInfo = this.real.getPackageInfo(MY, i);
        } catch (PackageManager.NameNotFoundException e) {
            try {
                Application currentApplication = currentApplication();
                if (currentApplication != null) {
                    packageInfo = this.real.getPackageInfo(currentApplication.getPackageName(), i);
                }
            } catch (Throwable th) { if (th instanceof VirtualMachineError || th instanceof ThreadDeath) throw (Error) th;
            }
            try {
                packageInfo = new PackageInfo();
            } catch (Throwable th2) { if (th2 instanceof VirtualMachineError || th2 instanceof ThreadDeath) throw (Error) th2;
                packageInfo = null;
            }
        }
        if (packageInfo == null) {
            packageInfo = new PackageInfo();
        }
        packageInfo.packageName = OFF;
        if (packageInfo.applicationInfo != null) {
            packageInfo.applicationInfo.packageName = OFF;
        }
        try {
            packageInfo.signatures = officialSign();
        } catch (Throwable unused) { if (unused instanceof VirtualMachineError || unused instanceof ThreadDeath) throw (Error) unused;
        }
        return packageInfo;
    }

    public FakePm(PackageManager packageManager) {
        this.real = packageManager;
    }

    @Override // android.content.pm.PackageManager
    public PackageInfo getPackageInfo(VersionedPackage versionedPackage, int i) {
        try {
            return this.real.getPackageInfo(versionedPackage, i);
        } catch (Exception e) {
            try {
                return getPackageInfo(versionedPackage.getPackageName(), i);
            } catch (Exception e2) {
                PackageInfo pi = new PackageInfo();
                pi.packageName = OFF;
                return pi;
            }
        }
    }

    @Override // android.content.pm.PackageManager
    public String[] currentToCanonicalPackageNames(String[] strArr) {
        try {
            return this.real.currentToCanonicalPackageNames(strArr);
        } catch (Exception e) {
            return new String[0];
        }
    }

    @Override // android.content.pm.PackageManager
    public String[] canonicalToCurrentPackageNames(String[] strArr) {
        try {
            return this.real.canonicalToCurrentPackageNames(strArr);
        } catch (Exception e) {
            return new String[0];
        }
    }

    @Override // android.content.pm.PackageManager
    public Intent getLaunchIntentForPackage(String str) {
        try {
            return this.real.getLaunchIntentForPackage(str);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public Intent getLeanbackLaunchIntentForPackage(String str) {
        try {
            return this.real.getLeanbackLaunchIntentForPackage(str);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public int[] getPackageGids(String str) {
        try {
            return this.real.getPackageGids(str);
        } catch (Exception e) {
            return new int[0];
        }
    }

    @Override // android.content.pm.PackageManager
    public int[] getPackageGids(String str, int i) {
        try {
            return this.real.getPackageGids(str, i);
        } catch (Exception e) {
            return new int[0];
        }
    }

    @Override // android.content.pm.PackageManager
    public int getPackageUid(String str, int i) {
        try {
            return this.real.getPackageUid(str, i);
        } catch (Exception e) {
            return 0;
        }
    }

    @Override // android.content.pm.PackageManager
    public PermissionInfo getPermissionInfo(String str, int i) {
        try {
            return this.real.getPermissionInfo(str, i);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public List<PermissionInfo> queryPermissionsByGroup(String str, int i) {
        try {
            return this.real.queryPermissionsByGroup(str, i);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public PermissionGroupInfo getPermissionGroupInfo(String str, int i) {
        try {
            return this.real.getPermissionGroupInfo(str, i);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public List<PermissionGroupInfo> getAllPermissionGroups(int i) {
        try {
            return this.real.getAllPermissionGroups(i);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public ApplicationInfo getApplicationInfo(String str, int i) {
        try {
            return this.real.getApplicationInfo(str, i);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public ActivityInfo getActivityInfo(ComponentName componentName, int i) {
        try {
            return this.real.getActivityInfo(componentName, i);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public ActivityInfo getReceiverInfo(ComponentName componentName, int i) {
        try {
            return this.real.getReceiverInfo(componentName, i);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public ServiceInfo getServiceInfo(ComponentName componentName, int i) {
        try {
            return this.real.getServiceInfo(componentName, i);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public ProviderInfo getProviderInfo(ComponentName componentName, int i) {
        try {
            return this.real.getProviderInfo(componentName, i);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public List<PackageInfo> getInstalledPackages(int i) {
        try {
            return this.real.getInstalledPackages(i);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public List<PackageInfo> getPackagesHoldingPermissions(String[] strArr, int i) {
        try {
            return this.real.getPackagesHoldingPermissions(strArr, i);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public int checkPermission(String str, String str2) {
        try {
            return this.real.checkPermission(str, str2);
        } catch (Exception e) {
            return 0;
        }
    }

    @Override // android.content.pm.PackageManager
    public boolean isPermissionRevokedByPolicy(String str, String str2) {
        try {
            return this.real.isPermissionRevokedByPolicy(str, str2);
        } catch (Exception e) {
            return false;
        }
    }

    @Override // android.content.pm.PackageManager
    public boolean addPermission(PermissionInfo permissionInfo) {
        try {
            return this.real.addPermission(permissionInfo);
        } catch (Exception e) {
            return false;
        }
    }

    @Override // android.content.pm.PackageManager
    public boolean addPermissionAsync(PermissionInfo permissionInfo) {
        try {
            return this.real.addPermissionAsync(permissionInfo);
        } catch (Exception e) {
            return false;
        }
    }

    @Override // android.content.pm.PackageManager
    public void removePermission(String str) {
        try {
            this.real.removePermission(str);
        } catch (Exception e) {
        }
    }

    @Override // android.content.pm.PackageManager
    public int checkSignatures(String str, String str2) {
        try {
            return this.real.checkSignatures(str, str2);
        } catch (Exception e) {
            return 0;
        }
    }

    @Override // android.content.pm.PackageManager
    public int checkSignatures(int i, int i2) {
        try {
            return this.real.checkSignatures(i, i2);
        } catch (Exception e) {
            return 0;
        }
    }

    @Override // android.content.pm.PackageManager
    public String[] getPackagesForUid(int i) {
        try {
            return this.real.getPackagesForUid(i);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public String getNameForUid(int i) {
        try {
            return this.real.getNameForUid(i);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public List<ApplicationInfo> getInstalledApplications(int i) {
        try {
            return this.real.getInstalledApplications(i);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public boolean isInstantApp() {
        try {
            return this.real.isInstantApp();
        } catch (Exception e) {
            return false;
        }
    }

    @Override // android.content.pm.PackageManager
    public boolean isInstantApp(String str) {
        try {
            return this.real.isInstantApp(str);
        } catch (Exception e) {
            return false;
        }
    }

    @Override // android.content.pm.PackageManager
    public int getInstantAppCookieMaxBytes() {
        try {
            return this.real.getInstantAppCookieMaxBytes();
        } catch (Exception e) {
            return 0;
        }
    }

    @Override // android.content.pm.PackageManager
    public byte[] getInstantAppCookie() {
        try {
            return this.real.getInstantAppCookie();
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public void clearInstantAppCookie() {
        try {
            this.real.clearInstantAppCookie();
        } catch (Exception e) {
        }
    }

    @Override // android.content.pm.PackageManager
    public void updateInstantAppCookie(byte[] bArr) {
        try {
            this.real.updateInstantAppCookie(bArr);
        } catch (Exception e) {
        }
    }

    @Override // android.content.pm.PackageManager
    public String[] getSystemSharedLibraryNames() {
        try {
            return this.real.getSystemSharedLibraryNames();
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public List<SharedLibraryInfo> getSharedLibraries(int i) {
        try {
            return this.real.getSharedLibraries(i);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public ChangedPackages getChangedPackages(int i) {
        try {
            return this.real.getChangedPackages(i);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public FeatureInfo[] getSystemAvailableFeatures() {
        try {
            return this.real.getSystemAvailableFeatures();
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public boolean hasSystemFeature(String str) {
        try {
            return this.real.hasSystemFeature(str);
        } catch (Exception e) {
            return false;
        }
    }

    @Override // android.content.pm.PackageManager
    public boolean hasSystemFeature(String str, int i) {
        try {
            return this.real.hasSystemFeature(str, i);
        } catch (Exception e) {
            return false;
        }
    }

    @Override // android.content.pm.PackageManager
    public ResolveInfo resolveActivity(Intent intent, int i) {
        try {
            return this.real.resolveActivity(intent, i);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public List<ResolveInfo> queryIntentActivities(Intent intent, int i) {
        try {
            return this.real.queryIntentActivities(intent, i);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public List<ResolveInfo> queryIntentActivityOptions(ComponentName componentName, Intent[] intentArr, Intent intent, int i) {
        try {
            return this.real.queryIntentActivityOptions(componentName, intentArr, intent, i);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public List<ResolveInfo> queryBroadcastReceivers(Intent intent, int i) {
        try {
            return this.real.queryBroadcastReceivers(intent, i);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public ResolveInfo resolveService(Intent intent, int i) {
        try {
            return this.real.resolveService(intent, i);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public List<ResolveInfo> queryIntentServices(Intent intent, int i) {
        try {
            return this.real.queryIntentServices(intent, i);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public List<ResolveInfo> queryIntentContentProviders(Intent intent, int i) {
        try {
            return this.real.queryIntentContentProviders(intent, i);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public ProviderInfo resolveContentProvider(String str, int i) {
        try {
            return this.real.resolveContentProvider(str, i);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public List<ProviderInfo> queryContentProviders(String str, int i, int i2) {
        try {
            return this.real.queryContentProviders(str, i, i2);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public InstrumentationInfo getInstrumentationInfo(ComponentName componentName, int i) {
        try {
            return this.real.getInstrumentationInfo(componentName, i);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public List<InstrumentationInfo> queryInstrumentation(String str, int i) {
        try {
            return this.real.queryInstrumentation(str, i);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public Drawable getDrawable(String str, int i, ApplicationInfo applicationInfo) {
        try {
            return this.real.getDrawable(str, i, applicationInfo);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public Drawable getActivityIcon(ComponentName componentName) {
        try {
            return this.real.getActivityIcon(componentName);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public Drawable getActivityIcon(Intent intent) {
        try {
            return this.real.getActivityIcon(intent);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public Drawable getActivityBanner(ComponentName componentName) {
        try {
            return this.real.getActivityBanner(componentName);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public Drawable getActivityBanner(Intent intent) {
        try {
            return this.real.getActivityBanner(intent);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public Drawable getDefaultActivityIcon() {
        try {
            return this.real.getDefaultActivityIcon();
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public Drawable getApplicationIcon(ApplicationInfo applicationInfo) {
        try {
            return this.real.getApplicationIcon(applicationInfo);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public Drawable getApplicationIcon(String str) {
        try {
            return this.real.getApplicationIcon(str);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public Drawable getApplicationBanner(ApplicationInfo applicationInfo) {
        try {
            return this.real.getApplicationBanner(applicationInfo);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public Drawable getApplicationBanner(String str) {
        try {
            return this.real.getApplicationBanner(str);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public Drawable getActivityLogo(ComponentName componentName) {
        try {
            return this.real.getActivityLogo(componentName);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public Drawable getActivityLogo(Intent intent) {
        try {
            return this.real.getActivityLogo(intent);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public Drawable getApplicationLogo(ApplicationInfo applicationInfo) {
        try {
            return this.real.getApplicationLogo(applicationInfo);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public Drawable getApplicationLogo(String str) {
        try {
            return this.real.getApplicationLogo(str);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public Drawable getUserBadgedIcon(Drawable drawable, UserHandle userHandle) {
        try {
            return this.real.getUserBadgedIcon(drawable, userHandle);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public Drawable getUserBadgedDrawableForDensity(Drawable drawable, UserHandle userHandle, Rect rect, int i) {
        try {
            return this.real.getUserBadgedDrawableForDensity(drawable, userHandle, rect, i);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public CharSequence getUserBadgedLabel(CharSequence charSequence, UserHandle userHandle) {
        try {
            return this.real.getUserBadgedLabel(charSequence, userHandle);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public CharSequence getText(String str, int i, ApplicationInfo applicationInfo) {
        try {
            return this.real.getText(str, i, applicationInfo);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public XmlResourceParser getXml(String str, int i, ApplicationInfo applicationInfo) {
        try {
            return this.real.getXml(str, i, applicationInfo);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public CharSequence getApplicationLabel(ApplicationInfo applicationInfo) {
        try {
            return this.real.getApplicationLabel(applicationInfo);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public Resources getResourcesForActivity(ComponentName componentName) {
        try {
            return this.real.getResourcesForActivity(componentName);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public Resources getResourcesForApplication(ApplicationInfo applicationInfo) {
        try {
            return this.real.getResourcesForApplication(applicationInfo);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public Resources getResourcesForApplication(String str) {
        try {
            return this.real.getResourcesForApplication(str);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public void verifyPendingInstall(int i, int i2) {
        try {
            this.real.verifyPendingInstall(i, i2);
        } catch (Exception e) {
        }
    }

    @Override // android.content.pm.PackageManager
    public void extendVerificationTimeout(int i, int i2, long j) {
        try {
            this.real.extendVerificationTimeout(i, i2, j);
        } catch (Exception e) {
        }
    }

    @Override // android.content.pm.PackageManager
    public void setInstallerPackageName(String str, String str2) {
        try {
            this.real.setInstallerPackageName(str, str2);
        } catch (Exception e) {
        }
    }

    @Override // android.content.pm.PackageManager
    public String getInstallerPackageName(String str) {
        try {
            return this.real.getInstallerPackageName(str);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public void addPackageToPreferred(String str) {
        try {
            this.real.addPackageToPreferred(str);
        } catch (Exception e) {
        }
    }

    @Override // android.content.pm.PackageManager
    public void removePackageFromPreferred(String str) {
        try {
            this.real.removePackageFromPreferred(str);
        } catch (Exception e) {
        }
    }

    @Override // android.content.pm.PackageManager
    public List<PackageInfo> getPreferredPackages(int i) {
        try {
            return this.real.getPreferredPackages(i);
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public void addPreferredActivity(IntentFilter intentFilter, int i, ComponentName[] componentNameArr, ComponentName componentName) {
        try {
            this.real.addPreferredActivity(intentFilter, i, componentNameArr, componentName);
        } catch (Exception e) {
        }
    }

    @Override // android.content.pm.PackageManager
    public void clearPackagePreferredActivities(String str) {
        try {
            this.real.clearPackagePreferredActivities(str);
        } catch (Exception e) {
        }
    }

    @Override // android.content.pm.PackageManager
    public int getPreferredActivities(List<IntentFilter> list, List<ComponentName> list2, String str) {
        try {
            return this.real.getPreferredActivities(list, list2, str);
        } catch (Exception e) {
            return 0;
        }
    }

    @Override // android.content.pm.PackageManager
    public void setComponentEnabledSetting(ComponentName componentName, int i, int i2) {
        try {
            this.real.setComponentEnabledSetting(componentName, i, i2);
        } catch (Exception e) {
        }
    }

    @Override // android.content.pm.PackageManager
    public int getComponentEnabledSetting(ComponentName componentName) {
        try {
            return this.real.getComponentEnabledSetting(componentName);
        } catch (Exception e) {
            return 0;
        }
    }

    @Override // android.content.pm.PackageManager
    public void setApplicationEnabledSetting(String str, int i, int i2) {
        try {
            this.real.setApplicationEnabledSetting(str, i, i2);
        } catch (Exception e) {
        }
    }

    @Override // android.content.pm.PackageManager
    public int getApplicationEnabledSetting(String str) {
        try {
            return this.real.getApplicationEnabledSetting(str);
        } catch (Exception e) {
            return 0;
        }
    }

    @Override // android.content.pm.PackageManager
    public boolean isSafeMode() {
        try {
            return this.real.isSafeMode();
        } catch (Exception e) {
            return false;
        }
    }

    @Override // android.content.pm.PackageManager
    public void setApplicationCategoryHint(String str, int i) {
        try {
            this.real.setApplicationCategoryHint(str, i);
        } catch (Exception e) {
        }
    }

    @Override // android.content.pm.PackageManager
    public PackageInstaller getPackageInstaller() {
        try {
            return this.real.getPackageInstaller();
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.content.pm.PackageManager
    public boolean canRequestPackageInstalls() {
        try {
            return this.real.canRequestPackageInstalls();
        } catch (Exception e) {
            return false;
        }
    }

    private static Application currentApplication() {
        try {
            Class<?> at = Class.forName("android.app.ActivityThread");
            java.lang.reflect.Method m = at.getMethod("currentApplication");
            return (Application) m.invoke(null);
        } catch (Throwable t) { if (t instanceof VirtualMachineError || t instanceof ThreadDeath) throw (Error) t;
            return null;
        }
    }
}

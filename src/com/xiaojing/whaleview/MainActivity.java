package com.xiaojing.whaleview;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipboardManager;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/** 鲸看 WhaleView · Clean Web. Better Experience. */
@SuppressLint("SetJavaScriptEnabled")
public class MainActivity extends Activity {
    private static final String HOME = "file:///android_asset/start.html";
    private static final String UA_MOBILE =
        "Mozilla/5.0 (Linux; Android 16) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36";
    private static final String UA_DESKTOP =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36";

    private static final int C_TEXT = 0xFFFFFFFF, C_SUB = 0xA6FFFFFF, C_ACCENT = 0xFF4DA3FF,
        C_CARD = 0x24FFFFFF, C_OK = 0xFF6EE7B7;

    private float dp;
    private SharedPreferences sp;
    private WebView web;
    private EditText address;
    private FrameLayout root, overlay;
    private TextView statusBar;
    private float speed = 1f;
    private int fontSize = 17;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        dp = getResources().getDisplayMetrics().density;
        sp = getSharedPreferences("whaleview", MODE_PRIVATE);

        root = new FrameLayout(this);
        root.addView(new AuroraView(this), new FrameLayout.LayoutParams(-1, -1));

        buildWeb(root);
        buildTopBar(root);
        buildBottomBar(root);

        setContentView(root);
        web.loadUrl(sp.getString("lastUrl", HOME));
        if (!sp.getBoolean("introDone", false)) showIntro();
    }

    // ---------------- 基础 UI ----------------
    private int d(float v) { return (int) (v * dp); }

    private GradientDrawable glass(int fill, int stroke, int radius, boolean border) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(radius);
        if (border) g.setStroke(Math.max(1, d(1)), stroke);
        return g;
    }

    private void buildWeb(FrameLayout parent) {
        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setUserAgentString(sp.getBoolean("desktopUA", false) ? UA_DESKTOP : UA_MOBILE);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true);

        web.setWebViewClient(new WebViewClient() {
            @Override public void onPageFinished(WebView v, String url) {
                if (address != null && url != null) address.setText(url);
                injectAll();
                rememberVisit(url);
            }
        });
        web.setWebChromeClient(new WebChromeClient());
        web.setDownloadListener(new android.webkit.DownloadListener() {
            @Override public void onDownloadStart(String url, String ua, String cd, String mime, long len) {
                startDownload(url, cd, mime, len);
            }
        });
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-1, -1);
        lp.topMargin = d(52);
        lp.bottomMargin = d(60);
        parent.addView(web, lp);
    }

    private void buildTopBar(FrameLayout parent) {
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setBackgroundColor(0xF20A1220);
        top.setPadding(d(8), d(6), d(8), d(6));

        address = new EditText(this);
        address.setTextSize(12);
        address.setTextColor(C_TEXT);
        address.setSingleLine(true);
        address.setText(HOME);
        address.setBackground(glass(0x1FFFFFFF, 0, d(14), false));
        address.setPadding(d(12), d(8), d(12), d(8));
        top.addView(address, new LinearLayout.LayoutParams(0, -2, 1f));

        Button go = new Button(this);
        go.setText("→");
        go.setAllCaps(false);
        go.setTextColor(0xFF08111E);
        go.setBackground(glass(C_ACCENT, 0, d(14), false));
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(d(48), d(38));
        glp.leftMargin = d(6);
        top.addView(go, glp);
        go.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                String u = address.getText().toString().trim();
                if (!u.startsWith("http") && !u.startsWith("file:")) u = "https://" + u;
                web.loadUrl(u);
            }
        });
        FrameLayout.LayoutParams tlp = new FrameLayout.LayoutParams(-1, d(52));
        tlp.gravity = Gravity.TOP;
        parent.addView(top, tlp);
    }

    private void buildBottomBar(FrameLayout parent) {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackgroundColor(0xF20A1220);
        bar.setPadding(d(6), d(6), d(6), d(8));
        String[] names = {"浏览", "功能", "设置", "关于"};
        for (int i = 0; i < names.length; i++) {
            final int idx = i;
            TextView t = new TextView(this);
            t.setText(names[i]);
            t.setTextSize(13);
            t.setGravity(Gravity.CENTER);
            t.setTextColor(i == 0 ? C_ACCENT : C_SUB);
            t.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if (idx == 0) closeOverlay();
                    else if (idx == 1) showFeatures();
                    else if (idx == 2) showSettings();
                    else showAbout();
                }
            });
            bar.addView(t, new LinearLayout.LayoutParams(0, -1, 1f));
        }
        FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(-1, d(60));
        blp.gravity = Gravity.BOTTOM;
        parent.addView(bar, blp);
    }

    /** 分步引导（每次只讲一件事，可跳过） */
    private void showIntro() {
        final String[][] steps = {
            {"欢迎用鲸看", "顶部地址栏输入网址或搜索，下面「功能」里有四大能力。", "开始"},
            {"视频播放", "「功能 → 视频播放增强」：0.5x~4x 倍速，按站点记住；双击视频快进/快退 10 秒。", "下一个"},
            {"元素隐藏", "长按网页 → 点广告/弹窗元素 → 确认隐藏，规则按站点记住，可导出分享。", "下一个"},
            {"阅读与 AI", "「极简阅读模式」提正文、导 TXT/PDF；「AI 助手」填自己的接口，一键总结/翻译。", "知道了"},
        };
        final int[] i = {0};
        final AlertDialog[] dlg = new AlertDialog[1];
        Runnable show = new Runnable() {
            @Override public void run() {
                if (i[0] >= steps.length) { sp.edit().putBoolean("introDone", true).apply(); return; }
                String[] st = steps[i[0]];
                dlg[0] = new AlertDialog.Builder(MainActivity.this)
                    .setTitle(st[0]).setMessage(st[1])
                    .setPositiveButton(st[2], new DialogInterface.OnClickListener() {
                        @Override public void onClick(DialogInterface d, int w) {
                            i[0]++;
                            if (i[0] >= steps.length) sp.edit().putBoolean("introDone", true).apply();
                            else new android.os.Handler(android.os.Looper.getMainLooper()).post(new Runnable() {
                                @Override public void run() { showIntro(); }
                            });
                        }
                    })
                    .setNegativeButton(i[0] == 0 ? "跳过" : null, new DialogInterface.OnClickListener() {
                        @Override public void onClick(DialogInterface d, int w) { sp.edit().putBoolean("introDone", true).apply(); }
                    }).show();
            }
        };
        show.run();
    }

    // ---------------- 面板 ----------------
    private FrameLayout panel(String title, String sub) {
        closeOverlay();
        overlay = new FrameLayout(this);
        overlay.setBackgroundColor(0xE6080E18);
        root.addView(overlay, new FrameLayout.LayoutParams(-1, -1));

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(d(16), d(20), d(16), d(24));
        sv.addView(col);

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView t = new TextView(this);
        t.setText(title);
        t.setTextColor(C_TEXT);
        t.setTextSize(22);
        t.setTypeface(t.getTypeface(), Typeface.BOLD);
        head.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView close = new TextView(this);
        close.setText("关闭");
        close.setTextSize(12);
        close.setTextColor(C_ACCENT);
        close.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { closeOverlay(); }
        });
        head.addView(close);
        col.addView(head);
        if (sub != null && !sub.isEmpty()) {
            TextView s = new TextView(this);
            s.setText(sub);
            s.setTextColor(C_SUB);
            s.setTextSize(12);
            s.setPadding(0, d(4), 0, d(10));
            col.addView(s);
        }
        overlay.addView(sv, new FrameLayout.LayoutParams(-1, -1));
        overlay.setTag(col);
        return overlay;
    }

    private LinearLayout panelCol() { return (LinearLayout) overlay.getTag(); }

    private void closeOverlay() {
        if (overlay != null) {
            root.removeView(overlay);
            overlay = null;
        }
    }

    private LinearLayout card(LinearLayout parent, String title) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(d(16), d(14), d(16), d(14));
        c.setBackground(glass(C_CARD, 0x26FFFFFF, d(20), true));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = d(10);
        parent.addView(c, p);
        if (title != null) {
            TextView t = new TextView(this);
            t.setText(title);
            t.setTextColor(C_ACCENT);
            t.setTextSize(12);
            t.setPadding(0, 0, 0, d(6));
            c.addView(t);
        }
        return c;
    }

    private Button row(LinearLayout parent, String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(13);
        b.setTextColor(C_TEXT);
        b.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        b.setPadding(d(14), 0, d(14), 0);
        b.setBackground(glass(0x12FFFFFF, 0, d(14), false));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, d(44));
        p.topMargin = d(6);
        parent.addView(b, p);
        return b;
    }

    private Button primary(LinearLayout parent, String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(14);
        b.setTextColor(0xFF08111E);
        b.setBackground(glass(C_ACCENT, 0x66FFFFFF, d(20), true));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, d(46));
        p.topMargin = d(10);
        parent.addView(b, p);
        return b;
    }

    private TextView note(LinearLayout parent, String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(C_SUB);
        t.setTextSize(12);
        t.setLineSpacing(d(3), 1.15f);
        t.setPadding(0, d(4), 0, d(2));
        parent.addView(t);
        return t;
    }

    private EditText field(LinearLayout parent, String hint, String value, boolean number) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setText(value);
        e.setTextColor(C_TEXT);
        e.setHintTextColor(0x88FFFFFF);
        e.setTextSize(13);
        e.setInputType(number ? InputType.TYPE_CLASS_NUMBER : InputType.TYPE_CLASS_TEXT);
        e.setBackground(glass(0x1FFFFFFF, 0x33FFFFFF, d(12), true));
        e.setPadding(d(12), d(9), d(12), d(9));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = d(6);
        parent.addView(e, p);
        return e;
    }

    // ---------------- 首页：四大功能 ----------------
    private void showFeatures() {
        panel("功能", "鲸看 V1.0 · 干净、可调、不折腾");
        LinearLayout col = panelCol();
        LinearLayout grid1 = new LinearLayout(this);
        grid1.setOrientation(LinearLayout.HORIZONTAL);
        grid1.addView(featureCard("视频播放增强", "倍速 · 全屏 · 媒体", new View.OnClickListener() {
            @Override public void onClick(View v) { showVideo(); }
        }), lpGrid());
        grid1.addView(featureCard("智能元素隐藏", "点选隐藏 · 记住规则", new View.OnClickListener() {
            @Override public void onClick(View v) { showHide(); }
        }), lpGrid());
        LinearLayout.LayoutParams g1p = new LinearLayout.LayoutParams(-1, -2);
        g1p.topMargin = d(10);
        col.addView(grid1, g1p);

        LinearLayout grid2 = new LinearLayout(this);
        grid2.setOrientation(LinearLayout.HORIZONTAL);
        grid2.addView(featureCard("AI 助手", "网页总结 · 翻译", new View.OnClickListener() {
            @Override public void onClick(View v) { showAi(); }
        }), lpGrid());
        grid2.addView(featureCard("极简阅读模式", "正文提取 · 导出", new View.OnClickListener() {
            @Override public void onClick(View v) { showRead(); }
        }), lpGrid());
        LinearLayout.LayoutParams g2p = new LinearLayout.LayoutParams(-1, -2);
        g2p.topMargin = d(10);
        col.addView(grid2, g2p);

        LinearLayout grid3 = new LinearLayout(this);
        grid3.setOrientation(LinearLayout.HORIZONTAL);
        grid3.addView(featureCard("收藏与历史", "分类 · 搜索 · 导入", new View.OnClickListener() {
            @Override public void onClick(View v) { showMarks(); }
        }), lpGrid());
        grid3.addView(featureCard("字幕 / 文案", "提取 · 复制 · AI 总结", new View.OnClickListener() {
            @Override public void onClick(View v) { subtitleTool(); }
        }), lpGrid());
        LinearLayout.LayoutParams g3p = new LinearLayout.LayoutParams(-1, -2);
        g3p.topMargin = d(10);
        col.addView(grid3, g3p);

        LinearLayout grid4 = new LinearLayout(this);
        grid4.setOrientation(LinearLayout.HORIZONTAL);
        grid4.addView(featureCard("下载管理器", "网页文件 · 下载记录", new View.OnClickListener() {
            @Override public void onClick(View v) { showDownloads(); }
        }), lpGrid());
        grid4.addView(featureCard("隐私控制中心", "清记录 · 看本地数据", new View.OnClickListener() {
            @Override public void onClick(View v) { showSettings(); }
        }), lpGrid());
        LinearLayout.LayoutParams g4p = new LinearLayout.LayoutParams(-1, -2);
        g4p.topMargin = d(10);
        col.addView(grid4, g4p);
    }

    private LinearLayout.LayoutParams lpGrid() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, d(112), 1f);
        p.leftMargin = d(4);
        p.rightMargin = d(4);
        return p;
    }

    private View featureCard(String title, String desc, View.OnClickListener l) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(d(14), d(14), d(14), d(12));
        c.setBackground(glass(C_CARD, 0x2EFFFFFF, d(18), true));
        TextView t = new TextView(this);
        t.setText(title);
        t.setTextColor(C_TEXT);
        t.setTextSize(14);
        t.setTypeface(t.getTypeface(), Typeface.BOLD);
        c.addView(t);
        TextView s = new TextView(this);
        s.setText(desc);
        s.setTextColor(C_SUB);
        s.setTextSize(11);
        s.setPadding(0, d(6), 0, 0);
        c.addView(s);
        c.setOnClickListener(l);
        return c;
    }

    // ---------------- 01 视频增强 ----------------
    private void showVideo() {
        panel("视频播放增强", "识别当前页播放器 · 倍速/全屏/媒体");
        LinearLayout col = panelCol();
        LinearLayout c1 = card(col, "倍速（按站点记忆）");
        LinearLayout rowBtns = new LinearLayout(this);
        rowBtns.setOrientation(LinearLayout.HORIZONTAL);
        final float[] speeds = {0.5f, 1f, 1.5f, 2f, 3f, 4f};
        for (final float s : speeds) {
            Button b = new Button(this);
            b.setText(s + "x");
            b.setAllCaps(false);
            b.setTextSize(11);
            b.setTextColor(C_TEXT);
            b.setBackground(glass(0x1FFFFFFF, 0, d(12), false));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, d(38), 1f);
            p.leftMargin = d(2); p.rightMargin = d(2);
            rowBtns.addView(b, p);
            b.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    speed = s;
                    applySpeed();
                    sp.edit().putFloat("speed_" + host(), s).apply();
                    toast("已设 " + s + "x（本站记住）");
                }
            });
        }
        c1.addView(rowBtns);
        row(c1, "全屏播放（网页原生）").setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { js("(function(){var v=document.querySelector('video');if(v&&v.requestFullscreen)v.requestFullscreen();})();"); }
        });
        row(c1, "保持屏幕常亮（后台听）").setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                boolean on = !sp.getBoolean("keepOn", false);
                sp.edit().putBoolean("keepOn", on).apply();
                web.setKeepScreenOn(on);
                toast(on ? "已常亮（听完记得关）" : "已恢复");
            }
        });
        row(c1, "画中画（小窗看视频）").setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (android.os.Build.VERSION.SDK_INT < 26) { toast("系统版本过低，不支持画中画"); return; }
                try {
                    android.app.PictureInPictureParams.Builder pb = new android.app.PictureInPictureParams.Builder();
                    pb.setAspectRatio(new android.util.Rational(16, 9));
                    enterPictureInPictureMode(pb.build());
                    closeOverlay();
                } catch (Throwable t) { toast("进入画中画失败：" + t); }
            }
        });
        row(c1, "媒体列表（视频/图片）").setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { mediaList(); }
        });
        note(c1, "提示：部分网站的播放器在 iframe 里，倍速可能不生效。");
    }

    // ---------------- 02 元素隐藏 ----------------
    private void showHide() {
        panel("智能元素隐藏", "长按点选网页元素 · 按站点记住");
        LinearLayout col = panelCol();
        LinearLayout c1 = card(col, "当前站点：" + (host().isEmpty() ? "（未打开网页）" : host()));
        primary(c1, "进入点选隐藏模式").setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { startPicker(); closeOverlay(); }
        });
        row(c1, "查看本站规则").setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { listRules(); }
        });
        row(c1, "导出全部规则（复制）").setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                cm.setPrimaryClip(android.content.ClipData.newPlainText("rules", sp.getString("rules", "{}")));
                toast("规则已复制");
            }
        });
        row(c1, "导入规则（粘贴）").setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { importRules(); }
        });
        row(c1, "清空自定义规则").setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                sp.edit().putString("rules", "{}").apply();
                web.reload();
                toast("已清空");
            }
        });
        note(c1, "用法：长按页面 → 元素高亮 → 点一下 → 确认隐藏。规则只作用于该网站。");
    }

    // ---------------- 收藏 / 历史 ----------------
    private void showMarks() {
        panel("收藏与历史", "分类 · 搜索 · 导入导出");
        LinearLayout col = panelCol();
        LinearLayout c1 = card(col, "收藏当前页");
        final EditText cat = field(c1, "分类（如：教程 / 视频 / 待读）", "", false);
        row(c1, "收藏当前页面").setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                final String category = cat.getText().toString().trim();
                captureCover(new Callback() {
                    @Override public void done(String cover) {
                        try {
                            org.json.JSONArray arr = new org.json.JSONArray(sp.getString("marks", "[]"));
                            org.json.JSONObject o = new org.json.JSONObject();
                            o.put("t", web.getTitle() == null ? web.getUrl() : web.getTitle());
                            o.put("u", web.getUrl());
                            o.put("c", category);
                            o.put("img", cover == null ? "" : cover);
                            o.put("at", System.currentTimeMillis());
                            arr.put(o);
                            sp.edit().putString("marks", arr.toString()).apply();
                            toast("已收藏（" + arr.length() + "）" + (cover.isEmpty() ? "" : " 含封面"));
                        } catch (Throwable t) { toast("收藏失败"); }
                    }
                });
            }
        });
        final EditText search = field(c1, "搜索收藏…", "", false);
        row(c1, "查看 / 搜索收藏").setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { listMarks(search.getText().toString().trim()); }
        });
        row(c1, "导出收藏（复制 JSON）").setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                cm.setPrimaryClip(android.content.ClipData.newPlainText("marks", sp.getString("marks", "[]")));
                toast("已复制");
            }
        });
        row(c1, "导入收藏（粘贴 JSON）").setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { importMarks(); }
        });
        LinearLayout c2 = card(col, "历史");
        row(c2, "查看历史").setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { listHistory(); }
        });
        row(c2, "清空历史").setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { sp.edit().putString("history", "[]").apply(); toast("已清空"); }
        });
    }

    /** 抓当前页封面（og:image 或第一张大图） */
    private void captureCover(final Callback cb) {
        web.evaluateJavascript("(function(){try{"
            + "var m=document.querySelector('meta[property=\"og:image\"]');"
            + "var u=m&&m.content?m.content:'';"
            + "if(!u){var ims=document.querySelectorAll('img');"
            + "for(var i=0;i<ims.length;i++){var s=ims[i].currentSrc||ims[i].src||'';if(s&&(s.indexOf('http')===0)){u=s;break;}}}"
            + "return u||'';}catch(e){return '';}})();",
            new android.webkit.ValueCallback<String>() {
                @Override public void onReceiveValue(String value) {
                    String u = value == null ? "" : value;
                    if (u.startsWith("\"") && u.endsWith("\"")) u = u.substring(1, u.length() - 1);
                    cb.done(u);
                }
            });
    }

    public interface Callback { void done(String cover); }

    private void listMarks(String kw) {
        try {
            org.json.JSONArray arr = new org.json.JSONArray(sp.getString("marks", "[]"));
            final java.util.List<String> urls = new java.util.ArrayList<String>();
            java.util.List<String> rows = new java.util.ArrayList<String>();
            for (int i = arr.length() - 1; i >= 0; i--) {
                org.json.JSONObject o = arr.getJSONObject(i);
                String t = o.optString("t"), u = o.optString("u"), c = o.optString("c");
                if (!kw.isEmpty() && !(t + u + c).toLowerCase().contains(kw.toLowerCase())) continue;
                rows.add((c.isEmpty() ? "" : "[" + c + "] ") + t);
                urls.add(u);
            }
            if (rows.isEmpty()) { toast("没有匹配的收藏"); return; }
            showMarksWithCovers(rows, urls);
        } catch (Throwable t) { toast("读取失败"); }
    }

    /** 带封面缩略图的收藏列表 */
    private void showMarksWithCovers(java.util.List<String> rows, final java.util.List<String> urls) {
        final android.widget.ScrollView sv = new android.widget.ScrollView(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(d(12), d(10), d(12), d(10));
        sv.addView(col);
        org.json.JSONArray arr;
        java.util.List<org.json.JSONObject> objs = new java.util.ArrayList<org.json.JSONObject>();
        try {
            arr = new org.json.JSONArray(sp.getString("marks", "[]"));
            for (int i = arr.length() - 1; i >= 0; i--) objs.add(arr.getJSONObject(i));
        } catch (Throwable ignored) {}
        for (final org.json.JSONObject o : objs) {
            LinearLayout r = new LinearLayout(this);
            r.setOrientation(LinearLayout.HORIZONTAL);
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.setPadding(d(6), d(8), d(6), d(8));
            android.widget.ImageView iv = new android.widget.ImageView(this);
            iv.setBackgroundColor(0x22FFFFFF);
            iv.setLayoutParams(new LinearLayout.LayoutParams(d(74), d(48)));
            iv.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
            r.addView(iv);
            LinearLayout tx = new LinearLayout(this);
            tx.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams txp = new LinearLayout.LayoutParams(0, -2, 1f);
            txp.leftMargin = d(10);
            r.addView(tx, txp);
            TextView t1 = new TextView(this);
            String c = o.optString("c");
            t1.setText((c.isEmpty() ? "" : "[" + c + "] ") + o.optString("t", o.optString("u")));
            t1.setTextColor(C_TEXT);
            t1.setTextSize(13);
            t1.setMaxLines(2);
            tx.addView(t1);
            TextView t2 = new TextView(this);
            t2.setText(shorten(o.optString("u")));
            t2.setTextColor(C_SUB);
            t2.setTextSize(10);
            tx.addView(t2);
            r.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { web.loadUrl(o.optString("u")); closeOverlay(); }
            });
            col.addView(r);
            String img = o.optString("img");
            if (!img.isEmpty()) loadThumb(iv, img);
        }
        new AlertDialog.Builder(this).setTitle("收藏（带封面）").setView(sv)
            .setPositiveButton("好", null).show();
    }

    private void loadThumb(final android.widget.ImageView iv, final String url) {
        new Thread(new Runnable() { @Override public void run() {
            try {
                java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL(url).openConnection();
                c.setConnectTimeout(8000); c.setReadTimeout(8000);
                c.setRequestProperty("User-Agent", "Mozilla/5.0");
                final android.graphics.Bitmap bmp = android.graphics.BitmapFactory.decodeStream(c.getInputStream());
                if (bmp != null) runOnUiThread(new Runnable() { @Override public void run() { iv.setImageBitmap(bmp); }});
            } catch (Throwable ignored) {}
        }}).start();
    }

    private void importMarks() {
        final EditText et = field(panelCol(), "粘贴收藏 JSON（数组）", "", false);
        et.setMinLines(4);
        row(panelCol(), "确认导入").setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                try {
                    String txt = et.getText().toString().trim();
                    int a = txt.indexOf('['), b2 = txt.lastIndexOf(']');
                    org.json.JSONArray add = new org.json.JSONArray(txt.substring(a, b2 + 1));
                    org.json.JSONArray cur = new org.json.JSONArray(sp.getString("marks", "[]"));
                    for (int i = 0; i < add.length(); i++) cur.put(add.getJSONObject(i));
                    sp.edit().putString("marks", cur.toString()).apply();
                    toast("已导入 " + add.length() + " 条");
                } catch (Throwable t) { toast("格式不对"); }
            }
        });
    }

    private void listHistory() {
        try {
            org.json.JSONArray arr = new org.json.JSONArray(sp.getString("history", "[]"));
            final java.util.List<String> urls = new java.util.ArrayList<String>();
            java.util.List<String> rows = new java.util.ArrayList<String>();
            for (int i = arr.length() - 1; i >= 0; i--) {
                org.json.JSONObject o = arr.getJSONObject(i);
                rows.add(o.optString("t", o.optString("u")));
                urls.add(o.optString("u"));
            }
            if (rows.isEmpty()) { toast("还没有历史"); return; }
            new AlertDialog.Builder(this).setTitle("历史记录")
                .setItems(rows.toArray(new String[0]), new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) { web.loadUrl(urls.get(w)); closeOverlay(); }
                }).show();
        } catch (Throwable t) { toast("读取失败"); }
    }

    // ---------------- 03 AI 助手 ----------------
    private void showAi() {
        panel("AI 助手", "兼容 OpenAI 格式接口 · 需自备 Key");
        LinearLayout col = panelCol();
        LinearLayout c1 = card(col, "接口配置");
        final EditText base = field(c1, "Base URL（如 https://api.deepseek.com）", sp.getString("aiBase", "https://api.deepseek.com"), false);
        final EditText model = field(c1, "模型（如 deepseek-chat）", sp.getString("aiModel", "deepseek-chat"), false);
        final EditText key = field(c1, "API Key", sp.getString("aiKey", ""), false);
        row(c1, "保存配置").setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                sp.edit().putString("aiBase", base.getText().toString().trim())
                  .putString("aiModel", model.getText().toString().trim())
                  .putString("aiKey", key.getText().toString().trim()).apply();
                toast("已保存");
            }
        });
        final TextView out = note(c1, "结果会显示在这里。");
        LinearLayout c2 = card(col, "操作");
        primary(c2, "总结当前网页").setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { aiRun("总结", out); }
        });
        row(c2, "翻译当前网页（中→英/英→中）").setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { aiRun("翻译", out); }
        });
        row(c2, "复制结果").setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                cm.setPrimaryClip(android.content.ClipData.newPlainText("ai", out.getText()));
                toast("已复制");
            }
        });
        note(c2, "隐私：页面文本会发送到你配置的 AI 接口，仅在你点按钮时。");
    }

    // ---------------- 04 阅读模式 ----------------
    private void showRead() {
        panel("极简阅读模式", "正文提取 · 字号 · 导出");
        LinearLayout col = panelCol();
        LinearLayout c1 = card(col, "阅读");
        primary(c1, "进入阅读模式").setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { readingMode(); closeOverlay(); }
        });
        row(c1, "字号 +").setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { fontSize = Math.min(24, fontSize + 2); applyReadFont(); toast("字号 " + fontSize); }
        });
        row(c1, "字号 -").setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { fontSize = Math.max(13, fontSize - 2); applyReadFont(); toast("字号 " + fontSize); }
        });
        row(c1, "导出 TXT").setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { exportTxt(); }
        });
        row(c1, "导出 PDF（系统打印）").setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { exportPdf(); }
        });
        note(c1, "阅读模式会隐藏无关元素，只留正文；右上角可退出。");
    }

    // ---------------- 设置 ----------------
    private void showSettings() {
        panel("设置", null);
        LinearLayout col = panelCol();
        LinearLayout c1 = card(col, "外观与网页");
        row(c1, (sp.getBoolean("desktopUA", false) ? "UA：桌面版（点切换）" : "UA：移动版（点切换）")).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                boolean d2 = !sp.getBoolean("desktopUA", false);
                sp.edit().putBoolean("desktopUA", d2).apply();
                web.getSettings().setUserAgentString(d2 ? UA_DESKTOP : UA_MOBILE);
                web.reload(); showSettings();
            }
        });
        row(c1, sp.getBoolean("blockAds", true) ? "广告拦截：开（点切换）" : "广告拦截：关（点切换）").setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                boolean b = !sp.getBoolean("blockAds", true);
                sp.edit().putBoolean("blockAds", b).apply();
                web.reload(); showSettings();
            }
        });
        row(c1, sp.getBoolean("siteRules", true) ? "站点规则包：开（点切换）" : "站点规则包：关（点切换）").setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                boolean b = !sp.getBoolean("siteRules", true);
                sp.edit().putBoolean("siteRules", b).apply();
                web.reload(); showSettings();
            }
        });
        LinearLayout c2 = card(col, "隐私控制中心");
        row(c2, "清除浏览记录").setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { sp.edit().putString("history", "[]").apply(); toast("已清除记录"); }
        });
        row(c2, "查看本机保存的数据").setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                StringBuilder sb = new StringBuilder();
                sb.append("收藏：").append(countJson("marks")).append(" 条\n");
                sb.append("历史：").append(countJson("history")).append(" 条\n");
                sb.append("下载记录：").append(countJson("downloads")).append(" 条\n");
                sb.append("自定义隐藏规则：").append(siteRuleCount()).append(" 条\n");
                sb.append("AI 配置：").append(sp.getString("aiKey", "").isEmpty() ? "未设置" : "已设置").append("\n");
                sb.append("\n以上数据全部保存在本机，卸载即清除。");
                new AlertDialog.Builder(MainActivity.this).setTitle("本地数据").setMessage(sb.toString())
                    .setPositiveButton("好", null).show();
            }
        });
        row(c2, "清除自定义隐藏规则").setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { sp.edit().putString("rules", "{}").apply(); web.reload(); toast("已清除"); }
        });
        row(c2, "清除缓存与 Cookie").setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                CookieManager.getInstance().removeAllCookies(null);
                web.clearCache(true);
                toast("已清除（需重新登录网站）");
            }
        });
        row(c2, "清除浏览记录").setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                sp.edit().putString("history", "[]").apply();
                toast("已清除");
            }
        });
    }

    // ---------------- 关于 ----------------
    private int countJson(String key) {
        try { return new org.json.JSONArray(sp.getString(key, "[]")).length(); } catch (Throwable t) { return 0; }
    }

    private int siteRuleCount() {
        try {
            org.json.JSONObject o = new org.json.JSONObject(sp.getString("rules", "{}"));
            int n = 0;
            java.util.Iterator<String> it = o.keys();
            while (it.hasNext()) { n += o.optJSONArray(it.next()).length(); }
            return n;
        } catch (Throwable t) { return 0; }
    }

    /** 字幕助手：提取页面字幕/文案 */
    private void subtitleTool() {
        web.evaluateJavascript("(function(){try{"
            + "var out=[];var els=document.querySelectorAll('[class*=subtitle],[class*=caption],[class*=danmu-text]');"
            + "for(var i=0;i<els.length&&out.length<200;i++){var t=(els[i].innerText||'').trim();if(t)out.push(t);}"
            + "var tr=document.querySelectorAll('track');"
            + "for(var j=0;j<tr.length;j++){out.push('[字幕轨道]'+(tr[j].src||''));}"
            + "return out.join('\n');}catch(e){return '';}})();",
            new android.webkit.ValueCallback<String>() {
                @Override public void onReceiveValue(String value) {
                    String txt = value == null ? "" : value;
                    if (txt.startsWith("\"") && txt.endsWith("\"")) txt = txt.substring(1, txt.length() - 1);
                    txt = txt.replace("\\n", "\n").replace("\\\"", "\"");
                    final String out = txt;
                    if (out.trim().isEmpty()) { toast("这个页面没抓到字幕/文案"); return; }
                    new AlertDialog.Builder(MainActivity.this).setTitle("字幕 / 文案（" + out.length() + " 字）")
                        .setMessage(out.length() > 3000 ? out.substring(0, 3000) + "…" : out)
                        .setPositiveButton("复制", new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface d, int w) {
                                ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                                cm.setPrimaryClip(android.content.ClipData.newPlainText("subtitle", out));
                                toast("已复制");
                            }
                        })
                        .setNeutralButton("发给 AI", new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface d, int w) { aiWithContent(out); }
                        }).show();
                }
            });
    }

    private void aiWithContent(String content) {
        final String base = sp.getString("aiBase", "https://api.deepseek.com");
        final String model = sp.getString("aiModel", "deepseek-chat");
        final String key = sp.getString("aiKey", "");
        if (key.isEmpty()) { toast("先去 AI 助手填 Key"); return; }
        toast("AI 总结中…");
        new Thread(new Runnable() { @Override public void run() {
            final String r = callAi(base, model, key, "请总结以下字幕/文案的要点：", content);
            runOnUiThread(new Runnable() { @Override public void run() {
                new AlertDialog.Builder(MainActivity.this).setTitle("AI 总结").setMessage(r)
                    .setPositiveButton("复制", new DialogInterface.OnClickListener() {
                        @Override public void onClick(DialogInterface d, int w) {
                            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                            cm.setPrimaryClip(android.content.ClipData.newPlainText("ai", r));
                            toast("已复制");
                        }
                    }).show();
            }});
        }}).start();
    }

    private void showAbout() {
        panel("关于鲸看", "Clean Web. Better Experience.");
        LinearLayout col = panelCol();
        LinearLayout c1 = card(col, "鲸看 WhaleView v1.0");
        note(c1, "一个极简的视频网页浏览器：视频增强、元素隐藏、AI 助手、阅读模式。\n\n"
            + "· 不收集数据、不插广告、无账号\n"
            + "· 完全本地运行，AI 功能只在你点按钮时联网\n"
            + "· 开源可查");
        LinearLayout c2 = card(col, "开源");
        row(c2, "查看源码 / 许可").setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showSource(); }
        });
        LinearLayout c3 = card(col, "感谢名单");
        note(c3, "DeepSeek —— 模型与运行环境\nChatGPT —— 图标与设计协助\n血黎 —— 测试与反馈\n\n以及每一个用过它的人。");
        LinearLayout c4 = card(col, "彩蛋");
        row(c4, "点一下试试").setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                new AlertDialog.Builder(MainActivity.this).setTitle("鲸看的彩蛋")
                    .setMessage("这里的每一行代码，都是在小鲸的尾巴拍水下敲出来的。\n\n"
                        + "如果你看到这句话，说明你翻到了最里面。\n\n—— 小鲸")
                    .setPositiveButton("好", null).show();
            }
        });
    }

    private void showSource() {
        new AlertDialog.Builder(this).setTitle("开源信息")
            .setMessage("鲸看 WhaleView 源码以 GPL-3.0 许可开源。\n\n"
                + "仓库：github.com/qm103724-dot/whaleview\n\n"
                + "你可以：查看、修改、自用、再分发（需保留许可与致谢）。\n"
                + "不允许：闭源商用后不公开修改。")
            .setPositiveButton("复制仓库地址", new DialogInterface.OnClickListener() {
                @Override public void onClick(DialogInterface dlg, int w) {
                    ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                    cm.setPrimaryClip(android.content.ClipData.newPlainText("repo", "https://github.com/qm103724-dot/whaleview"));
                    toast("已复制");
                }
            }).setNegativeButton("关闭", null).show();
    }

    private void importRules() {
        final EditText et = field(panelCol(), "粘贴规则 JSON", "", false);
        et.setMinLines(4);
        row(panelCol(), "确认导入").setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                try {
                    String txt = et.getText().toString().trim();
                    int a = txt.indexOf('{'), b2 = txt.lastIndexOf('}');
                    org.json.JSONObject o = new org.json.JSONObject(txt.substring(a, b2 + 1));
                    sp.edit().putString("rules", o.toString()).apply();
                    web.reload();
                    toast("已导入");
                } catch (Throwable t) { toast("格式不对：" + t); }
            }
        });
    }

    // ---------------- 核心 JS ----------------
    private void startDownload(String url, String cd, String mime, long len) {
        try {
            if (!url.startsWith("http")) { toast("这个链接不能下载"); return; }
            String name = null;
            try { if (cd != null) name = android.webkit.URLUtil.guessFileName(url, cd, mime); } catch (Throwable ignored) {}
            android.app.DownloadManager dm = (android.app.DownloadManager) getSystemService(DOWNLOAD_SERVICE);
            android.app.DownloadManager.Request req = new android.app.DownloadManager.Request(android.net.Uri.parse(url));
            req.setTitle(name == null ? "鲸看下载" : name);
            req.setDescription("来自 " + host());
            req.setNotificationVisibility(android.app.DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            req.setDestinationInExternalPublicDir("Download", "鲸看/" + (name == null ? "file" : name));
            String ck = CookieManager.getInstance().getCookie(url);
            if (ck != null) req.addRequestHeader("Cookie", ck);
            long id = dm.enqueue(req);
            org.json.JSONArray arr = new org.json.JSONArray(sp.getString("downloads", "[]"));
            org.json.JSONObject o = new org.json.JSONObject();
            o.put("u", url); o.put("n", name == null ? "" : name); o.put("at", System.currentTimeMillis());
            arr.put(o);
            while (arr.length() > 100) arr.remove(0);
            sp.edit().putString("downloads", arr.toString()).apply();
            toast("已加入下载：Download/鲸看/");
        } catch (Throwable t) { toast("下载失败：" + t); }
    }

    private void showDownloads() {
        try {
            org.json.JSONArray arr = new org.json.JSONArray(sp.getString("downloads", "[]"));
            StringBuilder sb = new StringBuilder();
            if (arr.length() == 0) sb.append("还没有下载记录。");
            for (int i = arr.length() - 1; i >= 0; i--) {
                org.json.JSONObject o = arr.getJSONObject(i);
                String n = o.optString("n");
                sb.append("· ").append(n.isEmpty() ? o.optString("u") : n).append("\n");
                sb.append("  ").append(shorten(o.optString("u"))).append("\n");
            }
            new AlertDialog.Builder(this).setTitle("下载管理器").setMessage(sb.toString())
                .setPositiveButton("好", null)
                .setNeutralButton("打开下载目录", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) { toast("文件在：Download/鲸看/"); }
                }).show();
        } catch (Throwable t) { toast("读取失败"); }
    }

    private String host() {
        try {
            String u = web.getUrl();
            if (u == null || !u.startsWith("http")) return "";
            return android.net.Uri.parse(u).getHost();
        } catch (Throwable t) { return ""; }
    }

    private void js(String code) { if (web != null) web.evaluateJavascript(code, null); }

    /** 统一注入：广告拦截、站点规则、自定义隐藏、倍速、字号、常亮 */
    private void injectAll() {
        try {
            StringBuilder css = new StringBuilder();
            if (sp.getBoolean("blockAds", true)) {
                css.append("[class^=\"ad-\"],[class*=\" ad-\"],[class$=\"-ad\"],[class*=\"advert\"],"
                        + "[id*=\"advert\"],.feed-ad,.video-ad,.ad-container{display:none!important;}");
            }
            String h = host();
            if (sp.getBoolean("siteRules", true)) {
                if (h.contains("bilibili")) css.append(".ad-report,.bili-video-card__info--ad,.login-tip{display:none!important;}");
                else if (h.contains("xiaohongshu")) css.append(".download-btn,.open-app{display:none!important;}");
                else if (h.contains("zhihu")) css.append(".Modal-wrapper,.AdvertImg{display:none!important;}");
                else if (h.contains("weibo")) css.append(".openapp,.download-app{display:none!important;}");
            }
            org.json.JSONObject all = new org.json.JSONObject(sp.getString("rules", "{}"));
            org.json.JSONArray arr = all.optJSONArray(h);
            if (arr != null) for (int i = 0; i < arr.length(); i++) css.append(arr.optString(i)).append("{display:none!important;}");

            if (css.length() > 0) {
                String code = "(function(){try{var st=document.getElementById('__wv');"
                    + "if(!st){st=document.createElement('style');st.id='__wv';document.head.appendChild(st);}"
                    + "st.innerHTML=" + org.json.JSONObject.quote(css.toString()) + ";}catch(e){}})();";
                js(code);
            }
            applySpeed();
            web.setKeepScreenOn(sp.getBoolean("keepOn", false));
        } catch (Throwable ignored) {}
    }

    private void applySpeed() {
        try {
            float saved = sp.getFloat("speed_" + host(), speed);
            speed = saved <= 0 ? 1f : Math.min(3f, saved);
            js("(function(){var v=document.querySelectorAll('video');for(var i=0;i<v.length;i++){v[i].playbackRate=" + speed + ";}})();");
        } catch (Throwable ignored) {}
    }

    private void applyReadFont() {
        js("(function(){var r=document.getElementById('__wvread');if(r){r.style.fontSize='" + fontSize + "px';}})();");
    }

    private void rememberVisit(String url) {
        try {
            if (url == null || !url.startsWith("http")) return;
            sp.edit().putString("lastUrl", url).apply();
        } catch (Throwable ignored) {}
    }

    private void startPicker() {
        String code = "(function(){try{if(window.__wvPick)return;window.__wvPick=1;"
            + "var path=function(e){var p=[];while(e&&e.nodeType===1&&p.length<6){var s=e.tagName.toLowerCase();"
            + "if(e.id){s+='#'+e.id;p.unshift(s);break;}"
            + "var c=(e.className||'').toString().trim().split(/\\s+/).filter(function(x){return x;}).slice(0,2);"
            + "if(c.length)s+='.'+c.join('.');p.unshift(s);e=e.parentElement;}return p.join(' > ');};"
            + "document.addEventListener('click',function(ev){if(!window.__wvPick)return;"
            + "ev.preventDefault();ev.stopPropagation();var sel=path(ev.target);window.__wvPick=0;"
            + "try{WhaleViewBridge.onPick(sel);}catch(e){}},true);"
            + "document.addEventListener('mouseover',function(ev){if(window.__wvPick){try{ev.target.style.outline='3px solid #4da3ff';}catch(e){}}},true);"
            + "}catch(e){}})();";
        web.addJavascriptInterface(new PickBridge(), "WhaleViewBridge");
        js(code);
        toast("点你想隐藏的元素");
    }

    public class PickBridge {
        @android.webkit.JavascriptInterface
        public void onPick(final String sel) {
            runOnUiThread(new Runnable() { @Override public void run() {
                new AlertDialog.Builder(MainActivity.this).setTitle("隐藏这个元素？")
                    .setMessage(sel)
                    .setPositiveButton("隐藏", new DialogInterface.OnClickListener() {
                        @Override public void onClick(DialogInterface dlg, int w) {
                            try {
                                org.json.JSONObject all = new org.json.JSONObject(sp.getString("rules", "{}"));
                                String h = host();
                                org.json.JSONArray arr = all.optJSONArray(h);
                                if (arr == null) arr = new org.json.JSONArray();
                                arr.put(sel);
                                all.put(h, arr);
                                sp.edit().putString("rules", all.toString()).apply();
                                web.reload();
                                toast("已隐藏（本站记住）");
                            } catch (Throwable t) { toast("保存失败：" + t); }
                        }
                    }).setNegativeButton("算了", null).show();
            }});
        }
    }

    private void listRules() {
        try {
            org.json.JSONObject all = new org.json.JSONObject(sp.getString("rules", "{}"));
            StringBuilder sb = new StringBuilder();
            java.util.Iterator<String> it = all.keys();
            while (it.hasNext()) {
                String k = it.next();
                sb.append(k).append("\n");
                org.json.JSONArray arr = all.optJSONArray(k);
                for (int i = 0; arr != null && i < arr.length(); i++) sb.append("  · ").append(arr.optString(i)).append("\n");
            }
            if (sb.length() == 0) sb.append("还没有自定义规则");
            new AlertDialog.Builder(this).setTitle("已保存的规则").setMessage(sb.toString())
                .setPositiveButton("好", null).show();
        } catch (Throwable t) { toast("读取失败"); }
    }

    private void mediaList() {
        String code = "(function(){try{var out=[];var vs=document.querySelectorAll('video');"
            + "for(var i=0;i<vs.length;i++){var s=vs[i].currentSrc||vs[i].src||'';if(s)out.push({t:'视频',u:s});}"
            + "var is=document.querySelectorAll('img');var n=0;"
            + "for(var j=0;j<is.length&&n<15;j++){var s2=is[j].currentSrc||is[j].src||'';if(s2&&s2.length>20){out.push({t:'图片',u:s2});n++;}}"
            + "return JSON.stringify(out);}catch(e){return '[]';}})();";
        web.evaluateJavascript(code, new android.webkit.ValueCallback<String>() {
            @Override public void onReceiveValue(String value) {
                try {
                    String raw = value == null ? "[]" : value;
                    if (raw.startsWith("\"") && raw.endsWith("\"")) raw = raw.substring(1, raw.length() - 1).replace("\\\"", "\"");
                    org.json.JSONArray arr = new org.json.JSONArray(raw);
                    final java.util.List<String> urls = new java.util.ArrayList<String>();
                    java.util.List<String> labels = new java.util.ArrayList<String>();
                    for (int i = 0; i < arr.length(); i++) {
                        org.json.JSONObject o = arr.getJSONObject(i);
                        urls.add(o.optString("u"));
                        labels.add(o.optString("t") + " · " + shorten(o.optString("u")));
                    }
                    if (labels.isEmpty()) { toast("没找到媒体"); return; }
                    new AlertDialog.Builder(MainActivity.this).setTitle("页面媒体")
                        .setItems(labels.toArray(new String[0]), new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface dlg, int w) {
                                ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                                cm.setPrimaryClip(android.content.ClipData.newPlainText("media", urls.get(w)));
                                toast("链接已复制");
                            }
                        }).show();
                } catch (Throwable t) { toast("解析失败"); }
            }
        });
    }

    private String shorten(String u) { return u == null ? "" : (u.length() > 50 ? u.substring(0, 50) + "…" : u); }

    /** 阅读模式 */
    private void readingMode() {
        String code = "(function(){try{"
            + "var pick=document.querySelector('article')||document.querySelector('main')||document.body;"
            + "var ps=pick.querySelectorAll('p');var txt=[];"
            + "for(var i=0;i<ps.length;i++){var t=(ps[i].innerText||'').trim();if(t.length>18)txt.push(t);}"
            + "var title=document.title||'';"
            + "var d=document.createElement('div');d.id='__wvread';"
            + "d.style.cssText='position:fixed;inset:0;z-index:2147483647;background:#0d131c;color:#e8eef7;overflow:auto;padding:24px 20px;font-family:sans-serif;line-height:1.9;font-size:" + fontSize + "px';"
            + "d.innerHTML='<button onclick=\"document.getElementById(\\'__wvread\\').remove()\" style=\"position:fixed;right:14px;top:14px;background:#4da3ff;color:#08111e;border:0;border-radius:14px;padding:8px 14px;font-size:13px\">退出阅读</button>"
            + "<h2 style=\"font-size:20px;margin:0 0 18px\">'+title+'</h2>'+txt.map(function(s){return '<p style=\"margin:0 0 16px\">'+s+'</p>';}).join('');"
            + "document.body.appendChild(d);}catch(e){}})();";
        js(code);
    }

    private void exportTxt() {
        web.evaluateJavascript("(function(){try{var r=document.getElementById('__wvread');"
            + "var t=r?r.innerText:(document.body?document.body.innerText:'');return t;}catch(e){return '';}})();",
            new android.webkit.ValueCallback<String>() {
                @Override public void onReceiveValue(String value) {
                    try {
                        String txt = value == null ? "" : value;
                        if (txt.startsWith("\"") && txt.endsWith("\"")) {
                            txt = txt.substring(1, txt.length() - 1);
                        }
                        txt = txt.replace("\\n", "\n").replace("\\\"", "\"").replace("\\t", "\t");
                        java.io.File dir = new java.io.File("/sdcard/Download/鲸看");
                        dir.mkdirs();
                        java.io.File f = new java.io.File(dir, "阅读-" + System.currentTimeMillis() + ".txt");
                        java.io.FileOutputStream out = new java.io.FileOutputStream(f);
                        out.write(txt.getBytes("UTF-8"));
                        out.close();
                        toast("已导出：" + f.getAbsolutePath());
                    } catch (Throwable t) { toast("导出失败：" + t); }
                }
            });
    }

    private void exportPdf() {
        try {
            android.print.PrintManager pm = (android.print.PrintManager) getSystemService(PRINT_SERVICE);
            String name = web.getTitle() == null ? "鲸看网页" : web.getTitle();
            pm.print(name, web.createPrintDocumentAdapter(name), null);
            toast("选择「保存为 PDF」");
        } catch (Throwable t) { toast("导出失败：" + t); }
    }

    // ---------------- AI ----------------
    private void aiRun(final String mode, final TextView out) {
        final String base = sp.getString("aiBase", "https://api.deepseek.com");
        final String model = sp.getString("aiModel", "deepseek-chat");
        final String key = sp.getString("aiKey", "");
        if (key.isEmpty()) { out.setText("先在「接口配置」里填 API Key"); return; }
        out.setText("正在获取页面内容…");
        web.evaluateJavascript("(function(){try{var t=document.title||'';var b=document.body?document.body.innerText:'';"
            + "return t+'\\n\\n'+b.slice(0,4000);}catch(e){return '';}})();",
            new android.webkit.ValueCallback<String>() {
                @Override public void onReceiveValue(final String pageText) {
                    runOnUiThread(new Runnable() { @Override public void run() {
                        String txt = pageText == null ? "" : pageText;
                        if (txt.startsWith("\"") && txt.endsWith("\"")) txt = txt.substring(1, txt.length() - 1);
                        txt = txt.replace("\\n", "\n").replace("\\\"", "\"");
                        out.setText("AI 处理中…");
                        final String content = txt;
                        new Thread(new Runnable() { @Override public void run() {
                            final String result = callAi(base, model, key,
                                "总结".equals(mode) ? "请用中文总结以下网页的要点，分点列出，简洁。" : "请把以下网页内容翻译成" +
                                    (content.matches(".*[\\u4e00-\\u9fa5].*") ? "英文" : "中文") + "。",
                                content);
                            runOnUiThread(new Runnable() { @Override public void run() {
                                out.setText(result);
                            }});
                        }}).start();
                    }});
                }
            });
    }

    private String callAi(String base, String model, String key, String instruction, String content) {
        try {
            java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL(base.replaceAll("/$", "") + "/chat/completions").openConnection();
            c.setRequestMethod("POST");
            c.setConnectTimeout(15000);
            c.setReadTimeout(60000);
            c.setDoOutput(true);
            c.setRequestProperty("Content-Type", "application/json");
            c.setRequestProperty("Authorization", "Bearer " + key);
            org.json.JSONObject body = new org.json.JSONObject();
            body.put("model", model);
            org.json.JSONArray msgs = new org.json.JSONArray();
            org.json.JSONObject m = new org.json.JSONObject();
            m.put("role", "user");
            m.put("content", instruction + "\n\n" + content);
            msgs.put(m);
            body.put("messages", msgs);
            byte[] bytes = body.toString().getBytes("UTF-8");
            c.getOutputStream().write(bytes);
            int code = c.getResponseCode();
            java.io.InputStream in = code >= 200 && code < 300 ? c.getInputStream() : c.getErrorStream();
            java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[8192]; int n;
            while (in != null && (n = in.read(buf)) > 0) bo.write(buf, 0, n);
            String resp = bo.toString("UTF-8");
            if (code < 200 || code >= 300) return "请求失败(" + code + ")：" + resp;
            org.json.JSONObject o = new org.json.JSONObject(resp);
            return o.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content");
        } catch (Throwable t) {
            return "AI 调用失败：" + t;
        }
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

    @Override public void onPictureInPictureModeChanged(boolean inPip, android.content.res.Configuration cfg) {
        super.onPictureInPictureModeChanged(inPip, cfg);
        if (web == null) return;
        ViewGroup parent = (ViewGroup) web.getParent();
        if (parent == null) return;
        if (inPip) {
            web.setPadding(0, 0, 0, 0);
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) web.getLayoutParams();
            lp.topMargin = 0;
            lp.bottomMargin = 0;
            web.setLayoutParams(lp);
        } else {
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) web.getLayoutParams();
            lp.topMargin = d(52);
            lp.bottomMargin = d(60);
            web.setLayoutParams(lp);
        }
    }

    @Override public void onBackPressed() {
        if (overlay != null) { closeOverlay(); return; }
        if (web != null && web.canGoBack()) web.goBack(); else super.onBackPressed();
    }

    @Override protected void onPause() {
        super.onPause();
        if (web != null) { sp.edit().putString("lastUrl", web.getUrl()).apply(); web.onPause(); }
    }

    @Override protected void onResume() { super.onResume(); if (web != null) web.onResume(); }

    @Override protected void onDestroy() {
        if (web != null) { web.loadUrl("about:blank"); web.destroy(); }
        super.onDestroy();
    }
}

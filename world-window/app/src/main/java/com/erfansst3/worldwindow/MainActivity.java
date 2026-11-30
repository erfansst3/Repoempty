package com.erfansst3.worldwindow;

import android.content.ComponentName;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.ViewFlipper;
import android.widget.Toast;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MediaMetadata;
import androidx.media3.session.MediaController;
import androidx.media3.session.SessionToken;
import com.bumptech.glide.Glide;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.mlkit.nl.languageid.LanguageIdentification;
import com.google.mlkit.nl.translate.DownloadConditions;
import com.google.mlkit.nl.translate.Translation;
import com.google.mlkit.nl.translate.Translator;
import com.google.mlkit.nl.translate.TranslatorOptions;
import com.google.mlkit.nl.translate.TranslateLanguage;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.json.JSONArray;
import org.json.JSONObject;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

public class MainActivity extends AppCompatActivity {
    private static final int BG=Color.rgb(10,15,29), SURFACE=Color.rgb(20,29,48), SURFACE2=Color.rgb(29,40,63), TEXT=Color.rgb(239,244,255), MUTED=Color.rgb(157,171,196), ACCENT=Color.rgb(104,225,197), PURPLE=Color.rgb(167,139,250);
    private final OkHttpClient http=new OkHttpClient.Builder().connectTimeout(15,TimeUnit.SECONDS).readTimeout(20,TimeUnit.SECONDS).build();
    private final java.util.concurrent.ExecutorService io=java.util.concurrent.Executors.newFixedThreadPool(5);
    private final Handler main=new Handler(Looper.getMainLooper());
    private final ArrayList<Country> countries=new ArrayList<>();
    private final ArrayList<ImageInfo> slideImages=new ArrayList<>();
    private MaterialToolbar toolbar;
    private LinearLayout body,root,miniPlayer;
    private ScrollView scroll;
    private TextView playerLabel;
    private TextInputEditText searchInput;
    private ViewFlipper slider;
    private TextView imageCredit,weatherLabel,newsStatus,radioStatus;
    private LinearLayout newsBox,radioBox;
    private Country selected;
    private MediaController mediaController;
    private ListenableFuture<MediaController> controllerFuture;
    private String pendingUrl,pendingStation;
    private MaterialButton stopButton;
    private Runnable slideTask;
    private String searchText="";

    @Override public void onCreate(@Nullable Bundle state){
        super.onCreate(state);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        buildShell();
        showHome();
        connectPlayer();
        loadCountries();
    }

    private void buildShell(){
        root=new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        toolbar=new MaterialToolbar(this);
        toolbar.setTitle("WORLD WINDOW 🌍");
        toolbar.setTitleTextColor(TEXT);
        toolbar.setBackgroundColor(BG);
        toolbar.setElevation(dp(2));
        root.addView(toolbar,new LinearLayout.LayoutParams(-1,dp(58)));
        scroll=new ScrollView(this);
        scroll.setFillViewport(true);
        body=new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(18),dp(14),dp(18),dp(26));
        scroll.addView(body);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        miniPlayer=new LinearLayout(this);
        miniPlayer.setGravity(Gravity.CENTER_VERTICAL);
        miniPlayer.setPadding(dp(14),dp(8),dp(14),dp(8));
        miniPlayer.setBackgroundColor(SURFACE);
        miniPlayer.setVisibility(View.GONE);
        playerLabel=label("رادیو متوقف است",13,TEXT,true);
        miniPlayer.addView(playerLabel,new LinearLayout.LayoutParams(0,dp(42),1));
        stopButton=button("توقف",false);
        stopButton.setOnClickListener(v->{if(mediaController!=null)mediaController.stop();miniPlayer.setVisibility(View.GONE);});
        miniPlayer.addView(stopButton);
        root.addView(miniPlayer,new LinearLayout.LayoutParams(-1,dp(58)));
        setContentView(root);
    }

    private void showHome(){
        selected=null;
        toolbar.setNavigationIcon(null);
        toolbar.setTitle("WORLD WINDOW 🌍");
        body.removeAllViews();
        addText(body,"یک پنجره به تمام دنیا",27,TEXT,true,0,4);
        addText(body,"خبرها، رادیوها و تصاویر کشورهای مختلف؛ همه در یک اپلیکیشن.",14,MUTED,false,0,18);
        TextInputLayout input=new TextInputLayout(this);
        input.setHint("نام کشور یا پایتخت را جست‌وجو کن");
        input.setBoxBackgroundMode(TextInputLayout.BOX_BACKGROUND_OUTLINE);
        input.setBoxStrokeColor(ACCENT);
        searchInput=new TextInputEditText(input.getContext());
        searchInput.setSingleLine(true);
        searchInput.setTextColor(TEXT);
        searchInput.setHintTextColor(MUTED);
        input.addView(searchInput);
        body.addView(input,new LinearLayout.LayoutParams(-1,dp(60)));
        addText(body,"کشورها",19,TEXT,true,0,10);
        LinearLayout list=new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        body.addView(list,new LinearLayout.LayoutParams(-1,-2));
        renderCountries(list,"");
        searchInput.addTextChangedListener(new TextWatcher(){
            @Override public void beforeTextChanged(CharSequence s,int st,int c,int a){}
            @Override public void onTextChanged(CharSequence s,int st,int before,int count){searchText=s.toString();renderCountries(list,searchText);}
            @Override public void afterTextChanged(Editable e){}
        });
        if(countries.isEmpty())addText(body,"در حال دریافت فهرست کشورها…",13,MUTED,false,0,12);
    }

    private void loadCountries(){
        String url="https://restcountries.com/v3.1/all?fields=name,cca2,capital,population,flags,capitalInfo,translations,timezones";
        get(url,result->{
            if(result!=null)try{
                JSONArray arr=new JSONArray(result);
                countries.clear();
                for(int i=0;i<arr.length();i++){
                    JSONObject o=arr.optJSONObject(i);
                    if(o==null)continue;
                    String code=o.optString("cca2","");
                    if(code.length()!=2)continue;
                    JSONObject nm=o.optJSONObject("name");
                    String english=nm==null?code:nm.optString("common",code);
                    String fa=translatedCountryName(o,english);
                    JSONArray caps=o.optJSONArray("capital");
                    String capital=caps==null||caps.length()==0?"":caps.optString(0,"");
                    JSONObject flags=o.optJSONObject("flags");
                    String flag=flags==null?"":flags.optString("png","");
                    JSONObject ci=o.optJSONObject("capitalInfo");
                    JSONArray latlng=ci==null?null:ci.optJSONArray("latlng");
                    double lat=latlng!=null&&latlng.length()>1?latlng.optDouble(0):Double.NaN;
                    double lon=latlng!=null&&latlng.length()>1?latlng.optDouble(1):Double.NaN;
                    JSONArray zones=o.optJSONArray("timezones");
                    String zone=zones==null||zones.length()==0?"UTC":zones.optString(0,"UTC");
                    countries.add(new Country(code,fa,english,capital,flag,o.optLong("population"),lat,lon,zone));
                }
                Collections.sort(countries,(a,b)->a.nameFa.compareToIgnoreCase(b.nameFa));
            }catch(Exception ignored){}
            if(countries.isEmpty())seedCountries();
            if(selected==null)showHome();
        });
    }

    private String translatedCountryName(JSONObject o,String fallback){
        JSONObject tr=o.optJSONObject("translations");
        if(tr==null)return fallback;
        JSONObject p=tr.optJSONObject("per");
        if(p==null)p=tr.optJSONObject("fas");
        JSONObject n=p==null?null:p.optJSONObject("common");
        return n==null?fallback:n.optString("common",fallback);
    }

    private void seedCountries(){
        String[][] rows={{"JP","ژاپن","Japan","Tokyo"},{"DE","آلمان","Germany","Berlin"},{"US","ایالات متحده","United States","Washington"},{"FR","فرانسه","France","Paris"},{"GB","بریتانیا","United Kingdom","London"},{"IT","ایتالیا","Italy","Rome"},{"AM","ارمنستان","Armenia","Yerevan"},{"GE","گرجستان","Georgia","Tbilisi"},{"IR","ایران","Iran","Tehran"},{"TR","ترکیه","Turkey","Ankara"},{"KR","کره جنوبی","South Korea","Seoul"},{"BR","برزیل","Brazil","Brasilia"}};
        for(String[] r:rows)if(findCountry(r[0])==null)countries.add(new Country(r[0],r[1],r[2],r[3],"",0,Double.NaN,Double.NaN,"UTC"));
    }

    private void renderCountries(LinearLayout list,String query){
        list.removeAllViews();
        ArrayList<Country> matches=new ArrayList<>();
        for(Country c:countries)if((c.nameFa+" "+c.nameEnglish+" "+c.capital).toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT)))matches.add(c);
        int limit=Math.min(matches.size(),60);
        for(int i=0;i<limit;i++){
            Country c=matches.get(i);
            MaterialCardView card=card();
            LinearLayout row=new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(12),dp(10),dp(12),dp(10));
            row.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            ImageView flag=new ImageView(this);
            flag.setScaleType(ImageView.ScaleType.CENTER_CROP);
            row.addView(flag,new LinearLayout.LayoutParams(dp(54),dp(38)));
            if(!c.flag.isEmpty())Glide.with(this).load(c.flag).into(flag);
            LinearLayout info=new LinearLayout(this);
            info.setOrientation(LinearLayout.VERTICAL);
            info.setPadding(dp(12),0,dp(8),0);
            info.setGravity(Gravity.CENTER_VERTICAL);
            info.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
            info.addView(label(c.nameFa,16,TEXT,true));
            info.addView(label(c.capital.isEmpty()?c.nameEnglish:c.capital+" · "+c.code,12,MUTED,false));
            row.addView(info,new LinearLayout.LayoutParams(0,-2,1));
            row.addView(label("›",24,ACCENT,true));
            card.addView(row);
            card.setOnClickListener(v->showCountry(c));
            list.addView(card,margin(-1,-2,0,0,0,10));
        }
        if(matches.isEmpty())addText(list,"کشوری پیدا نشد.",13,MUTED,false,0,8);
    }

    private void showCountry(Country c){
        selected=c;
        toolbar.setTitle(c.nameFa);
        toolbar.setNavigationIcon(android.R.drawable.ic_media_previous);
        toolbar.setNavigationOnClickListener(v->showHome());
        body.removeAllViews();
        addText(body,c.nameFa,26,TEXT,true,0,2);
        addText(body,c.nameEnglish+"  ·  "+c.code+(c.capital.isEmpty()?"":"  ·  "+c.capital),13,MUTED,false,0,12);
        MaterialCardView facts=card();
        LinearLayout factsBox=column();
        factsBox.setPadding(dp(14),dp(12),dp(14),dp(12));
        factsBox.addView(label("🕒  "+localTime(c),14,TEXT,true));
        factsBox.addView(label("👥  جمعیت: "+(c.population>0?NumberFormat.getInstance(Locale.US).format(c.population):"نامشخص"),13,MUTED,false));
        weatherLabel=label("🌤  در حال دریافت وضعیت آب‌وهوا…",13,MUTED,false);
        factsBox.addView(weatherLabel);
        facts.addView(factsBox);
        body.addView(facts,margin(-1,-2,0,0,0,12));
        addText(body,"تصاویر این کشور",18,TEXT,true,0,8);
        slider=new ViewFlipper(this);
        slider.setBackground(round(SURFACE2,18));
        slider.setInAnimation(this,android.R.anim.fade_in);
        slider.setOutAnimation(this,android.R.anim.fade_out);
        slider.setFlipInterval(4800);
        body.addView(slider,new LinearLayout.LayoutParams(-1,dp(210)));
        imageCredit=label("در حال دریافت تصاویر از Wikimedia Commons…",11,MUTED,false);
        body.addView(imageCredit,margin(-1,-2,0,8,0,16));
        addText(body,"رادیوی محلی",18,TEXT,true,0,8);
        radioStatus=label("در حال پیدا کردن ایستگاه‌های رادیویی…",12,MUTED,false);
        body.addView(radioStatus);
        radioBox=column();
        body.addView(radioBox,margin(-1,-2,0,8,0,18));
        addText(body,"آخرین خبرها",18,TEXT,true,0,8);
        newsStatus=label("در حال دریافت خبرها…",12,MUTED,false);
        body.addView(newsStatus);
        newsBox=column();
        body.addView(newsBox,margin(-1,-2,0,8,0,18));
        loadWeather(c);
        loadImages(c);
        loadRadio(c);
        loadNews(c);
        scroll.smoothScrollTo(0,0);
    }

    private void loadWeather(Country c){
        if(Double.isNaN(c.lat)||Double.isNaN(c.lon)){weatherLabel.setText("🌤  اطلاعات موقعیت پایتخت در دسترس نیست");return;}
        String url="https://api.open-meteo.com/v1/forecast?latitude="+c.lat+"&longitude="+c.lon+"&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m&timezone=auto";
        get(url,result->{
            if(!isSelected(c)||result==null)return;
            try{
                JSONObject current=new JSONObject(result).optJSONObject("current");
                if(current==null)return;
                double temp=current.optDouble("temperature_2m");
                double wind=current.optDouble("wind_speed_10m");
                int code=current.optInt("weather_code");
                weatherLabel.setText(weatherEmoji(code)+"  "+String.format(Locale.US,"%.0f°C",temp)+"  ·  باد "+String.format(Locale.US,"%.0f km/h",wind)+"  ·  "+localTime(c));
            }catch(Exception ignored){}
        });
    }

    private void loadImages(Country c){
        String query=(c.capital.isEmpty()?c.nameEnglish:c.capital+" "+c.nameEnglish);
        commonsImages(query,images->{
            if(!isSelected(c))return;
            if(images.isEmpty()&&!query.equals(c.nameEnglish)){
                commonsImages(c.nameEnglish,second->showSlides(c,second));
            }else showSlides(c,images);
        });
    }

    private void showSlides(Country c,ArrayList<ImageInfo> images){
        if(!isSelected(c))return;
        if(images.isEmpty()){
            imageCredit.setText("تصویر آزاد و قابل‌نمایش پیدا نشد.");
            return;
        }
        slideImages.clear();
        slideImages.addAll(images);
        slider.removeAllViews();
        for(ImageInfo info:images){
            ImageView image=new ImageView(this);
            image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            image.setBackgroundColor(SURFACE2);
            slider.addView(image,new ViewFlipper.LayoutParams(-1,-1));
            Glide.with(this).load(info.url).centerCrop().into(image);
        }
        ImageInfo first=images.get(0);
        imageCredit.setText("منبع: Wikimedia Commons  ·  "+first.credit);
        slider.startFlipping();
    }

    private void commonsImages(String query,Consumer<ArrayList<ImageInfo>> done){
        String url="https://commons.wikimedia.org/w/api.php?action=query&generator=search&gsrsearch="+enc(query+" filetype:bitmap")+"&gsrnamespace=6&gsrlimit=8&gsrsort=timestamp_desc&prop=imageinfo&iiprop=url%7Cextmetadata&iiurlwidth=1280&format=json&origin=*";
        get(url,result->{
            ArrayList<ImageInfo> out=new ArrayList<>();
            if(result!=null)try{
                JSONObject pages=new JSONObject(result).optJSONObject("query");
                pages=pages==null?null:pages.optJSONObject("pages");
                if(pages!=null){
                    JSONArray keys=new JSONArray(pages.names()==null?"[]":pages.names().toString());
                    for(int i=0;i<keys.length();i++){
                        JSONObject p=pages.optJSONObject(keys.optString(i));
                        JSONArray info=p==null?null:p.optJSONArray("imageinfo");
                        JSONObject ii=info==null?null:info.optJSONObject(0);
                        if(ii==null)continue;
                        String image=ii.optString("thumburl",ii.optString("url",""));
                        if(image.isEmpty())continue;
                        JSONObject meta=ii.optJSONObject("extmetadata");
                        String artist=meta==null?"":plainMeta(meta,"Artist");
                        String license=meta==null?"":plainMeta(meta,"LicenseShortName");
                        String credit=artist.isEmpty()?license:artist+(license.isEmpty()?"":" · "+license);
                        out.add(new ImageInfo(image,credit.isEmpty()?"اطلاعات عکاس ثبت نشده":credit));
                    }
                }
            }catch(Exception ignored){}
            done.accept(out);
        });
    }

    private String plainMeta(JSONObject meta,String key){
        JSONObject item=meta.optJSONObject(key);
        if(item==null)return "";
        String value=item.optString("value","");
        return android.text.Html.fromHtml(value,android.text.Html.FROM_HTML_MODE_LEGACY).toString().replaceAll("\\s+"," ").trim();
    }

    private void loadRadio(Country c){
        String url="https://de1.api.radio-browser.info/json/stations/search?countrycode="+c.code+"&limit=12&order=votes&reverse=true&hidebroken=true";
        get(url,result->{
            if(!isSelected(c))return;
            radioBox.removeAllViews();
            if(result==null){radioStatus.setText("اتصال به سرویس رادیو ناموفق بود.");return;}
            try{
                JSONArray arr=new JSONArray(result);
                radioStatus.setText(arr.length()==0?"رادیویی برای این کشور پیدا نشد.":"ایستگاه‌های اینترنتی · "+arr.length()+" نتیجه");
                for(int i=0;i<Math.min(arr.length(),10);i++){
                    JSONObject o=arr.optJSONObject(i);
                    if(o==null)continue;
                    String name=o.optString("name","Radio");
                    String stream=o.optString("url_resolved",o.optString("url",""));
                    String detail=o.optString("language","")+"  ·  "+o.optString("codec","")+"  ·  "+o.optInt("bitrate")+" kbps";
                    MaterialCardView item=card();
                    LinearLayout row=new LinearLayout(this);
                    row.setGravity(Gravity.CENTER_VERTICAL);
                    row.setPadding(dp(12),dp(9),dp(12),dp(9));
                    LinearLayout info=column();
                    info.addView(label(name,14,TEXT,true));
                    info.addView(label(detail.trim(),11,MUTED,false));
                    row.addView(info,new LinearLayout.LayoutParams(0,-2,1));
                    MaterialButton play=button("▶ پخش",true);
                    play.setOnClickListener(v->playRadio(name,stream,c.nameFa));
                    row.addView(play);
                    item.addView(row);
                    radioBox.addView(item,margin(-1,-2,0,0,0,8));
                }
            }catch(Exception e){radioStatus.setText("پاسخ رادیو قابل‌خواندن نبود.");}
        });
    }

    private void playRadio(String name,String url,String country){
        if(url==null||url.isEmpty()){toast("آدرس پخش این ایستگاه موجود نیست.");return;}
        pendingUrl=url;
        pendingStation=name+" · "+country;
        if(mediaController==null){toast("در حال آماده‌سازی پخش‌کننده…");return;}
        startRadio();
    }

    private void startRadio(){
        if(mediaController==null||pendingUrl==null)return;
        MediaMetadata metadata=new MediaMetadata.Builder().setTitle(pendingStation).setArtist("World Window").build();
        MediaItem item=new MediaItem.Builder().setUri(pendingUrl).setMediaMetadata(metadata).build();
        mediaController.setMediaItem(item);
        mediaController.prepare();
        mediaController.play();
        playerLabel.setText("در حال پخش: "+pendingStation);
        miniPlayer.setVisibility(View.VISIBLE);
        toast("در حال اتصال به رادیو…");
        pendingUrl=null;
    }

    private void connectPlayer(){
        SessionToken token=new SessionToken(this,new ComponentName(this,RadioPlaybackService.class));
        controllerFuture=new MediaController.Builder(this,token).buildAsync();
        controllerFuture.addListener(()->{
            try{
                mediaController=controllerFuture.get();
                if(pendingUrl!=null)startRadio();
            }catch(Exception ignored){}
        },command->main.post(command));
    }

    private void loadNews(Country c){
        String query="sourceCountry:"+c.code;
        String url="https://api.gdeltproject.org/api/v2/doc/doc?query="+enc(query)+"&mode=ArtList&format=json&maxrecords=10&sort=DateDesc";
        get(url,result->{
            if(!isSelected(c))return;
            ArrayList<Article> articles=parseArticles(result);
            if(articles.isEmpty()){
                String fallback="https://api.gdeltproject.org/api/v2/doc/doc?query="+enc(c.nameEnglish)+"&mode=ArtList&format=json&maxrecords=10&sort=DateDesc";
                get(fallback,fallbackResult->{if(isSelected(c))renderNews(c,parseArticles(fallbackResult));});
            }else renderNews(c,articles);
        });
    }

    private ArrayList<Article> parseArticles(String result){
        ArrayList<Article> out=new ArrayList<>();
        if(result==null)return out;
        try{
            JSONArray arr=new JSONObject(result).optJSONArray("articles");
            if(arr==null)return out;
            for(int i=0;i<Math.min(arr.length(),10);i++){
                JSONObject o=arr.optJSONObject(i);
                if(o==null)continue;
                String title=o.optString("title","");
                String link=o.optString("url","");
                if(title.isEmpty()||link.isEmpty())continue;
                out.add(new Article(title,link,o.optString("domain",""),o.optString("seendate",""),o.optString("socialimage","")));
            }
        }catch(Exception ignored){}
        return out;
    }

    private void renderNews(Country c,ArrayList<Article> articles){
        if(!isSelected(c))return;
        newsBox.removeAllViews();
        if(articles.isEmpty()){newsStatus.setText("فعلاً خبری از این کشور دریافت نشد.");return;}
        newsStatus.setText("خبرهای گردآوری‌شده از منابع خبری · "+articles.size()+" مورد");
        for(Article article:articles){
            MaterialCardView card=card();
            LinearLayout row=new LinearLayout(this);
            row.setPadding(dp(10),dp(10),dp(10),dp(10));
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            ImageView photo=new ImageView(this);
            photo.setScaleType(ImageView.ScaleType.CENTER_CROP);
            photo.setBackground(round(SURFACE2,10));
            row.addView(photo,new LinearLayout.LayoutParams(dp(92),dp(92)));
            LinearLayout info=column();
            info.setPadding(dp(10),0,dp(2),0);
            info.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
            TextView title=label(article.title,14,TEXT,true);
            title.setMaxLines(4);
            info.addView(title);
            info.addView(label(article.domain+"  ·  "+formatDate(article.date),10,MUTED,false));
            TextView translated=label("",13,ACCENT,true);
            translated.setVisibility(View.GONE);
            info.addView(translated,margin(-1,-2,0,4,0,2));
            MaterialButton translate=button("ترجمه فارسی",false);
            translate.setOnClickListener(v->translateTitle(article,translated,translate));
            info.addView(translate,margin(-1,dp(38),0,5,0,0));
            row.addView(info,new LinearLayout.LayoutParams(0,-2,1));
            card.addView(row);
            card.setOnClickListener(v->{try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(article.url)));}catch(Exception ignored){}});
            translate.setOnClickListener(v->{v.setOnClickListener(null);translateTitle(article,translated,translate);});
            newsBox.addView(card,margin(-1,-2,0,0,0,9));
            if(!article.image.isEmpty())Glide.with(this).load(article.image).centerCrop().into(photo);
            else commonsImages(article.title+" "+c.nameEnglish,imgs->{
                if(!isSelected(c))return;
                if(!imgs.isEmpty()){
                    article.image=imgs.get(0).url;
                    Glide.with(this).load(article.image).centerCrop().into(photo);
                }else if(!slideImages.isEmpty())Glide.with(this).load(slideImages.get(0).url).centerCrop().into(photo);
            });
        }
    }

    private void translateTitle(Article article,TextView output,MaterialButton button){
        button.setEnabled(false);
        button.setText("در حال تشخیص زبان…");
        LanguageIdentification.getClient().identifyLanguage(article.title)
            .addOnSuccessListener(tag->{
                if(isFinishing())return;
                if("fa".equals(tag)){output.setText(article.title);output.setVisibility(View.VISIBLE);button.setText("فارسی است");button.setEnabled(true);return;}
                String source=TranslateLanguage.fromLanguageTag(tag);
                if(source==null&&tag.contains("-"))source=TranslateLanguage.fromLanguageTag(tag.substring(0,tag.indexOf('-')));
                if(source==null){button.setText("زبان پشتیبانی نمی‌شود");button.setEnabled(true);return;}
                Translator translator=Translation.getClient(new TranslatorOptions.Builder().setSourceLanguage(source).setTargetLanguage(TranslateLanguage.PERSIAN).build());
                button.setText("دریافت مدل ترجمه…");
                translator.downloadModelIfNeeded(new DownloadConditions.Builder().build())
                    .addOnSuccessListener(v->{button.setText("در حال ترجمه…");translator.translate(article.title).addOnCompleteListener(task->{
                        translator.close();
                        if(task.isSuccessful()){
                            output.setText(task.getResult());
                            output.setVisibility(View.VISIBLE);
                            button.setText("ترجمه شد");
                        }else button.setText("ترجمه ناموفق بود");
                        button.setEnabled(true);
                    });})
                    .addOnFailureListener(e->{translator.close();button.setText("دانلود مدل ناموفق بود");button.setEnabled(true);});
            })
            .addOnFailureListener(e->{button.setText("تشخیص زبان ناموفق بود");button.setEnabled(true);});
    }

    private void get(String url,Consumer<String> callback){
        io.execute(()->{
            String result=null;
            try(Response response=http.newCall(new Request.Builder().url(url).header("User-Agent","WorldWindow/1.0 (Android)").build()).execute()){
                if(response.isSuccessful()&&response.body()!=null)result=response.body().string();
            }catch(Exception ignored){}
            String value=result;
            main.post(()->callback.accept(value));
        });
    }

    private boolean isSelected(Country c){return selected!=null&&selected.code.equals(c.code);}
    private Country findCountry(String code){for(Country c:countries)if(c.code.equals(code))return c;return null;}
    private String enc(String s){try{return java.net.URLEncoder.encode(s,"UTF-8");}catch(Exception e){return s;}}
    private String localTime(Country c){
        try{
            SimpleDateFormat f=new SimpleDateFormat("HH:mm",Locale.getDefault());
            f.setTimeZone(TimeZone.getTimeZone(c.timezone));
            return "ساعت محلی: "+f.format(new Date());
        }catch(Exception e){return "ساعت محلی";}
    }
    private String formatDate(String raw){
        try{
            SimpleDateFormat in=new SimpleDateFormat("yyyyMMdd'T'HHmmss'Z'",Locale.US);
            in.setTimeZone(TimeZone.getTimeZone("UTC"));
            Date d=in.parse(raw);
            SimpleDateFormat out=new SimpleDateFormat("dd MMM · HH:mm",Locale.getDefault());
            out.setTimeZone(TimeZone.getDefault());
            return d==null?"":out.format(d);
        }catch(Exception e){return "";}
    }
    private String weatherEmoji(int c){if(c==0)return "☀️";if(c<=3)return "⛅";if(c==45||c==48)return "🌫";if(c>=51&&c<=67)return "🌧";if(c>=71&&c<=86)return "❄️";if(c>=95)return "⛈";return "🌤";}
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
    private LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private TextView label(String t,int size,int color,boolean bold){
        TextView v=new TextView(this);
        v.setText(t);
        v.setTextSize(size);
        v.setTextColor(color);
        v.setTypeface(Typeface.DEFAULT,bold?Typeface.BOLD:Typeface.NORMAL);
        v.setGravity(Gravity.CENTER_VERTICAL|Gravity.RIGHT);
        v.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);
        return v;
    }
    private void addText(LinearLayout target,String t,int size,int color,boolean bold,int top,int bottom){
        TextView v=label(t,size,color,bold);
        target.addView(v,margin(-1,-2,0,top,0,bottom));
    }
    private MaterialCardView card(){
        MaterialCardView c=new MaterialCardView(this);
        c.setCardBackgroundColor(SURFACE);
        c.setStrokeColor(Color.rgb(42,57,82));
        c.setStrokeWidth(dp(1));
        c.setRadius(dp(16));
        c.setUseCompatPadding(false);
        return c;
    }
    private MaterialButton button(String text,boolean primary){
        MaterialButton b=new MaterialButton(this);
        b.setText(text);
        b.setTextSize(12);
        b.setAllCaps(false);
        b.setCornerRadius(dp(12));
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(primary?ACCENT:SURFACE2));
        b.setTextColor(primary?BG:TEXT);
        b.setMinHeight(dp(38));
        b.setInsetTop(0);
        b.setInsetBottom(0);
        b.setPadding(dp(12),0,dp(12),0);
        return b;
    }
    private GradientDrawable round(int color,int radius){
        GradientDrawable d=new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }
    private LinearLayout.LayoutParams margin(int w,int h,int left,int top,int right,int bottom){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(w<0?w:dp(w),h<0?h:dp(h));
        p.setMargins(dp(left),dp(top),dp(right),dp(bottom));
        return p;
    }

    @Override protected void onResume(){
        super.onResume();
        if(slider!=null&&slider.getChildCount()>1)slider.startFlipping();
    }
    @Override protected void onPause(){
        if(slider!=null)slider.stopFlipping();
        super.onPause();
    }
    @Override protected void onDestroy(){
        if(slider!=null)slider.stopFlipping();
        if(controllerFuture!=null)MediaController.releaseFuture(controllerFuture);
        io.shutdownNow();
        super.onDestroy();
    }

    private static class Country{
        String code,nameFa,nameEnglish,capital,flag,timezone;
        long population;
        double lat,lon;
        Country(String code,String nameFa,String english,String capital,String flag,long pop,double lat,double lon,String zone){
            this.code=code;this.nameFa=nameFa;this.nameEnglish=english;this.capital=capital;this.flag=flag;this.population=pop;this.lat=lat;this.lon=lon;this.timezone=zone;
        }
    }
    private static class Article{
        String title,url,domain,date,image;
        Article(String title,String url,String domain,String date,String image){this.title=title;this.url=url;this.domain=domain;this.date=date;this.image=image;}
    }
    private static class ImageInfo{
        String url,credit;
        ImageInfo(String url,String credit){this.url=url;this.credit=credit;}
    }
}

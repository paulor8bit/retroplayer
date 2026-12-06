package br.com.retroplayer;

import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.graphics.drawable.*;
import android.media.*;
import android.media.projection.*;
import android.net.Uri;
import android.os.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import org.json.*;

public class MainActivity extends Activity {
  final int bg = Ui.BG, panel = Ui.PANEL, lime = Ui.LIME, muted = Ui.MUTED;
  final Handler handler = new Handler(Looper.getMainLooper());
  PlayerService service;
  FrameLayout pages, artFrame;
  LinearLayout shell, root, chatRows, mini, roomPage, webPage;
  ScrollView playerPage;
  View libraryPage;
  TextView title, artist, elapsed, total, meta, status, link, queueTitle, importStatus, miniTitle,
      miniSubtitle, chatHint, headerSubtitle, webSummary;
  ImageView play, miniPlay, shuffle, repeat, artwork;
  SurfaceView video;
  SeekBar progress;
  Ui.SpriteView mascot;
  Ui.SpectrumView spectrum;
  TextView shuffleLed, repeatLed;
  View powerLed;
  FrameLayout parkSlot;
  Ui.ProgressTrace trace;
  TextView playbackState, lyricLine, lyricNext, lyricStatus, captureLabel;
  Button captureButton, sourceButton;
  LinearLayout recentRows;
  EditText message, search;
  ListView queue;
  QueueAdapter adapter;
  String nickname = "Anfitrião", lastError = "", query = "";
  long lastVersion = -1;
  int lastIndex = -2, lastChat = -1, tab = 0;
  boolean active, dragging;
  final ArrayList<Integer> visibleTracks = new ArrayList<>();
  final ArrayList<View> pageViews = new ArrayList<>();
  final ArrayList<LinearLayout> navItems = new ArrayList<>();
  int dp(float n) {
    return Ui.dp(this, n);
  }
  TextView text(String s, int size, int color) {
    return Ui.text(this, s, size, color);
  }
  LinearLayout vertical() {
    return Ui.column(this);
  }
  LinearLayout row() {
    return Ui.row(this);
  }
  void gap(LinearLayout l, int n) {
    Ui.gap(this, l, n);
  }
  Button button(String s, boolean primary, Runnable r) {
    return Ui.button(this, s, primary, r);
  }
  GradientDrawable shape(int color, int stroke) {
    GradientDrawable d = Ui.shape(this, color, 8);
    d.setStroke(dp(1), stroke);
    return d;
  }
  @Override
  public void onCreate(Bundle saved) {
    super.onCreate(saved);
    getWindow().setStatusBarColor(bg);
    getWindow().setNavigationBarColor(panel);
    nickname = getPreferences(0).getString("nickname", "Anfitrião");
    startForegroundService(new Intent(this, PlayerService.class));
    build();
    handler.postDelayed(new java.lang.Runnable() { public void run() { handleInvite(getIntent()); } }, 250);
    if (saved != null)
      switchTab(saved.getInt("tab", 0));
    if (Build.VERSION.SDK_INT >= 33
        && checkSelfPermission("android.permission.POST_NOTIFICATIONS")
            != PackageManager.PERMISSION_GRANTED)
      requestPermissions(new String[] {"android.permission.POST_NOTIFICATIONS"}, 4);
  }
  void weight(LinearLayout l, View v) {
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(48), 1);
    p.setMargins(dp(4), 0, dp(4), 0);
    l.addView(v, p);
  }
  LinearLayout padded() {
    LinearLayout l = vertical();
    l.setPadding(dp(20), dp(8), dp(20), dp(22));
    return l;
  }
  ScrollView scroller(LinearLayout content) {
    ScrollView s = new ScrollView(this);
    s.setFillViewport(true);
    s.setClipToPadding(false);
    s.setVerticalScrollBarEnabled(false);
    s.addView(content);
    return s;
  }
  void section(LinearLayout parent, String label) {
    TextView t = Ui.label(this, label);
    parent.addView(t);
    gap(parent, 12);
  }
  void icon(LinearLayout parent, String kind, int color, Runnable action, int size) {
    ImageView v = Ui.iconButton(this, kind, color, action);
    parent.addView(v, new LinearLayout.LayoutParams(dp(size), dp(size)));
  }
  ImageView deckKey(LinearLayout parent, String kind, int color, Runnable action, String label, float weight) {
    ImageView v = Ui.icon(this, kind, color, 22);
    v.setBackground(Ui.ripple(this, Ui.RAISED, 10));
    v.setOnClickListener(new android.view.View.OnClickListener() { public void onClick(android.view.View w) { action.run(); } });
    v.setContentDescription(label);
    v.setElevation(dp(2));
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(52), weight);
    p.setMargins(dp(3), 0, dp(3), 0);
    parent.addView(v, p);
    return v;
  }
  void build() {
    shell = vertical();
    shell.setBackgroundColor(bg);
    setContentView(shell);
    LinearLayout header = row();
    header.setBackground(Ui.shape(this, Ui.PANEL, 16));
    header.setPadding(dp(14), dp(6), dp(8), dp(6));
    ImageView mark = Ui.icon(this, "headphones", lime, 25);
    header.addView(mark, new LinearLayout.LayoutParams(dp(38), dp(48)));
    LinearLayout heading = vertical();
    TextView brand = text("RETROPLAYER", 26, Ui.TEXT);
    brand.setTypeface(Ui.display(this), Typeface.BOLD);
    brand.setLetterSpacing(.12f);
    brand.setShadowLayer(dp(2), 0, dp(1), 0xff000000);
    brand.setSingleLine(true);
    heading.addView(brand);
    headerSubtitle = Ui.label(this, "Música fica melhor com companhia");
    headerSubtitle.setTextSize(11);
    heading.addView(headerSubtitle);
    header.addView(heading, new LinearLayout.LayoutParams(0, -2, 1));
    icon(header, "plus", Ui.TEXT, new java.lang.Runnable() { public void run() { MainActivity.this.addMenu(); } }, 44);
    icon(header, "more", Ui.TEXT, new java.lang.Runnable() { public void run() { MainActivity.this.menu(); } }, 40);
    LinearLayout.LayoutParams headerParams = new LinearLayout.LayoutParams(-1, dp(72));
    headerParams.setMargins(dp(14), dp(4), dp(14), dp(12));
    shell.addView(header, headerParams);
    pages = new FrameLayout(this);
    shell.addView(pages, new LinearLayout.LayoutParams(-1, 0, 1));
    buildPlayer();
    buildLibrary();
    buildRoom();
    buildWeb();
    for (View view : pageViews) pages.addView(view, new FrameLayout.LayoutParams(-1, -1));
    mini = row();
    mini.setPadding(dp(12), dp(6), dp(10), dp(6));
    mini.setBackground(shape(Ui.PANEL, Ui.LINE));
    LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(-1, dp(68));
    mp.setMargins(dp(12), dp(4), dp(12), dp(6));
    shell.addView(mini, mp);
    ImageView cover = new ImageView(this);
    cover.setImageResource(R.drawable.album_art);
    cover.setScaleType(ImageView.ScaleType.CENTER_CROP);
    cover.setBackground(Ui.shape(this, bg, 9));
    cover.setClipToOutline(true);
    mini.addView(cover, new LinearLayout.LayoutParams(dp(48), dp(48)));
    LinearLayout ml = vertical();
    ml.setPadding(dp(12), 0, dp(6), 0);
    miniTitle = text("Sua música está aqui", 13, Ui.TEXT);
    miniTitle.setMaxLines(1);
    miniTitle.setEllipsize(TextUtils.TruncateAt.END);
    ml.addView(miniTitle);
    miniSubtitle = text("Escolha um arquivo para começar", 11, muted);
    ml.addView(miniSubtitle);
    mini.addView(ml, new LinearLayout.LayoutParams(0, -2, 1));
    miniPlay = Ui.iconButton(this, "play", lime, new java.lang.Runnable() { public void run() {
      if (service != null)
        service.controlToggle();
    } });
    miniPlay.setContentDescription("Reproduzir ou pausar");
    mini.addView(miniPlay, new LinearLayout.LayoutParams(dp(46), dp(46)));
    icon(mini, "next", Ui.TEXT, new java.lang.Runnable() { public void run() {
      if (service != null)
        service.next(1);
    } }, 42);
    mini.setOnClickListener(new android.view.View.OnClickListener() { public void onClick(android.view.View v) {if(service!=null&&service.browser!=null&&!service.browser.guestUrl.isEmpty())openBrowser();else switchTab(0);} });
    LinearLayout nav = row();
    nav.setPadding(dp(8), dp(2), dp(8), dp(4));
    nav.setBackground(Ui.shape(this, Ui.PANEL, 0));
    String[] names = {"Player", "Biblioteca", "Sala", "Explorar"},
             icons = {"headphones", "library", "room", "web"};
    for (int i = 0; i < 4; i++) {
      final int n = i;
      LinearLayout item = vertical();
      item.setGravity(Gravity.CENTER);
      item.setBackground(Ui.ripple(this, Color.TRANSPARENT, 16));
      ImageView image = Ui.icon(this, icons[i], muted, 21);
      item.addView(image, new LinearLayout.LayoutParams(dp(38), dp(34)));
      TextView label = text(names[i].toUpperCase(Locale.ROOT), 10, muted);
      label.setLetterSpacing(.1f);
      item.addView(label);
      item.setOnClickListener(new android.view.View.OnClickListener() { public void onClick(android.view.View v) { switchTab(n); } });
      item.setContentDescription(names[i]);
      navItems.add(item);
      LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(0, dp(56), 1);
      ip.setMargins(dp(3), dp(3), dp(3), dp(3));
      nav.addView(item, ip);
    }
    shell.addView(nav);
    parkSlot = new FrameLayout(this);
    parkSlot.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
    shell.addView(parkSlot, new LinearLayout.LayoutParams(1, 1));
    switchTab(0);
  }
  void buildPlayer() {
    root = padded();
    // ---- Deck face plate -------------------------------------------------------------
    LinearLayout deck = vertical();
    deck.setPadding(dp(12), dp(10), dp(12), dp(14));
    deck.setBackground(Ui.shape(this, Ui.RAISED, 18));
    deck.setElevation(dp(6));
    LinearLayout plate = row();
    TextView model = text("RP-2000  STEREO CASSETTE \u00B7 CD \u00B7 NET", 10, muted);
    model.setTypeface(Ui.mono(this)); model.setLetterSpacing(.12f);
    plate.addView(model, new LinearLayout.LayoutParams(0, -2, 1));
    powerLed = new View(this);
    GradientDrawable led = new GradientDrawable(); led.setShape(GradientDrawable.OVAL); led.setColor(Ui.LED);
    powerLed.setBackground(led);
    plate.addView(powerLed, new LinearLayout.LayoutParams(dp(8), dp(8)));
    TextView power = text(" POWER", 9, muted); power.setTypeface(Ui.mono(this)); plate.addView(power);
    deck.addView(plate);
    gap(deck, 8);
    // ---- VFD display -----------------------------------------------------------------
    LinearLayout screen = vertical();
    screen.setBackground(Ui.lcd(this));
    screen.setPadding(dp(12), dp(9), dp(12), dp(10));
    LinearLayout flags = row();
    playbackState = Ui.lcdText(this, "\u25A0 STOP", 11);
    flags.addView(playbackState, new LinearLayout.LayoutParams(0, -2, 1));
    meta = Ui.indicator(this, "BIBLIOTECA"); flags.addView(meta);
    shuffleLed = Ui.indicator(this, "  SHUF"); flags.addView(shuffleLed);
    repeatLed = Ui.indicator(this, "  REP"); flags.addView(repeatLed);
    screen.addView(flags);
    gap(screen, 4);
    LinearLayout readout = row();
    artwork = new ImageView(this);
    artwork.setImageResource(R.drawable.album_art);
    artwork.setScaleType(ImageView.ScaleType.CENTER_CROP);
    artwork.setBackground(Ui.shape(this, Ui.LCD_BG, 8)); artwork.setClipToOutline(true);
    artwork.setAlpha(.92f);
    readout.addView(artwork, new LinearLayout.LayoutParams(dp(74), dp(74)));
    LinearLayout clockBox = vertical();
    clockBox.setPadding(dp(12), 0, dp(6), 0);
    elapsed = Ui.lcdText(this, "00:00", 44);
    elapsed.setIncludeFontPadding(false);
    clockBox.addView(elapsed);
    total = Ui.lcdText(this, "/ 00:00", 12); total.setTextColor(0xff3fae7a);
    clockBox.addView(total);
    readout.addView(clockBox, new LinearLayout.LayoutParams(-2, -2));
    spectrum = new Ui.SpectrumView(this);
    readout.addView(spectrum, new LinearLayout.LayoutParams(0, dp(64), 1));
    screen.addView(readout);
    gap(screen, 8);
    title = Ui.lcdText(this, "INSIRA UMA FITA \u2022 ESCOLHA SUA MUSICA", 17);
    title.setSingleLine(true); title.setEllipsize(TextUtils.TruncateAt.MARQUEE);
    title.setMarqueeRepeatLimit(-1); title.setHorizontallyScrolling(true); title.setSelected(true);
    title.setTypeface(Ui.mono(this));
    screen.addView(title, new LinearLayout.LayoutParams(-1, -2));
    artist = Ui.lcdText(this, "Sua biblioteca, suas descobertas, sua companhia.", 11);
    artist.setTextColor(0xff3fae7a); artist.setSingleLine(true); artist.setEllipsize(TextUtils.TruncateAt.END);
    screen.addView(artist);
    deck.addView(screen);
    gap(deck, 10);
    // ---- Tape counter / seek groove --------------------------------------------------
    progress=new SeekBar(this);progress.setPadding(dp(10),0,dp(10),0);
    GradientDrawable groove = new GradientDrawable(); groove.setColor(0xff0a0a0b); groove.setCornerRadius(dp(3));
    GradientDrawable fill = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{0xffb36b10, Ui.ORANGE}); fill.setCornerRadius(dp(3));
    LayerDrawable track = new LayerDrawable(new Drawable[]{groove, new ClipDrawable(fill, Gravity.START, ClipDrawable.HORIZONTAL)});
    track.setId(0, android.R.id.background); track.setId(1, android.R.id.progress);
    progress.setProgressDrawable(track);
    GradientDrawable knob = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0xffe9e6df, 0xff8d8a84});
    knob.setSize(dp(14), dp(24)); knob.setCornerRadius(dp(3)); knob.setStroke(dp(1), 0xff2a2a2a);
    progress.setThumb(knob);
    progress.setMaxHeight(dp(6)); progress.setMinHeight(dp(6));
    progress.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
      public void onProgressChanged(SeekBar b,int n,boolean user){if(user)elapsed.setText(clock(n/1000));}
      public void onStartTrackingTouch(SeekBar b){dragging=true;}
      public void onStopTrackingTouch(SeekBar b){dragging=false;if(service!=null)service.controlSeek(b.getProgress());}
    });
    deck.addView(progress,new LinearLayout.LayoutParams(-1,dp(34)));
    gap(deck, 6);
    // ---- Piano-key transport ---------------------------------------------------------
    LinearLayout controls=row();controls.setGravity(Gravity.CENTER);
    shuffle=deckKey(controls,"shuffle",Ui.TEXT,new java.lang.Runnable() { public void run() {if(service!=null){service.shuffle=!service.shuffle;updateModeIcons();}} },"Alternar reprodução aleatória",.8f);
    deckKey(controls,"previous",Ui.TEXT,new java.lang.Runnable() { public void run() {if(service!=null)service.next(-1);} },"Faixa anterior",1);
    play=deckKey(controls,"play",0xff1a1206,new java.lang.Runnable() { public void run() {if(service!=null)service.controlToggle();} },"Reproduzir, pausar ou parar transmissão",1.35f);
    play.setBackground(Ui.ripple(this,Ui.ORANGE,10));
    deckKey(controls,"next",Ui.TEXT,new java.lang.Runnable() { public void run() {if(service!=null)service.next(1);} },"Próxima faixa",1);
    repeat=deckKey(controls,"repeat",Ui.TEXT,new java.lang.Runnable() { public void run() {if(service!=null){service.repeat=!service.repeat;updateModeIcons();}} },"Alternar repetição",.8f);
    deck.addView(controls, new LinearLayout.LayoutParams(-1, dp(58)));
    root.addView(deck);
    gap(root, 14);
    artFrame = new FrameLayout(this); artFrame.setBackground(Ui.lcd(this)); artFrame.setClipToOutline(true);
    video = new SurfaceView(this); video.setVisibility(View.GONE);
    artFrame.addView(video,new FrameLayout.LayoutParams(-1,-1,Gravity.CENTER));
    video.getHolder().addCallback(new SurfaceHolder.Callback(){
      public void surfaceCreated(SurfaceHolder h){if(service!=null)service.attach(h.getSurface());}
      public void surfaceChanged(SurfaceHolder h,int f,int w,int ht){if(service!=null)service.attach(h.getSurface());}
      public void surfaceDestroyed(SurfaceHolder h){if(service!=null)service.attach(null);}
    });
    artFrame.setVisibility(View.GONE);root.addView(artFrame,new LinearLayout.LayoutParams(-1,dp(210)));
    gap(root,20);
    LinearLayout actions=row();weight(actions,button("Adicionar música",false,new java.lang.Runnable() { public void run() { MainActivity.this.addMenu(); } }));weight(actions,button("Ouvir junto",true,new java.lang.Runnable() { public void run() { switchTab(2); } }));root.addView(actions);
    gap(root,10);sourceButton=button("Abrir YouTube Music",false,new java.lang.Runnable() { public void run() { MainActivity.this.currentMusic(); } });root.addView(sourceButton);
    gap(root,22);
    LinearLayout lyricsCard=vertical();lyricsCard.setPadding(dp(20),dp(20),dp(20),dp(20));lyricsCard.setBackground(Ui.shape(this,panel,20));
    lyricsCard.addView(Ui.label(this,"LETRA DA MÚSICA"));gap(lyricsCard,14);
    lyricLine=text("Cada verso, no seu tempo.",24,Ui.TEXT);lyricLine.setMaxLines(7);lyricsCard.addView(lyricLine);
    gap(lyricsCard,10);lyricNext=text("",18,muted);lyricsCard.addView(lyricNext);
    gap(lyricsCard,12);lyricStatus=text("",12,muted);lyricsCard.addView(lyricStatus);gap(lyricsCard,12);
    lyricsCard.addView(button("Ver letra e ajustar",false,new java.lang.Runnable() { public void run() { MainActivity.this.lyricsMenu(); } }));root.addView(lyricsCard);
    gap(root,24);section(root,"NA SUA FILA");recentRows=vertical();root.addView(recentRows);
    gap(root,12);playerPage=scroller(root);pageViews.add(playerPage);
  }
  void updateRecent() {
    if (recentRows == null)
      return;
    recentRows.removeAllViews();
    if (service == null || service.tracks.isEmpty()) {
      recentRows.addView(text("Nenhum arquivo na fila.\nUse + para abrir sua coleção.", 13, muted));
      return;
    }
    for (int i = service.tracks.size() - 1; i >= Math.max(0, service.tracks.size() - 3); i--) {
      final int at = i;
      PlayerService.Track track = service.tracks.get(i);
      LinearLayout item = row();
      item.setPadding(dp(6), dp(8), dp(6), dp(8));
      ImageView cover = new ImageView(this);
      cover.setImageResource(R.drawable.album_art);
      cover.setScaleType(ImageView.ScaleType.CENTER_CROP);
      item.addView(cover, new LinearLayout.LayoutParams(dp(48), dp(48)));
      LinearLayout labels = vertical();
      labels.setPadding(dp(12), 0, 0, 0);
      TextView name = text(track.name, 17, lime);
      name.setTypeface(Ui.display(this));
      name.setMaxLines(1);
      name.setEllipsize(TextUtils.TruncateAt.END);
      labels.addView(name);
      labels.addView(Ui.label(this,
          ("https".equals(track.uri.getScheme()) ? "INTERNET" : "ARQUIVO LOCAL") + " // "
              + (i + 1)));
      item.addView(labels, new LinearLayout.LayoutParams(0, -2, 1));
      item.setBackground(Ui.ripple(this, bg, 6));
      item.setOnClickListener(new android.view.View.OnClickListener() { public void onClick(android.view.View v) { service.select(at); } });
      recentRows.addView(item);
      View line = new View(this);
      line.setBackgroundColor(Ui.LINE);
      recentRows.addView(line, new LinearLayout.LayoutParams(-1, dp(1)));
    }
  }
  void buildLibrary() {
    LinearLayout l = padded();
    LinearLayout heading = row();
    TextView t = text("Sua biblioteca", 25, Ui.TEXT);
    t.setTypeface(Ui.display(this));
    heading.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
    icon(heading, "more", muted,
        new java.lang.Runnable() { public void run() { new AlertDialog.Builder(MainActivity.this)
                .setItems(new String[] {"Adicionar um arquivo", "Adicionar vários arquivos",
                              "Adicionar uma pasta", "Limpar lista de reprodução"},
                    new android.content.DialogInterface.OnClickListener() { public void onClick(android.content.DialogInterface d, int n) {
                      if (n == 0) { pick(false); }
                      if (n == 1) { pick(true); }
                      if (n == 2) { pickFolder(); }
                      if (n == 3) { clearQueue(); }
                    } })
                .show(); } },
        40);
    l.addView(heading);
    gap(l, 6);
    queueTitle = text("Sua coleção e as escolhas da sala", 13, muted);
    l.addView(queueTitle);
    gap(l, 17);
    LinearLayout add = row();
    weight(add, button("Um arquivo", false, new java.lang.Runnable() { public void run() { pick(false); } }));
    Button folder = button("Escolher pasta", true, new java.lang.Runnable() { public void run() { MainActivity.this.pickFolder(); } });
    weight(add, folder);
    l.addView(add);
    gap(l, 14);
    LinearLayout find = row();
    find.setBackground(Ui.shape(this, panel, 13));
    find.addView(Ui.icon(this, "search", muted, 20), new LinearLayout.LayoutParams(dp(43), dp(44)));
    search = new EditText(this);
    search.setSingleLine();
    search.setTextSize(14);
    search.setHint("Buscar na lista de reprodução");
    search.setHintTextColor(muted);
    search.setTextColor(Ui.TEXT);
    search.setBackgroundColor(Color.TRANSPARENT);
    find.addView(search, new LinearLayout.LayoutParams(0, dp(46), 1));
    l.addView(find);
    search.addTextChangedListener(new TextWatcher() {
      public void beforeTextChanged(CharSequence s, int a, int c, int f) {}
      public void onTextChanged(CharSequence s, int a, int b, int c) {
        query = s.toString().toLowerCase(Locale.ROOT);
        filterQueue();
      }
      public void afterTextChanged(Editable e) {}
    });
    gap(l, 8);
    LinearLayout importRow = row();
    importStatus = text("", 12, lime);
    importRow.addView(importStatus, new LinearLayout.LayoutParams(0, -2, 1));
    ImageView cancel = Ui.iconButton(this, "close", muted, new java.lang.Runnable() { public void run() {
      if (service != null && service.importing)
        service.cancelImport.set(true);
    } });
    cancel.setContentDescription("Cancelar importação de pasta");
    importRow.addView(cancel, new LinearLayout.LayoutParams(dp(36), dp(32)));
    l.addView(importRow);
    FrameLayout listHolder = new FrameLayout(this);
    l.addView(listHolder, new LinearLayout.LayoutParams(-1, 0, 1));
    queue = new ListView(this);
    queue.setDivider(null);
    queue.setCacheColorHint(bg);
    queue.setSelector(Ui.ripple(this, Color.TRANSPARENT, 12));
    adapter = new QueueAdapter();
    queue.setAdapter(adapter);
    listHolder.addView(queue, new FrameLayout.LayoutParams(-1, -1));
    LinearLayout empty = vertical();
    empty.setGravity(Gravity.CENTER);
    mascot = new Ui.SpriteView(this);
    empty.addView(mascot, new LinearLayout.LayoutParams(dp(155), dp(155)));
    TextView emptyTitle = text("Sua próxima faixa mora aqui.", 18, Ui.TEXT);
    emptyTitle.setGravity(Gravity.CENTER);
    empty.addView(emptyTitle);
    gap(empty, 8);
    TextView hint =
        text("Escolha um arquivo ou uma pasta.\nMúsicas e vídeos entram na mesma fila.", 13, muted);
    hint.setGravity(Gravity.CENTER);
    empty.addView(hint);
    listHolder.addView(empty, new FrameLayout.LayoutParams(-1, -1));
    queue.setEmptyView(empty);
    queue.setOnItemClickListener(new android.widget.AdapterView.OnItemClickListener() { public void onItemClick(android.widget.AdapterView<?> p, android.view.View v, int n, long id) {
      if (service != null) {
        service.select(visibleTracks.get(n));
        switchTab(0);
      }
    } });
    queue.setOnItemLongClickListener(new android.widget.AdapterView.OnItemLongClickListener() { public boolean onItemLongClick(android.widget.AdapterView<?> p, android.view.View v, int n, long id) {
      if (service == null)
        return true;
      int at = visibleTracks.get(n);
      new AlertDialog.Builder(MainActivity.this)
          .setTitle(service.tracks.get(at).name)
          .setItems(new String[] {"Reproduzir agora", "Remover da lista"},
              new android.content.DialogInterface.OnClickListener() { public void onClick(android.content.DialogInterface d, int w) {
                if (service == null)
                  return;
                if (w == 0)
                  service.select(at);
                else
                  service.removeTrack(at);
              } })
          .show();
      return true;
    } });
    libraryPage = l;
    pageViews.add(l);
  }
  void buildRoom() {
    roomPage = padded();
    section(roomPage, "OUVIR JUNTO");
    LinearLayout heading = row();
    TextView t = text("A mesma frequência.", 24, Ui.TEXT);
    t.setTypeface(Ui.display(this));
    heading.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
    roomPage.addView(heading);
    TextView desc =
        text("Crie uma sala e mande o link. Quem entrar pode ouvir, assistir e conversar com você.",
            13, muted);
    desc.setLineSpacing(dp(3), 1);
    roomPage.addView(desc);
    gap(roomPage, 18);
    LinearLayout roomCard = vertical();
    roomCard.setPadding(dp(16), dp(14), dp(16), dp(14));
    roomCard.setBackground(shape(panel, Ui.LINE));
    status = text("Sala fechada", 13, lime);
    roomCard.addView(status);
    gap(roomCard, 8);
    link = text("Seu link aparece aqui quando a sala ficar online.", 12, muted);
    link.setTextIsSelectable(true);
    roomCard.addView(link);
    gap(roomCard, 14);
    LinearLayout actions = row();
    weight(actions, button("Criar / encerrar", true, new java.lang.Runnable() { public void run() {
      if (service != null) {
        if (service.room)
          service.closeRoom();
        else
          service.openRoom();
      }
    } }));
    weight(actions, button("Convidar", false, new java.lang.Runnable() { public void run() { MainActivity.this.share(); } }));
    roomCard.addView(actions);
    gap(roomCard, 8);
    LinearLayout more = row();
    weight(more, button("Copiar link", false, new java.lang.Runnable() { public void run() { MainActivity.this.copyLink(); } }));
    weight(more, button("Entrar por link", false, new java.lang.Runnable() { public void run() { MainActivity.this.join(); } }));
    roomCard.addView(more);
    roomPage.addView(roomCard);
    gap(roomPage, 20);
    LinearLayout sourceCard=vertical();sourceCard.setPadding(dp(18),dp(18),dp(18),dp(18));sourceCard.setBackground(Ui.shape(this,panel,20));
    sourceCard.addView(text("Som de outros apps",19,Ui.TEXT));gap(sourceCard,8);
    sourceCard.addView(text("Transmita o áudio permitido pelo Android para quem está na sala. O microfone não é utilizado.",13,muted));gap(sourceCard,12);
    captureLabel=text("Disponível no Android 10 ou superior",12,muted);sourceCard.addView(captureLabel);gap(sourceCard,12);
    captureButton=button("Transmitir áudio de outro app",true,new java.lang.Runnable() { public void run() { MainActivity.this.captureFlow(); } });sourceCard.addView(captureButton);roomPage.addView(sourceCard);
    gap(roomPage,18);
    roomPage.addView(text("Uma fila feita por todos",20,Ui.TEXT));gap(roomPage,7);
    roomPage.addView(text("Os convidados podem adicionar links do YouTube Music e enviar músicas do celular. Você controla a reprodução e pode remover faixas na Biblioteca.",13,muted));gap(roomPage,10);
    roomPage.addView(button("Gerenciar fila da sala",false,new java.lang.Runnable() { public void run() { switchTab(1); } }));
    gap(roomPage, 18);
    LinearLayout chatTitle = row();
    chatTitle.addView(Ui.label(this, "CONVERSA DA SALA"), new LinearLayout.LayoutParams(0, -2, 1));
    chatTitle.addView(
        button("Seu nome", false, new java.lang.Runnable() { public void run() { MainActivity.this.name(); } }), new LinearLayout.LayoutParams(-2, dp(36)));
    roomPage.addView(chatTitle);
    gap(roomPage, 10);
    ScrollView chatScroll = new ScrollView(this);
    chatRows = vertical();
    chatScroll.addView(chatRows);
    roomPage.addView(chatScroll, new LinearLayout.LayoutParams(-1, dp(240)));
    gap(roomPage, 8);
    LinearLayout compose = row();
    compose.setPadding(dp(12), dp(4), dp(4), dp(4));
    compose.setBackground(Ui.shape(this, panel, 18));
    message = new EditText(this);
    message.setTextColor(Ui.TEXT);
    message.setHintTextColor(muted);
    message.setHint("Enviar uma mensagem…");
    message.setTextSize(14);
    message.setMaxLines(3);
    message.setBackgroundColor(Color.TRANSPARENT);
    compose.addView(message, new LinearLayout.LayoutParams(0, -2, 1));
    ImageView send = Ui.iconButton(this, "forward", lime, new java.lang.Runnable() { public void run() {
      if (service == null || !service.room) {
        toast("Crie uma sala para conversar.");
        return;
      }
      String value = message.getText().toString().trim();
      if (!value.isEmpty()) {
        service.chat(nickname, value);
        message.setText("");
      }
    } });
    send.setContentDescription("Enviar mensagem");
    compose.addView(send, new LinearLayout.LayoutParams(dp(44), dp(44)));
    roomPage.addView(compose);
    pageViews.add(scroller(roomPage));
  }
  void buildWeb() {
    webPage=padded();gap(webPage,10);
    webPage.addView(text("Seu próximo favorito.",28,Ui.TEXT));gap(webPage,8);
    webPage.addView(text("Descubra músicas e leve suas escolhas para a sala.",14,muted));gap(webPage,24);
    LinearLayout card=vertical();card.setPadding(dp(22),dp(24),dp(22),dp(24));card.setBackground(Ui.shape(this,panel,22));
    card.addView(Ui.label(this,"CATÁLOGO ONLINE"));gap(card,14);card.addView(text("YouTube Music",26,Ui.TEXT));gap(card,8);
    card.addView(text("Pesquise artistas, álbuns e músicas. Adicione um link à fila para ouvir com seus convidados.",14,muted));gap(card,20);
    card.addView(button("Buscar música",true,new java.lang.Runnable() { public void run() { MainActivity.this.searchMusic(); } }));gap(card,10);
    card.addView(button("Abrir YouTube Music",false,new java.lang.Runnable() { public void run() { music("https://music.youtube.com/"); } }));webPage.addView(card);
    gap(webPage,16);webPage.addView(button("Adicionar link à fila",false,new java.lang.Runnable() { public void run() { MainActivity.this.remote(); } }));gap(webPage,10);
    webPage.addView(button("Navegador e favoritos",false,new java.lang.Runnable() { public void run() { MainActivity.this.openBrowser(); } }));gap(webPage,24);
    webSummary=text("Arquivos locais continuam tocando em segundo plano.",13,muted);webPage.addView(webSummary);
    pageViews.add(scroller(webPage));
  }
  void switchTab(int n) {
    tab = n;
    for (int i = 0; i < pageViews.size(); i++)
      pageViews.get(i).setVisibility(i == n ? View.VISIBLE : View.GONE);
    if (mini != null)
      mini.setVisibility(n == 0 ? View.GONE : View.VISIBLE);
    String[] icons = {"headphones", "library", "room", "web"};
    for (int i = 0; i < navItems.size(); i++) {
      LinearLayout item = navItems.get(i);
      ((ImageView) item.getChildAt(0))
          .setImageDrawable(new Ui.Glyph(icons[i], i == n ? lime : muted));
      ((TextView) item.getChildAt(1)).setTextColor(i == n ? lime : muted);
      item.setBackground(i == n ? Ui.shape(this, Ui.LCD_BG, 12) : Ui.ripple(this, Color.TRANSPARENT, 16));
    }
    if (n == 1)
      filterQueue();
  }
  void updateModeIcons() {
    if (service == null)
      return;
    shuffle.setImageDrawable(new Ui.Glyph("shuffle", service.shuffle ? lime : muted));
    repeat.setImageDrawable(new Ui.Glyph("repeat", service.repeat ? lime : muted));
    Ui.setLit(shuffleLed, service.shuffle);
    Ui.setLit(repeatLed, service.repeat);
  }
  void addMenu() {
    new AlertDialog.Builder(this)
        .setTitle("Adicionar à reprodução")
        .setItems(new String[] {"Selecionar um arquivo", "Selecionar vários arquivos",
                      "Escolher uma pasta e subpastas", "Abrir link de mídia / YouTube Music", "YouTube Music"},
            new android.content.DialogInterface.OnClickListener() { public void onClick(android.content.DialogInterface d, int n) {
              if (n == 0) { pick(false); }
              if (n == 1) { pick(true); }
              if (n == 2) { pickFolder(); }
              if (n == 3) { remote(); }
              if (n == 4)
                music("https://music.youtube.com/");
            } })
        .show();
  }
  void menu() {
    new AlertDialog.Builder(this)
        .setTitle("RetroPlayer")
        .setItems(new String[] {"Adicionar mídia", "Equalizador", "Navegador e favoritos",
                      "Limpar lista de reprodução", "Tocar com a tela apagada", "Sobre o RetroPlayer"},
            new android.content.DialogInterface.OnClickListener() { public void onClick(android.content.DialogInterface d, int n) {
              if (n == 0) { addMenu(); }
              if (n == 1) { equalizer(); }
              if (n == 2) { openBrowser(); }
              if (n == 3) { clearQueue(); }
              if (n == 4) { allowBackground(true); }
              if (n == 5)
                new AlertDialog.Builder(MainActivity.this)
                    .setTitle("RetroPlayer 2.1.1")
                    .setMessage(
                        "Música, vídeo e companhia.\n\nPlayer nativo para Android com pastas, "
                        + "favoritos, áudio em segundo plano, salas por link e chat.\n\nA "
                        + "reprodução de sites protegidos depende das regras de cada site.")
                    .setPositiveButton("Pronto", null)
                    .show();
            } })
        .show();
  }
  /** Asks Android to exempt the player from battery optimisation so web audio survives screen-off. */
  void allowBackground(boolean explicit) {
    PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
    if (pm.isIgnoringBatteryOptimizations(getPackageName())) {
      if (explicit) toast("Tudo certo: o RetroPlayer já pode tocar com a tela apagada.");
      return;
    }
    SharedPreferences prefs = getPreferences(0);
    if (!explicit && prefs.getBoolean("askedBattery", false)) return;
    prefs.edit().putBoolean("askedBattery", true).apply();
    try {
      startActivity(new Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
          Uri.parse("package:" + getPackageName())));
    } catch (Exception e) {
      try { startActivity(new Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)); }
      catch (Exception ignored) { toast("Abra Configurações > Bateria e libere o RetroPlayer."); }
    }
  }
  void pick(boolean multiple) {
    Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
    i.setType("*/*");
    i.putExtra(Intent.EXTRA_MIME_TYPES, new String[] {"audio/*", "video/*"});
    i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, multiple);
    i.addCategory(Intent.CATEGORY_OPENABLE);
    i.addFlags(
        Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
    startActivityForResult(i, 7);
  }
  void pickFolder() {
    if (service != null && service.importing) {
      toast("Uma pasta já está sendo importada.");
      switchTab(1);
      return;
    }
    Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
        | Intent.FLAG_GRANT_PREFIX_URI_PERMISSION);
    startActivityForResult(i, 8);
  }
  @Override
  protected void onActivityResult(int request, int result, Intent data) {
    super.onActivityResult(request, result, data);
    if (result != RESULT_OK || data == null)
      return;
    service = PlayerService.instance;
    if (service == null) {
      toast("O player está reiniciando. Tente novamente.");
      return;
    }
    if(request==30){
      if(Build.VERSION.SDK_INT>=29&&service.room)startForegroundService(new Intent(this,CaptureService.class).putExtra("grant",data));
      return;
    }
    if (request == 8 && data.getData() != null) {
      Uri tree = data.getData();
      persist(tree);
      service.importFolder(tree);
      switchTab(1);
    }
    if (request == 7) {
      if (data.getClipData() != null) {
        for (int i = 0; i < data.getClipData().getItemCount(); i++) {
          Uri uri = data.getClipData().getItemAt(i).getUri();
          persist(uri);
          service.add(uri);
        }
      } else if (data.getData() != null) {
        persist(data.getData());
        service.add(data.getData());
      }
      switchTab(1);
    }
  }
  void persist(Uri uri) {
    try {
      getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
    } catch (SecurityException e) {
      toast("O acesso a este arquivo pode precisar ser autorizado novamente.");
    }
  }
  void clearQueue() {
    new AlertDialog.Builder(this)
        .setTitle("Limpar lista?")
        .setMessage("Os arquivos continuam no celular.")
        .setNegativeButton("Cancelar", null)
        .setPositiveButton("Limpar",
            new android.content.DialogInterface.OnClickListener() { public void onClick(android.content.DialogInterface d, int w) {
              if (service != null)
                service.clearQueue();
            } })
        .show();
  }
  void copyLink() {
    if (service != null && !service.url.isEmpty()
        && service.tunnelStatus.startsWith("Sala online")) {
      ((android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE))
          .setPrimaryClip(ClipData.newPlainText("RetroPlayer", service.url));
      toast("Link copiado.");
    } else
      toast("Aguarde a sala ficar online.");
  }
  void currentMusic(){
    if(service!=null&&service.browser!=null&&!service.browser.guestUrl.isEmpty()){openBrowser();return;}
    if(service!=null&&service.index>=0&&!YouTubeLink.id(service.tracks.get(service.index).uri.toString()).isEmpty())music(service.tracks.get(service.index).uri.toString());
    else music("https://music.youtube.com/");
  }
  void music(String url) {
    allowBackground(false);
    startActivity(new Intent(this, BrowserActivity.class).putExtra("url", url));
  }
  void searchMusic() {
    EditText input = new EditText(this);
    input.setSingleLine(); input.setHint("Música, artista ou álbum");
    new AlertDialog.Builder(this).setTitle("Buscar no YouTube Music").setView(input)
        .setNegativeButton("Cancelar", null).setPositiveButton("Buscar", new android.content.DialogInterface.OnClickListener() { public void onClick(android.content.DialogInterface d, int w) {
          String q = input.getText().toString().trim();
          if (!q.isEmpty()) music("https://music.youtube.com/search?q=" + Uri.encode(q));
        } }).show();
  }
  void lyricsMenu() {
    if (service == null || service.currentKey().isEmpty()) { toast("Abra uma faixa primeiro."); return; }
    service.prepareLyrics(service.currentKey());
    new AlertDialog.Builder(this).setTitle("Letras da música")
        .setItems(new String[]{"Ver letra completa", "Buscar no LRCLIB", "Colar letra / LRC", "Adiantar letra 0,5 s", "Atrasar letra 0,5 s", "Apagar letra salva"}, new android.content.DialogInterface.OnClickListener() { public void onClick(android.content.DialogInterface d, int n) {
          if (n == 0) showLyrics();
          if (n == 1) findLyrics();
          if (n == 2) {
            EditText input = new EditText(MainActivity.this); input.setMinLines(6); input.setMaxLines(14);
            input.setHint("[00:12.50] Primeira linha…");
            final String key = service.lyricsKey;
            new AlertDialog.Builder(MainActivity.this).setTitle("Letra ou LRC").setView(input).setNegativeButton("Cancelar",null)
                .setPositiveButton("Salvar",new android.content.DialogInterface.OnClickListener() { public void onClick(android.content.DialogInterface dialog, int w) {
                  if (!key.equals(service.currentKey())) { toast("A faixa mudou. Abra as opções novamente."); return; }
                  String source = input.getText().toString();
                  if (source.length() > 60000) { toast("Use uma letra de até 60 mil caracteres."); return; }
                  service.setLyrics(source);
                } }).show();
          }
          if (n == 3) service.offsetLyrics(500);
          if (n == 4) service.offsetLyrics(-500);
          if (n == 5) service.setLyrics("");
        } }).show();
  }
  void findLyrics() {
    final String key = service.lyricsKey;
    String name = Lyrics.clean(service.browser != null && service.browser.active ? service.browser.pageTitle : service.tracks.get(service.index).name);
    String[] parts = name.split(" [-–—] ", 2);
    LinearLayout form = padded();
    EditText song = new EditText(this), singer = new EditText(this);
    song.setSingleLine(); singer.setSingleLine(); song.setHint("Título da música"); singer.setHint("Artista");
    song.setText(parts.length == 2 ? parts[1] : name); if (parts.length == 2) singer.setText(parts[0]);
    form.addView(song); form.addView(singer);
    new AlertDialog.Builder(this).setTitle("Buscar letra • LRCLIB").setView(form).setNegativeButton("Cancelar", null)
        .setPositiveButton("Buscar", new android.content.DialogInterface.OnClickListener() { public void onClick(android.content.DialogInterface d, int w) {
          if (!key.equals(service.currentKey())) { toast("A faixa mudou. Tente novamente."); return; }
          if (song.getText().toString().trim().isEmpty() || singer.getText().toString().trim().isEmpty()) { toast("Preencha título e artista."); return; }
          try { service.findLyrics(song.getText().toString().trim(), singer.getText().toString().trim(), new JSONObject(service.state).optDouble("duration")); } catch (Exception ignored) {}
        } }).show();
  }
  void showLyrics() {
    final Lyrics doc = service.lyrics;
    final String key = service.lyricsKey;
    LinearLayout content = padded();
    if (doc.lines.isEmpty()) content.addView(text(doc.plain.isEmpty() ? "Nenhuma letra salva. Use Buscar ou Colar LRC." : doc.plain, 20, Ui.TEXT));
    for (Lyrics.Line line : doc.lines) {
      TextView t = text(line.text.isEmpty() ? "♪" : line.text, 21, Ui.TEXT);
      t.setPadding(0,dp(12),0,dp(12));
      t.setOnClickListener(new android.view.View.OnClickListener() { public void onClick(android.view.View v) { if (key.equals(service.currentKey())) service.controlSeek((int)Math.max(0,line.time - service.lyricsOffset)); } });
      content.addView(t);
    }
    new AlertDialog.Builder(this).setTitle("Letra • toque em uma linha para avançar").setView(scroller(content)).setPositiveButton("Fechar",null).show();
  }
  void openBrowser() {
    startActivity(new Intent(this, BrowserActivity.class));
  }
  void remote() {
    EditText input = new EditText(this);
    input.setHint("https://site.com/musica.mp3");
    input.setInputType(
        android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_URI);
    new AlertDialog.Builder(this)
        .setTitle("Adicionar música por link")
        .setMessage("Cole um link de áudio, vídeo, YouTube ou YouTube Music.")
        .setView(input)
        .setNegativeButton("Cancelar", null)
        .setPositiveButton("Adicionar",
            new android.content.DialogInterface.OnClickListener() { public void onClick(android.content.DialogInterface d, int w) {
              Uri u = Uri.parse(input.getText().toString().trim());
              if (!"https".equals(u.getScheme()) || u.getHost() == null
                  || u.getUserInfo() != null) {
                toast("Use um link HTTPS direto válido.");
                return;
              }
              if (service != null) {
                if(service.enqueueRoomLink(u.toString(),"",nickname,service.token)){toast("Adicionado à fila.");switchTab(1);}
                else if(!service.room){
                  if(!YouTubeLink.id(u.toString()).isEmpty())service.addRemote(u.toString());
                  else service.addWebMedia(u.toString(),null,null,0);
                  switchTab(0);
                }else toast("Use um link direto de mídia ou YouTube Music.");
              }
            } })
        .show();
  }
  void filterQueue() {
    visibleTracks.clear();
    if (service != null)
      for (int i = 0; i < service.tracks.size(); i++)
        if (query.isEmpty() || service.tracks.get(i).name.toLowerCase(Locale.ROOT).contains(query))
          visibleTracks.add(i);
    if (adapter != null)
      adapter.notifyDataSetChanged();
  }
  class QueueAdapter extends BaseAdapter {
    public int getCount() {
      return visibleTracks.size();
    }
    public Object getItem(int n) {
      return service.tracks.get(visibleTracks.get(n));
    }
    public long getItemId(int n) {
      return visibleTracks.get(n);
    }
    public View getView(int n, View convert, ViewGroup parent) {
      LinearLayout item;
      if (convert == null) {
        item = row();
        item.setPadding(dp(8), dp(9), dp(8), dp(9));
        item.addView(Ui.icon(MainActivity.this, "music", muted, 22),
            new LinearLayout.LayoutParams(dp(46), dp(48)));
        LinearLayout labels = vertical();
        TextView name = text("", 14, Ui.TEXT);
        name.setMaxLines(1);
        name.setEllipsize(TextUtils.TruncateAt.END);
        labels.addView(name);
        gap(labels, 4);
        labels.addView(text("", 11, muted));
        item.addView(labels, new LinearLayout.LayoutParams(0, -2, 1));
        ImageView more = Ui.icon(MainActivity.this, "more", muted, 18);
        item.addView(more, new LinearLayout.LayoutParams(dp(32), dp(40)));
      } else
        item = (LinearLayout) convert;
      int at = visibleTracks.get(n);
      PlayerService.Track track = service.tracks.get(at);
      boolean current = at == service.index;
      LinearLayout labels = (LinearLayout) item.getChildAt(1);
      TextView name = (TextView) labels.getChildAt(0);
      name.setText(track.name);
      name.setTextColor(current ? lime : Ui.TEXT);
      TextView info = (TextView) labels.getChildAt(2);
      String origin = "https".equals(track.uri.getScheme()) ? "Internet"
          : track.mime.startsWith("video/")                   ? "Vídeo"
                                                              : "Áudio";
      info.setText((!YouTubeLink.id(track.uri.toString()).isEmpty()?"YouTube Music":origin)+" • "+track.author);
      item.setBackground(Ui.shape(MainActivity.this, current ? Ui.PANEL : bg, 8));
      ((ImageView) item.getChildAt(0))
          .setImageDrawable(new Ui.Glyph(current    ? "headphones"
                  : track.mime.startsWith("video/") ? "play"
                                                    : "music",
              current ? lime : muted));
      item.getChildAt(2).setOnClickListener(new android.view.View.OnClickListener() { public void onClick(android.view.View v) { new AlertDialog.Builder(MainActivity.this)
              .setTitle(track.name)
              .setItems(new String[] {"Reproduzir", "Remover da lista"},
                  new android.content.DialogInterface.OnClickListener() { public void onClick(android.content.DialogInterface d, int w) {
                    if (w == 0) {
                      service.select(at);
                      switchTab(0);
                    } else
                      service.removeTrack(at);
                  } })
              .show(); } });
      return item;
    }
  }
  void share() {
    if (service == null || service.url.isEmpty()
        || !service.tunnelStatus.startsWith("Sala online")) {
      toast("Aguarde a sala ficar online.");
      return;
    }
    Intent i = new Intent(Intent.ACTION_SEND);
    i.setType("text/plain");
    i.putExtra(
        Intent.EXTRA_TEXT, "Ouça comigo no RetroPlayer! Música, vídeo e chat: " + service.url);
    startActivity(Intent.createChooser(i, "Convidar para a sala"));
  }
  void captureFlow() {
    service=PlayerService.instance;
    if(service==null)return;
    if(service.capture!=null&&service.capture.running){service.stopCapture();return;}
    if(Build.VERSION.SDK_INT<29){toast("A captura de outros apps exige Android 10 ou superior.");return;}
    if(!service.room){toast("Crie uma sala antes de transmitir.");return;}
    new AlertDialog.Builder(this).setTitle("Transmitir o som do dispositivo")
        .setMessage("O Android vai pedir autorização para compartilhar áudio. Depois, abra o aplicativo que deseja ouvir.\n\nAlguns apps bloqueiam a captura e enviam silêncio. Não capturamos o microfone. Até 4 convidados podem ouvir esta fonte ao mesmo tempo. A transmissão estéreo usa cerca de 11 MB por minuto por ouvinte.")
        .setNegativeButton("Cancelar",null).setPositiveButton("Continuar",new android.content.DialogInterface.OnClickListener() { public void onClick(android.content.DialogInterface d, int w) { requestCapture(); } }).show();
  }
  void requestCapture() {
    if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
      requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO}, 31);
      return;
    }
    if (Build.VERSION.SDK_INT >= 29) {
      startActivityForResult(getSystemService(MediaProjectionManager.class).createScreenCaptureIntent(), 30);
    }
  }
  @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results){
    super.onRequestPermissionsResult(request,permissions,results);
    if(request==31){if(results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED)requestCapture();else toast("O Android exige permissão de áudio para capturar a reprodução.");}
  }
  void openGuest(String raw){
    String url=RoomLink.parse(raw);
    if(url.isEmpty()){toast("Use um link válido de sala RetroPlayer.");return;}
    Runnable enter=new java.lang.Runnable() { public void run() { startActivity(new Intent(MainActivity.this,BrowserActivity.class).putExtra("url",url).putExtra("room",true)); } };
    PlayerService owner=PlayerService.instance;
    if(owner!=null&&owner.room){
      if(url.equals(owner.url)){toast("Você é o anfitrião desta sala. Envie o convite para outro aparelho.");return;}
      new AlertDialog.Builder(this).setTitle("Entrar em outra sala?").setMessage("Sua sala atual será encerrada e os convidados perderão o acesso.")
          .setNegativeButton("Cancelar",null).setPositiveButton("Entrar",new android.content.DialogInterface.OnClickListener() { public void onClick(android.content.DialogInterface d, int w) {owner.closeRoom();enter.run();} }).show();
    }else enter.run();
  }
  void handleInvite(Intent intent){
    if(intent==null)return;
    String value=intent.getDataString();
    if(Intent.ACTION_SEND.equals(intent.getAction()))value=intent.getStringExtra(Intent.EXTRA_TEXT);
    if(value!=null&&!RoomLink.parse(value).isEmpty())openGuest(value);
  }
  @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);setIntent(intent);handleInvite(intent);}
  void join() {
    EditText input=new EditText(this);input.setSingleLine();input.setHint("Cole o convite recebido");
    new AlertDialog.Builder(this).setTitle("Entrar em uma sala").setMessage("Ouça e adicione músicas à fila sem sair do RetroPlayer.")
        .setView(input).setNegativeButton("Cancelar",null).setPositiveButton("Entrar",new android.content.DialogInterface.OnClickListener() { public void onClick(android.content.DialogInterface d, int w) { openGuest(input.getText().toString()); } }).show();
  }
  void name() {
    EditText e = new EditText(this);
    e.setText(nickname);
    new AlertDialog.Builder(this)
        .setTitle("Seu nome no chat")
        .setView(e)
        .setNegativeButton("Cancelar", null)
        .setPositiveButton("Salvar",
            new android.content.DialogInterface.OnClickListener() { public void onClick(android.content.DialogInterface d, int w) {
              String n = e.getText().toString().trim();
              if (!n.isEmpty()) {
                nickname = n.substring(0, Math.min(24, n.length()));
                getPreferences(0).edit().putString("nickname", nickname).apply();
              }
            } })
        .show();
  }
  void equalizer() {
    if (service == null || !service.ready) {
      toast("Abra uma faixa primeiro.");
      return;
    }
    try {
      service.ensureEq();
      android.media.audiofx.Equalizer eq = service.eq;
      LinearLayout l = vertical();
      l.setPadding(dp(20), 0, dp(20), 0);
      Switch enabled = new Switch(this);
      enabled.setText("Equalizador ativo");
      enabled.setChecked(eq.getEnabled());
      enabled.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() { public void onCheckedChanged(android.widget.CompoundButton b, boolean on) { eq.setEnabled(on); } });
      l.addView(enabled);
      short[] range = eq.getBandLevelRange();
      for (short band = 0; band < eq.getNumberOfBands(); band++) {
        final short bn = band;
        TextView label = text((eq.getCenterFreq(band) / 1000) + " Hz", 12, lime);
        l.addView(label);
        SeekBar b = new SeekBar(this);
        b.setMax(range[1] - range[0]);
        b.setProgress(eq.getBandLevel(band) - range[0]);
        b.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
          public void onProgressChanged(SeekBar b, int n, boolean user) {
            if (user)
              try {
                eq.setBandLevel(bn, (short) (n + range[0]));
              } catch (Exception ignored) {
              }
          }
          public void onStartTrackingTouch(SeekBar b) {}
          public void onStopTrackingTouch(SeekBar b) {}
        });
        l.addView(b);
      }
      new AlertDialog.Builder(this)
          .setTitle("Equalizador • saída local")
          .setView(l)
          .setPositiveButton("Pronto", null)
          .show();
    } catch (Exception e) {
      toast("Equalizador indisponível neste aparelho.");
    }
  }
  void toast(String t) {
    Toast.makeText(this, t, Toast.LENGTH_LONG).show();
  }
  String clock(int seconds) {
    return String.format(Locale.US, "%02d:%02d", seconds / 60, seconds % 60);
  }
  final Runnable refresh = new Runnable() {
    public void run() {
      if (!active)
        return;
      service = PlayerService.instance;
      if (service != null) {
        try {
          if (service.browser != null && service.browser.parking != parkSlot)
            service.browser.park(parkSlot);
          JSONObject s = new JSONObject(service.state);
          boolean webSource = service.browser != null && service.browser.active;
          boolean has = service.index >= 0;
          String name = has ? service.tracks.get(service.index).name : "Encontre seu próximo play";
          boolean live=s.optBoolean("live");
          String shown = live?"Som do dispositivo":webSource ? service.browser.pageTitle : name;
          if (!shown.contentEquals(title.getText())) { title.setText(shown); title.setSelected(true); }
          artist.setText(has ? ("https".equals(service.tracks.get(service.index).uri.getScheme())
                                       ? "Streaming da internet"
                                       : "Sua biblioteca • " + (service.index + 1) + " de "
                                           + service.tracks.size())
                             : "Adicione uma música, um vídeo ou uma pasta");
          if (webSource) artist.setText(s.optString("youtubeId").isEmpty() ? "Navegador • áudio local" : "YouTube Music • ouvir junto");
          boolean guest=service.browser!=null&&!service.browser.guestUrl.isEmpty();
          if(webSource&&guest)artist.setText("Convidado • sala compartilhada");
          sourceButton.setText(guest?"Voltar à sala compartilhada":"Abrir YouTube Music");
          if(live)artist.setText(service.captureStatus);
          captureLabel.setText(service.captureStatus);captureButton.setText(live?"Parar transmissão":"Transmitir áudio de outro app");
          lyricLine.setText(s.optString("lyric", "").isEmpty() ? "A letra acompanha seu play." : s.optString("lyric"));
          lyricNext.setText(s.optString("lyricNext"));
          lyricStatus.setText(s.optString("lyricsStatus") + " • ajuste " + (service.lyricsOffset / 1000.0) + " s");
          boolean playing = s.optBoolean("playing");
          headerSubtitle.setText(service.room?"Sua sala está aberta":"Música fica melhor com companhia");
          int pos = (int) (s.optDouble("position") * 1000),
              duration = (int) (s.optDouble("duration") * 1000);
          if (!dragging) {
            elapsed.setText(clock(pos / 1000));
            progress.setMax(duration);
            progress.setProgress(pos);
          }
          if(trace!=null)trace.update(duration > 0 ? (float) pos / duration : 0);
          playbackState.setText(live?"\u25CF AO VIVO  \u2022 pause encerra":playing?"\u25B6 PLAY":has?"\u2759\u2759 PAUSE":"\u25A0 STOP");
          spectrum.setPlaying(playing);
          progress.setEnabled(!live&&duration > 0 && (service.ready || webSource));
          total.setText("/ " + (duration > 0 ? clock(duration / 1000) : live || has ? "AO VIVO" : "00:00")
              + (has && !live && !webSource ? "   TRK " + String.format(Locale.US, "%02d/%02d", service.index + 1, service.tracks.size()) : ""));
          play.setImageDrawable(new Ui.Glyph(playing ? "pause" : "play", 0xff1a1206));
          boolean isVideo = !live && !webSource && has && !service.tracks.get(service.index).mime.equals("video/youtube")
              && (service.tracks.get(service.index).mime.startsWith("video/")
                  || (service.ready && service.player.getVideoHeight() > 0));
          video.setVisibility(isVideo ? View.VISIBLE : View.GONE);
          artwork.setVisibility(View.VISIBLE);
          artFrame.setVisibility(isVideo ? View.VISIBLE : View.GONE);
          meta.setText(live?"LIVE":webSource?"NET":isVideo?"VIDEO":"TAPE");Ui.setLit(meta,has||live||webSource);
          if (isVideo && service.ready) {
            int vw = service.player.getVideoWidth(), vh = service.player.getVideoHeight();
            if (vw > 0 && vh > 0) {
              int aw = artFrame.getWidth(), ah = artFrame.getHeight();
              float scale = Math.min((float) aw / vw, (float) ah / vh);
              FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) video.getLayoutParams();
              int w = (int) (vw * scale), h = (int) (vh * scale);
              if (lp.width != w || lp.height != h) {
                lp.width = w;
                lp.height = h;
                lp.gravity = Gravity.CENTER;
                video.setLayoutParams(lp);
              }
            }
          }
          boolean webActive = service.browser != null && service.browser.active;
          miniTitle.setText(live?"Som do dispositivo":webActive ? service.browser.pageTitle
                  : has               ? name
                                      : "Sua música está aqui");
          miniSubtitle.setText(live?"Transmissão para a sala":webActive ? "Navegador • segundo plano"
                  : has                  ? "Toque para abrir o player"
                                         : "Escolha um arquivo ou uma pasta");
          miniPlay.setImageDrawable(new Ui.Glyph(
              (webActive ? service.browser.playing : playing) ? "pause" : "play", lime));
          status.setText((service.room ? "●  " : "○  ") + service.tunnelStatus);
          link.setText(service.url.isEmpty() ? "Seu link aparece aqui quando a sala ficar online."
                                             : service.url);
          queueTitle.setText(service.tracks.size() + " arquivos na lista de reprodução");
          importStatus.setText(service.importStatus);
          if (lastVersion != service.tracksVersion || lastIndex != service.index) {
            lastVersion = service.tracksVersion;
            lastIndex = service.index;
            filterQueue();
            updateRecent();
          }
          updateModeIcons();
          JSONArray chats = new JSONArray(service.chatJson());
          int id = chats.length() > 0 ? chats.getJSONObject(chats.length() - 1).getInt("id") : 0;
          if (id != lastChat) {
            lastChat = id;
            chatRows.removeAllViews();
            if (chats.length() == 0) {
              TextView hint =
                  text("Sua conversa aparece aqui.\nCrie uma sala para começar.", 13, muted);
              hint.setPadding(dp(6), dp(20), dp(6), 0);
              chatRows.addView(hint);
            }
            for (int i = Math.max(0, chats.length() - 50); i < chats.length(); i++) {
              JSONObject j = chats.getJSONObject(i);
              LinearLayout bubble = vertical();
              bubble.setPadding(dp(12), dp(10), dp(12), dp(10));
              bubble.setBackground(Ui.shape(
                  MainActivity.this, j.getString("name").equals(nickname) ? Ui.RAISED : panel, 14));
              TextView author = text(j.getString("name") + "  ·  "
                      + new java.text.SimpleDateFormat("HH:mm", Locale.getDefault())
                          .format(new Date(j.getLong("time"))),
                  11, lime);
              bubble.addView(author);
              gap(bubble, 5);
              bubble.addView(text(j.getString("text"), 14, Ui.TEXT));
              LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
              p.bottomMargin = dp(8);
              chatRows.addView(bubble, p);
            }
            chatRows.post(new java.lang.Runnable() { public void run() { ((ScrollView) chatRows.getParent()).fullScroll(View.FOCUS_DOWN); } });
          }
          if (!service.error.isEmpty() && !service.error.equals(lastError)) {
            lastError = service.error;
            toast(lastError);
          } else if (service.error.isEmpty())
            lastError = "";
        } catch (Exception ignored) {
        }
      }
      handler.postDelayed(this, 450);
    }
  };
  @Override
  protected void onResume() {
    super.onResume();
    active = true;
    handler.post(refresh);
    handler.postDelayed(new java.lang.Runnable() { public void run() {
      service = PlayerService.instance;
      if (service != null) {
        service.restore();
        if (video.getHolder().getSurface().isValid())
          service.attach(video.getHolder().getSurface());
      }
    } }, 300);
  }
  @Override
  protected void onPause() {
    active = false;
    handler.removeCallbacks(refresh);
    super.onPause();
  }
  @Override
  protected void onDestroy() {
    if (service != null)
      service.attach(null);
    if (service != null && service.browser != null)
      service.browser.unpark(parkSlot);
    handler.removeCallbacksAndMessages(null);
    super.onDestroy();
  }
  @Override
  protected void onSaveInstanceState(Bundle out) {
    out.putInt("tab", tab);
    super.onSaveInstanceState(out);
  }
  @Override
  public void onBackPressed() {
    if (tab != 0)
      switchTab(0);
    else
      super.onBackPressed();
  }
}

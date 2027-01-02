"""Source-level guard for the known standalone header regression.
Actual Android rendering still requires a device/emulator.
"""
import re
from pathlib import Path
s = Path("app/src/main/java/ru/myconcert/stage/MainActivity.java").read_text()
stage = s.split("private void fillStageHeader(", 1)[1].split("private void editStageText(){", 1)[0]
assert "TextView title=null;" in s and "if(showTitle){" in s and "lead.content(left,title,settings)" in s
assert "weight(lead,new View(this))" not in stage
assert 'full(root,stageHeader)' in stage and 'root.addView(viewport,viewportParams)' in stage
assert 'StageAutoFit.attach' not in s
assert 'StageLyricsView' in stage and 'stagePages.prepare(key,currentStageTypeface(),true' in stage
assert 'stageLyrics.present(prepared)' in stage and 'stageLyrics.present(null)' in stage
assert 'showStageIndex(index,prepared)' in stage and 'fillStageHeader(stageHeader,index);updateStageFooter(index);showPreparedPage(prepared)' in stage
assert 'stagePages.get(key)' in stage and 'warmStagePages()' in stage
assert 'scheduleOffstageWarmup()' in s
assert 'visibleSongs(orderedSongs())' in s and 'standaloneSong=stageRepertoire.get(index)' in s
assert 'stagePages.retainCurrent(words)' in s
assert 'info.setOnClickListener(v->startStandalone(s))' in s
assert 'Runnable play=()->startStage(p.sections.flatIndex(part,index),StageNavigation.ALL_SECTIONS)' in s
assert 'new BackTriangleView(this,backIconColor(reading),dp(11),-1)' in s and 'setMinimumHeight(dp(48))' in s
assert 'back.setTextSize(' not in s
assert 'new String[]{"Редактировать текст","Настройки сцены",fromList?"Добавить в концерт":"Убрать из концерта"}' in s
assert 'if(fromList)addToProgram(current);else removeStageOccurrence' in s
assert 'ids.remove(row)' in s and 'StageNavigation.afterRemoval(p.sections,stageSection,index)' in s
assert 'if(!fromStage){gap(c,8);full(c,sortButton);}' in s
assert 'backDialog("Настройки песен")' in s
assert 'fromStage?"Настройки сцены":"Настройки приложения"' in s
print("UI layout regression source checks passed (device rendering not tested)")
assert 'NavigationPlan.sectionLabel(part,ids.size())+"  ▾"' in s
assert 'Порядок песен можно менять перетаскиванием' not in s
status_section=s.split('void cloudStatusChanged(){',1)[1].split('public void onSaveInstanceState',1)[0]
assert 'if("stage".equals(page)){' in status_section and 'if(CloudSync.visual().manual)' in status_section
assert 'pendingInitialCloudChoice||"stage".equals(page)' in s
assert 'private void toast(String msg){if("stage".equals(page))' in s
assert '!"stage".equals(page)' in s.split('boolean cloudCanApply(){',1)[1].split('private void retryWhenSafe',1)[0]
assert 'if(stage||syncBanner==null||syncSpinner==null)return;' in s
assert 'private void maybeShowInitial' not in s
print("Section labels and stage notification guards source checks passed")
assert 'private void rememberStageReturn(){if(!"stage".equals(page)){cancelVisibleToast();' in s
assert 'visibleToast.cancel()' in s
assert "selected?ThemePalette.readableText(palette.selectedTab,stageLight,fontColorTheme):ThemePalette.subdued(palette.unselectedTab,FG,.80,4.5)" in s
assert "stageLight?outlined(fill,edge,10):bg(fill,10)" in s
assert "outlined(palette.secondaryButton,palette.secondaryBorder,12)" in s
print("Light theme button wiring source checks passed")

assert 'StageViewportPlan.positionLabel(p.sections.partAt(index),p.sections.numberInPart(index))' in s and 'p.sections.positionLabel(index)' in s
assert 'title.setMaxLines(2)' in s and 'title.setGravity(Gravity.CENTER_HORIZONTAL|Gravity.TOP)' in s
assert 'full(root,title)' not in stage
assert 'weight(top,concertHeaderTitle(p.title))' in s
assert ' · выбран' not in s
print("Compact header and concert song entry checks passed")

assert 'if(first>=0)startStage(first,part)' in s
assert 'StageNavigation.step(p.sections,stageSection,index,direction)' in s
assert 'stageSwipe(x<0?1:-1)' in s
assert 'RepertoireNavigation.step(stageRepertoire.size(),index,direction)' in s
assert 'private void stageSwipe(int direction){' in s and 'if(stageTurnPage!=null&&stageTurnDirection==direction){settleStageTurn(true);return;}' in s
assert 'int nextIndex=stageStep(index,1)' in stage
assert 'b.putInt("stageSection",stageSection)' in s
assert 'b.getInt("stageSection",StageNavigation.ALL_SECTIONS)' in s
assert 'getString("lastPage"' not in s and 'putString("lastPage"' not in s
assert 'finishAndRemoveTask()' in s
assert 'CloudSync.request(this,0)' in s.split("protected void onResume()",1)[1].split("protected void onPause()",1)[0]
assert 'CloudSync.syncOnExit(this)' in s.split("protected void onStop()",1)[1].split("protected void onDestroy()",1)[0]
print("Three stage navigation modes source checks passed")
# Cross-provider switching bypasses all normal local-versus-cloud merge paths.
sync=(Path(__file__).resolve().parents[1]/"app/src/main/java/ru/myconcert/stage/CloudSync.java").read_text()
folder=(Path(__file__).resolve().parents[1]/"app/src/main/java/ru/myconcert/stage/FolderSync.java").read_text()
switch=sync.split("private static void replaceProject(",1)[1].split("static void run(",1)[0]
assert "CloudData.blank():dataApi.download(head)" in switch
assert "FolderSync.replacement(c,api,remote)" in switch
assert "dataApi.upload(replacement.data,ids(heads))" in switch
assert "if(!apply(c,cfg,replacement.data,oldHash))" in switch
assert switch.index("if(!apply(c,cfg,replacement.data,oldHash))") < switch.index("cfg.replaceProject=false")
assert "SongTrash.clear(c)" in switch
assert "if(cfg.replaceProject){replaceProject(c,cfg,api,dataApi,lh);return;}" in sync
assert sync.index("if(cfg.replaceProject){replaceProject") < sync.index("SyncPlan.Action action=")
assert "FolderSync.documents(c,cfg,api,local,false" not in sync
assert sync.index("ack(c,cfg,rev,content)") < sync.index("FolderSync.documents(c,cfg,api,content,true")
assert "if(!cfg.replaceProject)FolderSync.restoreFolder" in sync
assert "cfg==null||cfg.replaceProject)return" in sync
assert "CloudData.validate(remote)" in folder.split("static Replacement replacement(",1)[1].split("static boolean documents(",1)[0]
assert "Синхронизировать и переключить" in s and "Переключить без синхронизации" in s
print("Cloud provider replacement isolation and failure guards source checks passed")
programs=s.split('private void renderPrograms(){',1)[1].split('private void programMenu(',1)[0]
assert 'quiet("⋮",()->programMenu(p))' in programs
assert 'quiet("▶"' not in programs
assert 'info.setOnClickListener(v->openProgram(p))' in programs

base=Path("app/src/main/java/ru/myconcert/stage")
page=(base/"StagePage.java").read_text()
cache=(base/"StagePageCache.java").read_text()
manifest=Path("app/src/main/AndroidManifest.xml").read_text()
install=(base/"InstallState.java").read_text()
assert 'StageGapPlan.interiorBlankStarts(text)' in page
assert 'StageGapPlan.distribute(spare,boundaries.length)' in page
assert 'if(!key.auto)' in page and 'key.manualPx' in page and 'key.spacing' in page
assert 'StagePage.prepare(key,face)' in cache and 'PriorityBlockingQueue' in cache
assert 'StagePage.prepare(' not in s.split('private StagePage editorReference(',1)[0] + s.split('private void largeEditorWindow(',1)[1]
assert 'MAX_PAGES=96,MAX_CHARS=500_000' in cache
assert 'android:allowBackup="false"' in manifest and 'android:fullBackupContent="false"' in manifest
assert 'android:name=".MyConcertApplication"' in manifest and 'android:dataExtractionRules=' in manifest
assert 'getNoBackupFilesDir()' in install and 'InstallPlan.fresh(info.firstInstallTime,info.lastUpdateTime,old)' in install
assert install.index('CloudConfig.PREF')<install.index('project.delete()')
print("Prepared layout, gap distribution, repertoire paging and installation guards passed")

# 1.7.5: full exit synchronization, durable saves, and non-interrupting UI.
assert 'CloudSync.scheduleExit(this)' in s.split('private boolean save(){',1)[1].split('private boolean saveSong()',1)[0]
assert 'startLaunchSync()' in s and 'CloudSync.request(this,0)' in s
assert 'else{exitWithSync();}' in s
assert 'status.startsWith("Синхронизировано ")&&!CloudSync.needsExitSync(this)' in s
assert 'PullRefreshScroll' not in s and 'pullSync()' not in s
assert 'ss.setMax(10)' in s and 'Math.min(2.0,o.optDouble' in s
assert 'if(found.isEmpty()){if(!songs.isEmpty())empty(songRows,"Ничего не найдено");return;}' in s
assert 'if(stepBack&&parent!=null' in s and 'parent(onClose)' in s
assert 'reconcileHeads(c,cfg,api,dataApi,mirror,revisions,heads,local,lh)' in sync
assert 'CloudData.preserve(c,local)' in sync
assert 'ProjectMerge.merge(base,local,remote,true)' in sync
assert 'setMinimumLatency(5000L).setPersisted(true)' in sync
assert 'boolean ask=act==DocumentPlan.Action.REMOTE_MISSING;' in folder
# 1.7.6: no new sync on the explicit skip branch, immutable completed directory signatures.
assert 'action("Обновить облачную копию"' in s
assert 'action("Не обновлять",false,()->{CloudSync.skipExitUpdate(this);finishExit();})' in s
assert 'exitUpdateChosen=true;' in s
exit_dialog=s.split('private void exitWithSync(){',1)[1].split('private void updateExitUi()',1)[0]
assert exit_dialog.count('CloudSync.request(this,0)')==1
assert 'if(!isChangingConfigurations()&&!exitFinished)CloudSync.syncOnExit(this)' in s
assert 'REQUESTS.cancel();if(pending!=null)pending.cancel(false);cancelExit(c)' in sync
assert 'if(!CloudAccess.online(c)||exitDeferred(c)||!connected(c))return;' in sync
assert 'if(!lease.valid()||exitDeferred(c)||!CloudConfig.current(c,cfg))return false;' in sync
assert 'CloudSync.resumeExchange(this);if(!CloudAccess.online(this))return;if(!CloudSync.active())CloudSync.request(this,0)' in s
assert 'SyncFingerprint.matches(rootStamp,finished.getString("completedRoot",""))' in sync
assert 'SyncFingerprint.matches(dataStamp,finished.getString("completedData",""))' in sync
assert 'initialHeads.size()==1&&cfg.baseId.equals(initialHeads.get(0).id)' in sync
assert 'unchangedDocument(c,cfg,e,known,byId.get(known.optString("id")))' in folder
assert 'if(unchanged.contains(file))continue;' in folder
assert 'textKey(local.getString("text")).equals(known.optString("key"))' in folder
assert 'setBreakStrategy(android.text.Layout.BREAK_STRATEGY_SIMPLE)' in s
assert 'setHyphenationFrequency(android.text.Layout.HYPHENATION_FREQUENCY_NONE)' in s
assert 'HEADER_MAX_SP=22f, DIALOG_HEADER_SP=20f' in s
assert 'top.addView(back,new LinearLayout.LayoutParams(dp(54),-2))' in s
assert 'top.addView(overflow,new LinearLayout.LayoutParams(dp(54),-2))' in s
assert 'backDialog("").setItems(items' in s
assert 'songOptions(current,showTitle?"":current.title' in s
assert '.parent(fromStage?this::stageMenu:this::menu)' in s
assert 'versionName="2.2.1"' in manifest and 'versionCode="73"' in manifest
print("Version 1.9 synchronization, exit choice and menu/header guards passed")
assert 'if(!CloudAccess.online(this)||!CloudSync.connected(this)||!CloudSync.needsExitSync(this))' in s
assert 'FreeSongOrder.moveVisible' in s
assert 'DragPlan.translation' in s and 'postOnAnimation' in s
assert 'scrollProgramEnd=true' in s
assert 'Синхронизация с облаком' in sync
assert 'setHorizontallyScrolling(true)' in s
assert 'Пока нет песен' not in s
print("Version 1.9 free order, exit guard, progress, editor and drag guards passed")

cross=(base/"SyncCrossingView.java").read_text()
visual=(base/"SyncVisualPlan.java").read_text()
assert 'workSurface.addView(crossingView,new FrameLayout.LayoutParams(-1,dp(68),Gravity.BOTTOM))' in s
assert 'online&&connected&&CloudUiPlan.showExchange(stage,visual.manual,searching,exitAnimation)' in s and 's.first?s.percent/100f:CrossingPlan.fraction(s.percent)' in cross
assert 'percent>=22' in visual and 'percent=100;phase=Phase.COMPLETE' in visual
assert 'VISUAL.finish(visualRun,verified' in sync
assert 'PROGRESS.get()==100&&status(c).startsWith("Синхронизировано ")' in sync
assert 'CrossingPlan.frame(i,travel,h)' in cross and 'phase==SyncVisualPlan.Phase.FAILED' in cross
assert 'float roadBottom=height+(1-reveal)*stripe' in cross
assert 'postInvalidateOnAnimation()' in cross
assert 'prepareGeometry();' in s
print("Version 1.9 confirmed-work crossing, first-sync and no-reflow overlay guards passed")

initial=s.split('private void updateSyncBanner(){',1)[1].split('private void finishExit(){',1)[0]
assert 'boolean stage="stage".equals(page),searching=visual.searchingFolder();' in initial
assert 'CloudSync.userStatus(this)' in initial and 'syncSpinner.setVisibility(show&&CloudUiPlan.showSearch(active,searching,exitAnimation)?View.VISIBLE:View.GONE)' in initial
assert 'Поиск папки с песнями' in sync
assert 'progress(2);' not in sync
assert sync.index('beginFolderExchange(c);phase="Подготовка папки Data"')<sync.index('progress(12);')
assert 'recordError(c,phase+": "+message(e))' in sync
assert 'return last.isEmpty()?"":"Последняя успешная синхронизация: "+last;' in sync
assert 'String[] items={"Настройки концерта","Экспорт концерта","Удалить концерт"}' in s
assert 'private void songMenu(Song s){songOptions(s,""' in s
assert 'installCrossingSurface();insetRoot.requestApplyInsets();updateSyncBanner();sc.post' in s
assert 'CloudSync.requestManual(this,0)' in s
assert 'suppressed&&(live||s.manual' in cross
print("Version 1.9 folder preparation, quiet diagnostics, manual stage overlay and context menus passed")

# New regressions: sort preference in the project, retained draft, IME resize,
# compact menus, visual insertion gap, and a single direct listing after selection.
assert 'o.put("songSort",songSort)' in s and 'if(o.has("songSort"))' in s
assert 'if(!saveSettings()){songSort=previous;freeOrder=previousOrder;((AlertDialog)d).getListView().setItemChecked(previous,true);return;}' in s
assert 'onStepBack(remember)' in s and 'options.add(0,"Сохранить изменения")' in s
assert 'saveButton.setEnabled(hasDraft(s))' in s and 'menu.addView(saveButton,new LinearLayout.LayoutParams(-1,rowHeight))' in s
assert 'menu.addView(cancelButton,new LinearLayout.LayoutParams(-1,rowHeight))' in s
assert 'CloudSync.pushStageEdit(this,changed.id)' in s
assert 'CloudSync.request(this,0)' in s
assert 'w.setLayout(WindowManager.LayoutParams.MATCH_PARENT,WindowManager.LayoutParams.MATCH_PARENT)' in s
assert 'SOFT_INPUT_ADJUST_RESIZE' in s
styles=Path("app/src/main/res/values/styles.xml").read_text()
assert styles.count('<item name="android:windowIsFloating">false</item>')==2
assert 'if(menuEntries!=null)' in s and 'setHyphenationFrequency(android.text.Layout.HYPHENATION_FREQUENCY_NONE)' in s
assert 'DragPlan.shift(index,dest,indexes[i],stride)' in s
assert 'Перевести в фон' not in s and 'initialUiBackgrounded' not in s
assert 'empty(list,"Нет концертов")' not in s
assert 'setCustomTitle(heading).setCancelable(false)' in s
assert 'd.setCanceledOnTouchOutside(false);close.setOnClickListener(v->d.dismiss())' in s
assert 'strictDialog("Авторизация "+cfg.label())' in s
assert 'dialog.setCanceledOnTouchOutside(true)' in s
assert 'FolderDiscovery.SEARCH_TIMEOUT_MS' in sync and 'FOLDER_SEARCH_LIMIT' in sync
assert 'syncStrip.setVisibility(show?View.VISIBLE:View.GONE)' in s
chosen=sync.split("if(selectedPath){",1)[1].split("}else try{",1)[0]
assert chosen.count("api.listFiles()")==1 and 'searchFolder' not in chosen
assert 'CloudSync.resolveDocument(this,issue,"manual:"+value)' in s
assert 'FolderDiscovery.leaf(cfg.folder),3,Integer.MAX_VALUE' in (base/"CloudApi.java").read_text()
print("Version 1.9 incremental change guards passed")

# Offline mode: every worker entry is gated, no dialogs / status overlay, and cancellation is independent of UI.
access=(base/"CloudAccess.java").read_text()
net=(base/"NetworkRecovery.java").read_text()
api=(base/"CloudApi.java").read_text()
assert 'AIRPLANE_MODE_ON' not in access and 'NET_CAPABILITY_VALIDATED' in access
assert 'Intent.ACTION_AIRPLANE_MODE_CHANGED' in net
assert 'CloudAccess.cancel();VISUAL.reset();PROGRESS.reset();cancelExit(c)' in sync
assert 'CloudAccess.attach(h)' in api and 'CloudAccess.checkCancelled()' in api
assert 'CloudAccess.begin(c)' in sync and 'if(!lease.valid()||exitDeferred(c)' in sync
assert 'if(!CloudAccess.online(this))return;' in s.split('private void manualSync(){',1)[1]
editor=s.split('private void openLyricEditor(',1)[1].split('private static String partName',1)[0]
assert 'lyricMenuAction("Сохранить изменения")' in editor and 'lyricMenuAction("Отмена")' in editor
assert 'Синхронизировать' not in editor and 'commitDraft(s,fromStage)' in editor
assert 'new String[]{"Редактировать текст","Добавить в концерт"}' in s
assert 'online&&connected&&CloudUiPlan.showExchange' in s
print("Version 1.9 offline, first-exchange animation and fixed editor controls guards passed")

# New exit flow is modal only for the choice, never during the exchange.
spinner=(base/"SearchSpinnerView.java").read_text()
assert 'postInvalidateOnAnimation()' in spinner and 'canvas.rotate' in spinner and 'isShown()' in spinner
assert 'if(exitDialog!=null)exitDialog.dismiss();' in exit_dialog
assert 'exitProgress' not in s and 'exitDialog.hide()' not in s
assert 'case COMPLETE:' in s and 'crossingView.afterComplete(this::finishExit)' in s
assert 'case CLOSE_LOCAL:finishExitLocal();' in s
assert 'CloudAccess.cancel();VISUAL.reset();PROGRESS.reset();' in sync
assert 'boolean show=!exitAnimation&&online&&connected' in s
assert 'if(exiting&&exitUpdateChosen)return true;' in s
assert 'if(exiting&&exitUpdateChosen||!CloudAccess.online(this))return;' in s
assert 'CrossingPlan.exitDistance' in cross and 'float origin=CrossingPlan.exitStart(h)' in cross
print("Version 1.9 connectivity, search spinner, exit presentation and cancellation guards passed")

# 1.8.7: vinyl exclusively for actual folder preparation; real-work crossing in both themes.
assert 'visual().searchingFolder()?"Поиск папки с песнями"' in sync
assert 'VISUAL.markFolderSearch();status(c,prepareStatus());' in sync
assert 'radioTint()' in s and 'setCompoundDrawableTintList(tint)' in s and 'b.setButtonTintList(radioTint())' in s
sort=s.split('AlertDialog sortDialog=backDialog("Настройки песен")',1)[1].split('// Recreate just this dialog',1)[0]
assert 'd.dismiss()' not in sort and 'sortDialog.setCanceledOnTouchOutside(true)' in sort
assert 'getPreferences(0).edit().putInt("songSort",songSort).apply()' in sort
assert 'canvas.drawCircle' in spinner and '2400L' in spinner and 'ThemePalette.BUTTON_PRIMARY' in spinner
assert 'paint.setColor(Color.BLACK);' in cross and 'c.drawRect(0,roadTop,width,roadBottom,paint)' in cross
assert 'paint.setColor(Color.WHITE);' in cross and 'stripePath.lineTo' in cross and 'CrossingPlan.stripeSlant(stripe)' in cross
assert 'light?Color.BLACK:Color.WHITE' not in cross
print("Version 1.9 separation of discovery and sync, vinyl, radio selection and road guards passed")

# 1.8.7: maintain left-hand single-choice indicators and preserve Yandex manual fallback.
assert 'item.setCheckMarkDrawable((android.graphics.drawable.Drawable)null)' in s
assert 'item.setCompoundDrawablesWithIntrinsicBounds(indicator,null,null,null)' in s
assert 'item.setCompoundDrawableTintList(tint)' in s
assert 'Отделения концерта").setSingleChoiceItems(partLabels(p),part,(d,i)->{d.dismiss();editingPart=i' in s
assert 'sortDialog.setCanceledOnTouchOutside(true)' in sort
assert '&force_confirm=yes' not in api
# Yandex API access apps have an immutable redirect; never launch a local callback.
assert 'enc(YREDIRECT)' in api and 'redirect.isEmpty()?YREDIRECT:redirect' not in api
assert 'code_challenge_method=S256' in api and 'code_verifier=' in api
assert 'YREDIRECT="https://oauth.yandex.ru/verification_code"' in api
assert 'authorizeYandex(' not in s and 'yandexListener' not in s
assert 'if(y)authorizeCloud(cfg);else authorizeDropbox(cfg)' in s
manual=s.split('private void authorizeCloud(',1)[1].split('private void maybeDocumentIssue(',1)[0]
assert 'url=CloudApi.authUrl(cfg,verifier)' in manual and 'clipboard.launch(url)' in manual and 'openAuthPage(url)' in s
assert 'strictDialog("Авторизация "+cfg.label())' in manual
assert 'CloudSync.connect(getApplicationContext(),cfg,value,verifier' in manual
assert 'd.setNegativeButton' not in manual or 'setNegativeButton("Отмена",null)' in manual
assert 'myconcert-auth' in manifest
print("Version 1.9 original radio alignment, outside dismissal and fixed Yandex redirect guards passed")

# 1.8.7: compact centered menu back stripe; editor and stage retain original geometry.
triangle=(base/"BackTriangleView.java").read_text()
assert 'private BackTriangleView menuBackRow()' not in s and 'mid=getHeight()/2f' in triangle
assert 'chevron.moveTo(cx+halfWidth,mid-halfHeight);chevron.lineTo(cx-halfWidth,mid);chevron.lineTo(cx+halfWidth,mid+halfHeight)' in triangle
assert 'panel.addView(back,new LinearLayout.LayoutParams(-1,dp(32)))' not in s
assert 'super.setCustomTitle(null)' in s and 'panel.addView(sc,new LinearLayout.LayoutParams(-1,-2))' in s
assert 'drawRoundRect' not in triangle
assert 'if(titleText.isEmpty())' in s and 'if(menuEntries!=null)' in s
assert 'disableSongSuggestions(lyric,true)' in s and 'disableSongSuggestions(title,false)' in editor
assert 'TYPE_TEXT_FLAG_NO_SUGGESTIONS' in s and 'IME_FLAG_NO_PERSONALIZED_LEARNING' in s
assert 'EditText title=field("Название",s==null?"":s.title,false)' in editor
assert 'changed.title=name;changed.text=draft.text' in s
assert 'w.addFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_FULLSCREEN)' in s
assert 'w.clearFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)' in s
assert 'w.getDecorView().setSystemUiVisibility(immersiveFlags())' in s
assert 'stageEdge=stageEdges()' in s and 'root.setPadding(0,0,0,stageBottom())' not in s
assert 'viewportParams.setMargins(stageSide(),0,stageSide(),0)' in s
assert 'footerParams.setMargins(stageSide(),0,stageSide(),0)' in s
assert 'syncStrip=col();syncStrip.setGravity(Gravity.CENTER_HORIZONTAL)' in s
assert 'syncStrip.addView(syncSpinner,new LinearLayout.LayoutParams(dp(64),dp(64)))' in s
assert 'case "RENAME_COLLISION"' in s and 'case "RENAME_CONFLICT"' in s and 'case "RENAME_PENDING"' in s
assert 'known.put("renameTarget",desired)' in folder
assert folder.index('saveIndex(c,cfg,index);',folder.index('known.put("renameTarget",desired)')) < folder.index('api.moveSong(r.entry,desired,r.rawHash)')
assert 'RenamePlan.confirmed(' in folder and 'RenamePlan.occupied(' in folder
assert 'known.has("renameTarget")||RenamePlan.requested' in folder
move=api.split('Entry moveSong(',1)[1].split('List<SyncPlan.Rev> list()',1)[0]
assert '&overwrite=false&force_async=false' in move
assert 'rpc("move_v2"' in move and '.put("autorename",false)' in move
assert 'findExact(files,now.name)==null' in move and 'CloudData.hash(read(moved' in move
assert 'delete(' not in move and 'write(' not in move
assert 'words=Importer.extractEditableDocument(e.name,raw)' in folder
print("Version 1.9 five requested changes: source guards passed")

# 1.8.8: responsive header, retained font size, no repeated section footer, compact menu and exact page-cache geometry.
header=(base/"StageHeaderView.java").read_text()
assert 'StageHeaderPlan.choose(' in header and 'Layout.getDesiredWidth(title.getText(),title.getPaint())' in header
assert 'title.measure(exact(plan.titleWidth),natural())' in header
assert 'rowHeight-firstLine' in header and 'titleTop+title.getMeasuredHeight()' in header
assert 'right.layout(x,y,x+right.getMeasuredWidth(),y+right.getMeasuredHeight())' in header
assert 'title.setTextSize' not in s.split('private void configureStageHeader',1)[1].split('private void fillStageHeader',1)[0]
assert 'left.setBaselineAligned(false)' in s
assert 'header.setBaselineAligned(false)' in s and 'top.setBaselineAligned(false)' in s
assert 'String partLabel=' not in stage and 'return footer(value,p,index,stageSongAt(index),stageEdge)' in stage
assert 'if(nextLabel!=null)' in stage and 'if(showNext)' in stage
assert 'h+=stageHeader.getHeight()-stageHeaderOverlap(stageHeader)-stageHeaderHeight(lead,stageRoot.getWidth())' in stage
assert 'h+=stageFoot.getHeight()-measuredHeight(makeStageFooter(index),w)' in stage
assert 'h-stageHeaderHeight(lead,real.widthPixels)-measuredHeight(footer(label,p,index,current,warmEdge),w)' in stage
assert 'resolveSize(getSuggestedMinimumWidth(),ws)' in triangle
print("Version 1.9 stage header, footer, cache geometry and return-row guards passed")

# 1.8.9: one lyric-layout rule for every stage entry point, visual-only menu return offset and silent auth.
assert 'centeredX(layout,w)' in page.split('if(!key.auto)',1)[1].split('final int guard',1)[0]
assert 'float x=centeredX(layout,w)' in page
assert 'extent.include(layout.getLineLeft(i),layout.getLineRight(i))' in page
assert 'StageBlockPlan.visible(layout.getText(),layout.getLineStart(i),layout.getLineEnd(i))' in page
assert 'return extent.offset(width)' in page
assert 'canvas.translate(x,top)' in page and 'canvas.translate(x,top+shift)' in page
assert 'menuFirst.getBaseline()+glyphTop' not in s
assert 'alignMenuTriangle(dialog)' not in s
assert 'menuTriangle.alignMenu(' not in s and 'MenuTrianglePlan.center(' in triangle
assert 'if(!Float.isNaN(menuCenter))mid=menuCenter' in triangle
assert 'setTranslationY' not in triangle and 'requestLayout()' not in triangle
assert 'Проверяем подключение' not in s
assert 'CloudSync.connect(getApplicationContext(),cfg,value,verifier' in s
assert 'if(error==null){d.dismiss();initialAfterConnect();}' in s
print("Version 1.9 shared lyric centering, menu geometry and quiet authentication passed")

# 1.9: one retained title layout, visual-only whitespace, local concert save.
assert 'StageHeaderPlan.positionWrapped(' in header
assert 'lines.getLineRight(i)-lines.getLineLeft(i)' in header
assert 'StageDisplayText.prepare(key.text)' in page
concert=s.split('private void nameProgram(',1)[1].split('private void openProgram(',1)[0]
assert 'Синхронизировать' not in concert and 'manualSync()' not in concert
assert concert.index('buttons.addView(saveButton')<concert.index('buttons.addView(cancelButton')
assert 'saveButton.setOnClickListener' in concert and 'cancelButton.setOnClickListener' in concert
print("Version 1.9 title and document display, concert settings guards passed")

# Private 1.9.1: optional stage note, equal dropdown rows, guarded safe inset.
assert 'StageNote.write(x,s.stageNote)' in s and s.count('StageNote.read(x)')==2
assert 'changed.stageNote=draft.stageNote' in s and 'changed.stageNote=oldNote' in s
assert 'note.addTextChangedListener(watcher)' in editor and 'note.getText().toString()' in editor
assert 'menu.setVisibility(View.GONE)' in editor
assert 'menu.addView(noteRow,new LinearLayout.LayoutParams(-1,rowHeight))' in editor
assert 'menu.addView(saveButton,new LinearLayout.LayoutParams(-1,rowHeight))' in editor
assert 'menu.addView(cancelButton,new LinearLayout.LayoutParams(-1,rowHeight))' in editor
assert 'noteRow.addView(note,new LinearLayout.LayoutParams(dp(76),dp(30)))' in editor
assert 'cancelButton.setOnClickListener(w->{discardDraft(s);d.dismiss();})' in editor
assert 'Build.VERSION.SDK_INT>=31&&insets!=null' in s
assert 'RoundedCorner.POSITION_BOTTOM_LEFT' in s and 'RoundedCorner.POSITION_BOTTOM_RIGHT' in s
assert 'stageEdge=edge;if(stageFoot!=null)updateStageFooter(stageIndex)' in s and 'StageViewportPlan.titleSize(autoFit,fontSize)' in s
stage_header=s.split('private void configureStageHeader',1)[1].split('private void fillStageHeader',1)[0]
assert 'lead.content(left,title,settings)' in stage_header and 'stageNote' not in stage_header and 'positionLabel' not in stage_header
assert 'DocxWriter.write(s.getString("text"))' in (base/"FolderSync.java").read_text()
print("Private 1.9.1 stage note, dropdown and inset source checks passed")

# Private 1.9.2: a centered geometric chevron in the exact title text color.
chevron=s.split('private static final class EditorChevron extends View',1)[1].split('private void openLyricEditor(',1)[0]
assert 'new EditorChevron(this,title.getCurrentTextColor())' in editor
assert 'titleRow.addView(toggle,new LinearLayout.LayoutParams(dp(44),dp(44)))' in editor
assert 'toggle.setExpanded(expand)' in editor and 'toggle.setText(' not in editor
assert 'getWidth()/2f,cy=getHeight()/2f' in chevron
assert 'Paint.Style.STROKE' in chevron and 'Paint.Cap.ROUND' in chevron and 'Paint.Join.ROUND' in chevron
assert 'halfHeight=3.5f*density*(expanded?-1f:1f)' in chevron
assert 'path.lineTo(cx,cy+halfHeight)' in chevron and 'path.lineTo(cx+halfWidth,cy-halfHeight)' in chevron
print("Private 1.9.2 geometric chevron, title color and existing hitbox checks passed")

# Private 1.9.3: one shared lower band, compact top, and unchanged lyric centering.
info=(base/"StageInfoView.java").read_text();column=(base/"StageColumn.java").read_text();viewport_plan=(base/"StageViewportPlan.java").read_text()
assert 'new StageInfoView(this,position,compact,note,stagePalette().muted' in stage
assert 'edge,dp(2),dp(24),dp(18),dp(8)' in stage
assert 'p==null?null:StageViewportPlan.positionLabel' in stage and 'String note=song==null?null:song.stageNote' in stage
assert 'note==null||note.trim().isEmpty()?null:' in info
assert 'label(context,fullLabel,14,muted,false)' in info and 'label(context,note,17,noteColor,true)' in info
assert 't.setIncludeFontPadding(false)' in info and 'TextUtils.TruncateAt.END' in info
assert 'getWidth()-groupWidth)/2' in info and 'getHeight()-edge.cutout-gap-lineDescent' in info
assert 'StageViewportPlan.bandHeight(edge,getChildCount()>0,minBand,ascent+lineDescent,gap)' in info
assert 'Math.ceil(r/3.0)' in viewport_plan and 'cornerInset(r,side)' in viewport_plan
assert 'if(!present)return edge.safeBottom' in viewport_plan
assert 'stageColumn.compact(stageHeader,viewport,stageFoot)' in stage
assert 'footerTop=Math.max(0,height-footer.getMeasuredHeight())' in column
assert 'viewportTop=header.getMeasuredHeight()-header.compactOverlap' in column
assert 'exact(Math.max(0,footerTop-viewportTop))' in column and 'header.setTranslationZ(1f)' in column
assert 'lines.getLineCount()!=1)return 0' in header
assert 'stagePalette().foreground,0,dp(autoFit?2:20)' in stage
print("Private 1.9.3 compact shared footer, header overlap, centering and page cache checks passed")

# Private 1.9.4: a common restrained back chevron and first-line whole-word song preview.
preview=(base/"SongPreviewView.java").read_text();preview_plan=(base/"SongPreviewPlan.java").read_text()
assert 'backIconColor(boolean reading){return reading?stagePalette().back:FG;}' in s
assert 'new BackTriangleView(this,backIconColor(false),dp(8),dp(22))' not in s
assert s.count('new BackTriangleView(')==1 and 'backButton(FG,' not in s
assert 'Paint.Style.STROKE' in triangle and 'Paint.Cap.ROUND' in triangle and 'Paint.Join.ROUND' in triangle
assert 'halfHeight=r-stroke/2f,halfWidth=r*.50f' in triangle and 'chevron.close()' not in triangle
assert 'setMinimumWidth(dp(48));back.setMinimumHeight(dp(48))' in s
assert 'new SongPreviewView(this,s.text,MUTED)' in s and 'preview.setEllipsize' not in s
assert 'SongPreviewPlan.firstLine(lyrics)' in preview and 'SongPreviewPlan.fit(firstLine,available' in preview
assert 'Layout.getDesiredWidth(text,getPaint())' in preview and 'setEllipsize(null)' in preview
assert 'if(width.measure(line)<=available)return line' in preview_plan
assert 'if(lineBreak(c)){if(out.length()>0)break' in preview_plan
assert 'if(!dangling(line.substring(start,last)))return trimTail(line.substring(0,last))' in preview_plan
assert 'line=trimTail(line)' in preview_plan and 'return trimTail(out.toString())' in preview_plan
assert 'width.measure(trimTail(line.substring(0,i)))' in preview_plan
assert 'Character.OTHER_PUNCTUATION' in preview_plan and 'Character.DASH_PUNCTUATION' in preview_plan
print("Private 1.9.4 all back chevrons, retained hitboxes and whole-word preview checks passed")

# Private 1.9.5: consistent row geometry and numbering with the concert list.
songs=s.split('private void fillSongRows(){',1)[1].split('private void empty(',1)[0]
inside=s.split('private void fillProgramRows(',1)[1].split('private void concertSongMenu(',1)[0]
number=s.split('private TextView rowNumber(',1)[1].split('interface DragMove',1)[0]
assert 'text((index+1)+".",19,FG,true)' in number
assert 'Math.max(dp(35),(int)Math.ceil(n.getPaint().measureText(total+"."))+dp(6))' in number
assert 'l.setGravity(Gravity.CENTER_VERTICAL)' in s.split('private LinearLayout row(){',1)[1].split('private TextView text(',1)[0]
assert 'item.setPadding(0,dp(5),0,dp(5))' in songs and 'item.setPadding(0,dp(5),dp(0),dp(5))' in programs
assert 'if(songSort==SongSortPlan.FREE){grip=dragGrip(' in songs
assert 'TextView number=rowNumber(ordered.indexOf(s),ordered.size());item.addView(number)' in songs
assert 'number.setOnClickListener(v->startStandalone(s))' in songs
assert 'TextView title=text(s.title,18,FG,true);full(info,title)' in songs
assert 'full(info,preview);weight(item,info)' in songs
assert 'rowNumber(i,programs.size())' in programs and 'rowNumber(i,ids.size())' in inside
assert 'FreeSongOrder.moveVisible(freeOrder,songIds(found),index,dest)' in songs
assert 'Мой концерт 2.2.1' in s
print("Private 1.9.5 list row alignment, shared number color, search numbering and drag guards passed")

# Private 1.9.6: one main menu for songs/concerts, no duplicated synchronization.
main=s.split('private void menu(){',1)[1].split('private void addSongMenu(',1)[0]
assert '"Синхронизировать","Добавить песню","Добавить концерт","Сохранить резервную копию","Восстановить резервную копию","Настройки синхронизации","Настройки приложения","Корзина","О приложении"' in main
assert 'this::manualSync,this::addSongMenu,this::addConcertMenu,this::chooseExport,this::chooseRestore,this::showCloud,()->settingsDialog(false),this::showTrash' in main
assert 'if("Синхронизировать".equals(items[i])||"Настройки синхронизации".equals(items[i]))continue' in main
assert 'action("Новый концерт"' not in programs and 'LinearLayout list=col();scroll(body,list)' in programs
assert 'final ListScrollAnchor prior="programs".equals(page)?currentAnchor():null;' in s
assert 'nameProgram(null,p->{concertListAnchor=prior;page="program";render();},this::menu)' in s
assert 'backDialog(p==null?"Новый концерт":"Настройки концерта").parent(parent)' in concert
assert 'nameProgram(p,done,p==null?null:()->programMenu(p))' in concert
program_menu=s.split('private void programMenu(',1)[1].split('private void renderProgram(){',1)[0]
song_options=s.split('private void songOptions(',1)[1].split('private String shownDocumentIssue',1)[0]
stage_menu=s.split('private void stageMenu(){',1)[1].split('private void removeStageOccurrence(',1)[0]
cloud_menu=s.split('private void showCloud(){',1)[1].split('private void chooseCloud(){',1)[0]
actions=(base/"ConcertSongAction.java").read_text()
assert 'String[] items={"Настройки концерта","Экспорт концерта","Удалить концерт"}' in program_menu
assert 'else if(i==1)exportConcert(p);' in program_menu
assert 'else if(i==1)settingsDialog(true);' in stage_menu
assert 'EDIT,REMOVE,MOVE' in actions and 'EDIT,REMOVE' in actions
assert 'Синхронизировать' not in program_menu+song_options+stage_menu+cloud_menu+actions
assert 'case SYNC:' not in s
assert 'options.add(0,"Сохранить изменения");options.add(1,"Отменить изменения")' in song_options
assert 'handler.onClick(d,i-(pending?2:0))' in song_options
assert 'if(fromStage){renderStage();CloudSync.pushStageEdit(this,changed.id);}' in s
assert 'else{render();CloudSync.request(this,0);}' in s
assert 'Синхронизировать и переключить' in s and 'CloudSync.syncBeforeSwitch' in s
print("Private 1.9.6 unified main menu, concert creation, offline actions, context actions and automatic sync guards passed")

# Private 1.9.9: reading-only muted chevrons, gesture-following lineless wipe, bounded memory and unchanged cached rendering.
turn=(base/"StageTurnView.java").read_text();turn_plan=(base/"StageTurnPlan.java").read_text()
assert 'private View backButton(Runnable fn){return backButton(fn,false);}' in s
assert 'backButton(this::onBackPressed,true)' in s
assert s.count('backButton(this::onBackPressed,true)')==1
assert 'back=backButton(()->{});' in s and 'View back=backButton(this::returnToConcerts)' in s
assert 'workSurface.addView(stageTurn,new FrameLayout.LayoutParams(-1,-1))' in s
assert 'StageColumn target=new StageColumn(this,dp(10),dp(2),dp(52))' in s
assert 'StageLyricsView lyrics=new StageLyricsView(this);lyrics.present(prepared)' in s
assert 'foot.addView(makeStageFooter(index)' in s
assert 'scroll.getWidth()==prepared.key.width&&scroll.getHeight()==prepared.key.height?target:null' in s
assert 'StagePage ready=stagePages.get(key);if(ready==null)return false' in s
assert 'shown.key.equals(live)' in s and 'stageRoot.isLayoutRequested()' in s
assert 'stageTurn.start(stageRoot,target,direction,stageLight)' in s
assert 'stageTurn.progress(StageTurnPlan.progress(x,direction,stageRoot.getWidth()))' in s
assert 'if(StageTurnPlan.commits(x,y,dp(56)))' in s and 'else settleStageTurn(false)' in s
assert 'boolean commit=stageTurnCommitted;int index=stageTurnIndex;StagePage ready=stageTurnPage' in s
assert 'if(ready.key.equals(now))showStageIndex(index,ready);else requestStageIndex(index)' in s
assert 'int next=stageStep(from,direction);if(next>=0&&next!=from)requestStageIndex(next)' in s
assert 'if(stageTurn!=null)stageTurn.dropBuffers()' in s
assert 'a.removeAllListeners();a.removeAllUpdateListeners();a.cancel()' in turn
assert 'capture(front,current);capture(behind,target)' in turn
assert 'c.drawBitmap(behind,null,screen,image)' in turn and 'c.drawBitmap(front,null,screen,image)' in turn and 'c.clipRect(0,0,x,h)' in turn and 'c.clipRect(x,0,w,h)' in turn
assert 'c.drawLine(' not in turn and 'setStrokeWidth(' not in turn
assert 'StageTurnPlan.boundary(w,direction,progress)' in turn
assert all(v not in turn for v in ('LinearGradient','cubicTo','clipPath','drawPath','drawRect','flip(c,w)'))
assert 'if(progress<=0){c.drawBitmap(front,null,screen,image);return;}' in turn and 'if(progress>=1)return;' in turn
assert 'catch(RuntimeException|OutOfMemoryError unavailable)' in turn and 'dropBuffers();return false;' in turn
assert 'front=null;behind=null;' in turn and 'SETTLE_MS=190' in turn_plan
print("Private 1.9.9 back colors, full-screen lineless wipe, safe cancel/fallback, cached geometry and memory guards passed")

# 2.0: all titleless action menus omit the return row; only major settings omit their title chevron.
menu_builder=s.split('private void buildMenu(){',1)[1].split('private LinearLayout menuEntries;',1)[0]
assert 'back=null;' in menu_builder and 'super.setCustomTitle(null)' in menu_builder
assert 'outer.setPadding(dp(0),dp(8),dp(4),dp(8))' in menu_builder
assert 'menuEntries.getChildAt(i).setOnClickListener(v->{dialog.dismiss();menuClick.onClick(dialog,index);})' in s
assert 'backDialog("Настройки синхронизации").withoutHeaderBack()' in s
assert 'backDialog(fromStage?"Настройки сцены":"Настройки приложения").withoutHeaderBack()' in s
assert 'header.addView(editorBack,new LinearLayout.LayoutParams(dp(48),dp(48)))' in editor
assert 'weight(header,titleRow);full(c,header)' in editor and 'editorDialog(editorBack).parent(parent).onStepBack(remember)' in editor
assert 'w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(surface))' in s
assert 'w.setStatusBarColor(surface)' in s and 'w.setNavigationBarColor(stageLight&&Build.VERSION.SDK_INT<26?0xff111417:surface)' in s
assert 'w.setNavigationBarContrastEnforced(false)' in s
assert 'if(saveSettings())rememberColors();' in s
assert 'stageRoot=stageColumn;root=stageRoot;root.setBackgroundColor(stagePalette().background)' in s
assert 'target.setBackgroundColor(stagePalette().background)' in s
assert 'colorSwatches(selected[i],fullPalette,22)' in s
print("2.0 compact menus, editor bars, selected stage palette and local color-theme choice passed")

assert 'ThemePalette.stageColors(stageLight,stageColorTheme,fontColorTheme)' in s
assert 'stagePalette().muted,stagePalette().note,edge' in s
print("2.0 stage and swipe previews use the approved selected theme endpoints")

assert 'if(slot==0)colorTheme=choice;else if(slot==1)stageColorTheme=choice;else fontColorTheme=choice;' in s
assert 'getInt("stageColorTheme",colorTheme)' in s
assert 'colorButton.setOnClickListener(v->{dialog.dismiss();colorSettings(fromStage);})' in s
assert 'ThemePalette.of(stageLight,colorTheme)' in s
print("2.0 independent UI and stage palette preferences passed")

# 2.1: independent color controls, stage preview, direct editor return, safe clipboard.
settings=s.split('private void settingsDialog(boolean fromStage)',1)[1].split('private LinearLayout colorSwatches',1)[0]
colors=s.split('private void colorSettings(boolean fromStage)',1)[1].split('private void exportConcert',1)[0]
assert 'Настройки цвета' in settings and 'Цветовая тема приложения' not in settings
assert 'Светлая тема' not in settings and 'Светлая тема' in colors
assert 'Цвет приложения","Фон концертного режима","Цвет шрифта' in colors
assert 'backDialog("Настройки цвета").parent(()->settingsDialog(fromStage))' in colors
assert 'Предпросмотр концертного режима' in colors and 'colors.foreground' in colors and 'colors.background' in colors
assert 'dialog.dismiss();render();if(!isFinishing()&&!isDestroyed())colorSettings(fromStage)' in colors
assert 'getInt("fontColorTheme",stageColorTheme)' in s
assert 'editSong(s,s==null?this::addSongMenu:null)' in s and 'case EDIT:editSong(s,null);break;' in s
assert 'AuthClipboardPlan.acceptAutomatic(away,true,previous,code)' in s
assert 'if(code!=null&&active()&&field.getText().length()==0)' in s
assert 'field.setOnClickListener(v->pasteExplicit())' in s
assert 'clipboard.detach();if(authClipboard==clipboard)authClipboard=null' in s
print("2.1 color settings, independent font, preview, direct editor return and authorization clipboard guards passed")

for key in ('colorTheme','stageColorTheme','fontColorTheme'):
    assert 'o.put("'+key+'",'+key+')' in s
    assert 'o.optInt("'+key+'",'+key+')' in s
assert 'writeColors(o);' in s.split('private JSONObject serialize()',1)[1].split('private void deserialize(',1)[0]
assert 'writeColors(previous);' in s and 'CloudSync.request(this,1200)' in s

chooser=s.split("private void chooseCloud(boolean firstLaunch,Runnable parent)",1)[1].split("private void chooseCloudProvider",1)[0]
assert 'heading.setTextAlignment(View.TEXT_ALIGNMENT_CENTER)' in chooser
assert 'getPaint().measureText(fullTitle)' in chooser
assert r'Выберите\nоблачное хранилище' in chooser
assert 'new FrameLayout.LayoutParams(-1,-2,Gravity.CENTER)' in chooser
assert 'setCanceledOnTouchOutside(false)' in chooser

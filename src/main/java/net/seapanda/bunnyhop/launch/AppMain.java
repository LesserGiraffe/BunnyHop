/*
 * Copyright 2017 K.Koike
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package net.seapanda.bunnyhop.launch;

import static net.seapanda.bunnyhop.common.configuration.BhConstants.Compile.ConfigFile.ID_LOCAL;
import static net.seapanda.bunnyhop.common.configuration.BhConstants.Compile.ConfigFile.ID_REMOTE;
import static net.seapanda.bunnyhop.common.configuration.BhConstants.Message.LOG_FILE_SIZE_LIMIT;
import static net.seapanda.bunnyhop.common.configuration.BhConstants.Message.MAX_LOG_FILE_NUM;
import static net.seapanda.bunnyhop.utility.Utility.execPath;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.awt.SplashScreen;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.function.Supplier;
import javafx.application.Application;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.ButtonType;
import javafx.stage.Stage;
import javafx.stage.WindowEvent;
import net.seapanda.bunnyhop.bhruntime.BhRuntimeType;
import net.seapanda.bunnyhop.bhruntime.ctrl.local.RmiLocalBhRuntimeController;
import net.seapanda.bunnyhop.bhruntime.ctrl.remote.RmiRemoteBhRuntimeController;
import net.seapanda.bunnyhop.bhruntime.launch.LocalBhProgramLauncherImpl;
import net.seapanda.bunnyhop.bhruntime.launch.RemoteBhProgramLauncherImpl;
import net.seapanda.bunnyhop.bhruntime.message.BhRuntimeMessageDispatcher;
import net.seapanda.bunnyhop.bhruntime.message.IoMessageProcessorImpl;
import net.seapanda.bunnyhop.common.configuration.BhConstants;
import net.seapanda.bunnyhop.common.configuration.BhSettings;
import net.seapanda.bunnyhop.common.configuration.BhSettings.Runtime;
import net.seapanda.bunnyhop.common.text.TextDefs;
import net.seapanda.bunnyhop.common.text.TextFetcher;
import net.seapanda.bunnyhop.compile.CompilerConfig;
import net.seapanda.bunnyhop.compile.SourceNodeCollector;
import net.seapanda.bunnyhop.debugger.model.BhDebugger;
import net.seapanda.bunnyhop.debugger.model.DebugMessageProcessorImpl;
import net.seapanda.bunnyhop.debugger.model.DebugUtil;
import net.seapanda.bunnyhop.debugger.model.breakpoint.BreakpointCache;
import net.seapanda.bunnyhop.debugger.service.EntryPointPresenter;
import net.seapanda.bunnyhop.debugger.service.ThreadContextPresenter;
import net.seapanda.bunnyhop.debugger.view.factory.DebugViewFactoryImpl;
import net.seapanda.bunnyhop.export.JsonProjectExporter;
import net.seapanda.bunnyhop.export.JsonProjectImporter;
import net.seapanda.bunnyhop.linter.model.CompileErrorChecker;
import net.seapanda.bunnyhop.linter.model.CompileErrorNodeCache;
import net.seapanda.bunnyhop.node.model.BhNode;
import net.seapanda.bunnyhop.node.model.derivative.DerivativeReplacerWithCache;
import net.seapanda.bunnyhop.node.model.event.CommonDataSupplier;
import net.seapanda.bunnyhop.node.model.event.ScriptConnectorEventInvokerImpl;
import net.seapanda.bunnyhop.node.model.event.ScriptNodeEventInvokerImpl;
import net.seapanda.bunnyhop.node.model.factory.BhNodeFactoryImpl;
import net.seapanda.bunnyhop.node.model.factory.BhNodeMvcBuilderImpl;
import net.seapanda.bunnyhop.node.model.factory.BhNodeRepository;
import net.seapanda.bunnyhop.node.model.factory.ModelGenerator;
import net.seapanda.bunnyhop.node.model.factory.XmlBhNodeRepository;
import net.seapanda.bunnyhop.node.model.service.DerivativeCache;
import net.seapanda.bunnyhop.node.view.factory.BhNodeViewFactoryImpl;
import net.seapanda.bunnyhop.node.view.factory.PrivateTemplateButtonFactoryImpl;
import net.seapanda.bunnyhop.node.view.service.BhNodeViewSupervisor;
import net.seapanda.bunnyhop.node.view.style.BhNodeViewStyleFactory;
import net.seapanda.bunnyhop.node.view.style.JsonBhNodeViewStyleFactory;
import net.seapanda.bunnyhop.nodeselection.control.BhNodeSelectionViewManagerImpl;
import net.seapanda.bunnyhop.nodeselection.model.JsonBhNodeCategoryTree;
import net.seapanda.bunnyhop.nodeselection.view.BhNodeCategoryBuilder;
import net.seapanda.bunnyhop.nodeselection.view.FxmlBhNodeSelectionViewFactory;
import net.seapanda.bunnyhop.runtime.api.message.BhProgramEvent;
import net.seapanda.bunnyhop.service.KeyCodeConverter;
import net.seapanda.bunnyhop.service.LogManager;
import net.seapanda.bunnyhop.service.accesscontrol.TransactionManagerImpl;
import net.seapanda.bunnyhop.service.message.BhMessageService;
import net.seapanda.bunnyhop.service.message.MessageService;
import net.seapanda.bunnyhop.service.script.BhScriptRepositoryImpl;
import net.seapanda.bunnyhop.service.undo.UndoRedoAgent;
import net.seapanda.bunnyhop.simulator.api.BhSimulator;
import net.seapanda.bunnyhop.simulator.api.BhSimulatorFactory;
import net.seapanda.bunnyhop.simulator.api.BhSimulatorSettings;
import net.seapanda.bunnyhop.simulator.api.KeyboardKey;
import net.seapanda.bunnyhop.simulator.api.SimulatorCmdProcessor;
import net.seapanda.bunnyhop.ui.control.SharedSearchBoxController;
import net.seapanda.bunnyhop.ui.model.ExclusiveSelection;
import net.seapanda.bunnyhop.ui.service.window.WindowStateManager;
import net.seapanda.bunnyhop.ui.service.window.WindowStateManagerImpl;
import net.seapanda.bunnyhop.utility.log.FileLogger;
import net.seapanda.bunnyhop.utility.serialization.ReferenceTypeAdapterFactory;
import net.seapanda.bunnyhop.utility.textdb.JsonTextDatabase;
import net.seapanda.bunnyhop.workspace.control.TrashCanController;
import net.seapanda.bunnyhop.workspace.control.WorkspaceSetController;
import net.seapanda.bunnyhop.workspace.model.CopyAndPaste;
import net.seapanda.bunnyhop.workspace.model.CutAndPaste;
import net.seapanda.bunnyhop.workspace.model.WorkspaceSet;
import net.seapanda.bunnyhop.workspace.model.factory.WorkspaceFactoryImpl;
import net.seapanda.bunnyhop.workspace.view.WorkspaceSetViewCallBackRegistry;
import org.apache.commons.lang3.mutable.MutableBoolean;
import org.apache.commons.lang3.mutable.MutableInt;

/**
 * BunnyHop アプリケーションのエントリポイントとなるクラス.
 * JavaFX アプリケーションの起動, 初期化, 終了処理を管理する.
 *
 * @author K.Koike
 */
public class AppMain extends Application {

  public static void main(String[] args) {
    launch(args);
  }

  /** BhSimulator 終了待ち用. */
  private Future<?> simFuture;
  
  @Override
  public void start(Stage stage) throws Exception {
    var msgService = new BhMessageService();
    final AppManifest manifest = AppManifest.create(Path.of(execPath, "Manifest.json"));
    final NodeManifest nodeManifest = NodeManifest.create(manifest.nodeManifest);
    var logger = new FileLogger(
        manifest.log.dir, manifest.log.filePrefix, LOG_FILE_SIZE_LIMIT, MAX_LOG_FILE_NUM);
    try {
      BhSettings settings = importFromJson(new BhSettings(), manifest.settings.app);
      String language = settings.locale.get();
      final Path appLangFile =
          manifest.locales.dir.resolve(language).resolve(manifest.locales.fileName);
      final Path nodeLangFile =
          nodeManifest.locales.dir.resolve(language).resolve(nodeManifest.locales.fileName);

      final var textDb = new JsonTextDatabase(appLangFile);
      TextDefs.setTextDatabase(textDb);
      TextFetcher.setTextDatabase(textDb);
      LogManager.initialize(logger);

      BhSimulator simulator = createSimulator(manifest.settings.simulator);
      simFuture = simulator.startAsync(settings.simulator.initTimeout.get());
      final SimulatorCmdProcessor simCmdProcessor = simulator.getCmdProcessor();

      final var debugStage = new Stage();
      final var windowStateManager = new WindowStateManagerImpl(stage, debugStage, settings);
      final var wss = new WorkspaceSet();
      final var wssViewCbRegistry = new WorkspaceSetViewCallBackRegistry(wss);
      final var compileErrorNodeCache = new CompileErrorNodeCache(wss);
      final var executableNodeCollector =
          new SourceNodeCollector(wss, compileErrorNodeCache, msgService);
      final var compileErrChecker = new CompileErrorChecker(wss);
      final var undoRedoAgent = new UndoRedoAgent(wss);
      final var derivativeCache = new DerivativeCache();
      final var nodeViewSuperVisor = new BhNodeViewSupervisor(wss);
      final var txnManager =
          new TransactionManagerImpl(derivativeCache, compileErrChecker, undoRedoAgent);
      final var wssCtrl = new WorkspaceSetController(wss, txnManager);
      final var nodeSelViewProxy = new BhNodeSelectionViewManagerImpl(
          wssCtrl::addNodeSelectionView,
          wssCtrl::removeNodeSelectionView,
          settings.ui.currentNodeSelectionViewZoomLevel);
      final var scriptRepository = new BhScriptRepositoryImpl(
          manifest.runtime.launch.scriptDir, nodeManifest.eventHandler.dir);
      final var viewStyleFactory =
          new JsonBhNodeViewStyleFactory(nodeManifest.view.styleDir.resolve(language));

      final var nodeSelViewFactory =
          new FxmlBhNodeSelectionViewFactory(manifest.view.nodeSelection);
      final var buttonFactory = new PrivateTemplateButtonFactoryImpl(
          nodeManifest.view.privateTemplateButton,
          viewStyleFactory,
          nodeSelViewFactory,
          nodeSelViewProxy,
          txnManager,
          stage::getScene);
      final var nodeViewFactory = new BhNodeViewFactoryImpl(viewStyleFactory);
      final var nodeRepository = new XmlBhNodeRepository(scriptRepository);
      final var trashCanCtrl = new TrashCanController();
      final var mvcBuilder = new BhNodeMvcBuilderImpl(
          nodeViewFactory,
          buttonFactory,
          txnManager,
          trashCanCtrl,
          wss,
          nodeSelViewProxy,
          nodeViewSuperVisor,
          settings);
      final var nodeFactory = new BhNodeFactoryImpl(nodeRepository, mvcBuilder);
      final var nodeTextDb = new JsonTextDatabase(nodeLangFile);
      final var commonDataSupplier = new CommonDataSupplier(
              nodeManifest.eventHandler.bhUtility, scriptRepository, nodeFactory, nodeTextDb);
      final var modelGenerator = new ModelGenerator(
          nodeFactory,
          new DerivativeReplacerWithCache(derivativeCache),
          new ScriptNodeEventInvokerImpl(
              scriptRepository, commonDataSupplier, nodeFactory, nodeTextDb),
          new ScriptConnectorEventInvokerImpl(scriptRepository, commonDataSupplier));
      nodeRepository.collect(
          nodeManifest.model.nodeDir, nodeManifest.model.connectorDir, modelGenerator, nodeTextDb);
      final var categoryTree =
          new JsonBhNodeCategoryTree(nodeManifest.model.templateNodeList, nodeFactory, nodeTextDb);
      final var nodeCategoryBuilder = new BhNodeCategoryBuilder(categoryTree.getRoot());
      final var wsFactory = new WorkspaceFactoryImpl(
          manifest.view.workspace,
          manifest.view.nodeShifter,
          txnManager,
          nodeSelViewProxy,
          msgService,
          nodeViewSuperVisor,
          settings.ui.currentWorkspaceZoomLevel);
      Map<String, CompilerConfig> idToCompilerConfig =
          createCompilerConfigs(manifest.compilerConfig, settings.locale.get());
      final CompilerConfig localCompilerConfig = idToCompilerConfig.get(ID_LOCAL);
      final CompilerConfig remoteCompilerConfig = idToCompilerConfig.get(ID_REMOTE);
      final var localRuntimeCtrl = RmiLocalBhRuntimeController.create(
          simCmdProcessor, msgService, scriptRepository, manifest.runtime.launch.localStart);
      final var localBhProgramCtrl =
          new LocalBhProgramLauncherImpl(localCompilerConfig, localRuntimeCtrl, msgService);
      final var remoteRuntimeCtrl = RmiRemoteBhRuntimeController.create(
          msgService,
          scriptRepository,
          manifest.runtime.launch.remoteStart,
          manifest.runtime.launch.remoteEnd,
          manifest.runtime.launch.remoteGetPort,
          manifest.runtime.launch.remoteGetDestPath);
      final var remoteBhProgramCtrl =
          new RemoteBhProgramLauncherImpl(remoteCompilerConfig, remoteRuntimeCtrl, msgService);

      simulator.getCallbackRegistry().getOnKeyPressed().add(
          key -> onKeyPressed(key, localRuntimeCtrl, remoteRuntimeCtrl, settings.runtime));
      final var sharedSearchBoxCtrl = new SharedSearchBoxController();
      final var breakpointCache = new BreakpointCache(wss);
      final var debugger = new BhDebugger(
          localRuntimeCtrl,
          remoteRuntimeCtrl,
          breakpointCache,
          settings.runtime.currentBhRuntimeType);
      final var debugViewFactory = new DebugViewFactoryImpl(
          manifest.view.callStack,
          manifest.view.variableInspection,
          sharedSearchBoxCtrl,
          debugger,
          wss,
          nodeViewSuperVisor,
          settings);
      final var debugUtil = new DebugUtil(settings.debug.maxErrMsgChars);
      new ThreadContextPresenter(debugger, msgService, nodeViewSuperVisor, debugUtil);
      final var entryPointPresenter = new EntryPointPresenter(
          wss, localRuntimeCtrl, remoteRuntimeCtrl, nodeViewSuperVisor);
      final var mainRoutineIds = List.of(
          localCompilerConfig.getMainRoutineName(), remoteCompilerConfig.getMainRoutineName());
      final var debugMsgProcessor =
          new DebugMessageProcessorImpl(wss, debugger, entryPointPresenter, mainRoutineIds);
      final var msgProcessor = new IoMessageProcessorImpl(msgService);
      new BhRuntimeMessageDispatcher(
          msgProcessor, debugMsgProcessor, simCmdProcessor, localRuntimeCtrl, txnManager);
      new BhRuntimeMessageDispatcher(
          msgProcessor, debugMsgProcessor, simCmdProcessor, remoteRuntimeCtrl, txnManager);
      final var pastePosOffsetCount = new MutableInt(-2);
      final var copyAndPaste = new CopyAndPaste(
          nodeFactory,
          pastePosOffsetCount,
          settings.ui.trackNodeInCurrentWorkspace,
          settings.ui.trackNodeInInactiveWorkspace);
      final var cutAndPaste = new CutAndPaste(
          pastePosOffsetCount,
          settings.ui.trackNodeInCurrentWorkspace,
          settings.ui.trackNodeInInactiveWorkspace);
      final var projImporter = new JsonProjectImporter(nodeFactory, wsFactory, msgService);
      final var projExporter = new JsonProjectExporter(msgService);
      if (!validateNodeViewStyles(nodeRepository, viewStyleFactory)) {
        return;
      }
      final var sceneBuilder = new SceneBuilder(
          manifest,
          nodeManifest,
          stage,
          wss,
          nodeCategoryBuilder.getCategoryRoot(),
          txnManager,
          nodeFactory,
          wsFactory,
          debugViewFactory,
          nodeSelViewFactory,
          debugUtil,
          undoRedoAgent,
          nodeSelViewProxy,
          localBhProgramCtrl,
          remoteBhProgramCtrl,
          projImporter,
          projExporter,
          copyAndPaste,
          cutAndPaste,
          msgService,
          breakpointCache,
          compileErrorNodeCache,
          debugger,
          executableNodeCollector,
          wssCtrl,
          sharedSearchBoxCtrl,
          trashCanCtrl,
          windowStateManager,
          simulator,
          nodeViewSuperVisor,
          wssViewCbRegistry,
          settings);

      setOnCloseHandler(
          stage,
          localRuntimeCtrl,
          remoteRuntimeCtrl,
          msgService,
          windowStateManager,
          simulator,
          () -> exportSettings(
              manifest.settings.app, settings, manifest.settings.simulator, simulator),
          remoteRuntimeCtrl::isProgramRunning,
          wss::isDirty,
          () -> sceneBuilder.menuBarCtrl.save(wss));
      msgService.setWindowStyle(sceneBuilder.scene.getStylesheets());
      msgService.setMainMsgArea(sceneBuilder.msgViewCtrl.getMsgArea());
      sceneBuilder.createWindows(stage, debugStage, wsFactory);
      undoRedoAgent.deleteCommands();

      if (SplashScreen.getSplashScreen() != null) {
        SplashScreen.getSplashScreen().close();
      }
    } catch (Throwable e) {
      String cause = "\n  " + (e.getCause() == null ? "" : e.getCause());
      String msg = "Application Start Error.\n  %s  %s".formatted(e, cause);
      logger.error(msg);
      msgService.alert(AlertType.ERROR, msg, null, e.toString(), ButtonType.OK);
      System.exit(-1);
    }
  }

  /** シミュレータを作成する. */
  private static BhSimulator createSimulator(Path simSettingFile) throws Exception {
    BhSimulatorSettings settings = importFromJson(new BhSimulatorSettings(), simSettingFile);
    return BhSimulatorFactory.create(settings);
  }

  /**
   * {@code configFilePath} で指定された設定ファイルからコンパイルに関する設定一覧を取得する.
   *
   * @param configFilePath コンパイルに関する設定が書かれたファイルのパス
   * @param language 言語設定
   * @return ID と {@link CompilerConfig} の対応関係を格納したマップ
   * @throws AppInitializationException 設定ファイルの読み込みに失敗した場合, もしくは,
   *     ID が local と remote の項目が設定ファイルに存在しない場合
   */
  private static Map<String, CompilerConfig> createCompilerConfigs(
      Path configFilePath, String language)
      throws AppInitializationException {
    Map<String, CompilerConfig> idToCompilerConfig;
    try {
      idToCompilerConfig = CompilerConfig.readConfig(configFilePath, language);
    } catch (Exception e) {
      throw new AppInitializationException("Failed to read a compile configuration file.", e);
    }
    if (idToCompilerConfig.containsKey(ID_LOCAL) && idToCompilerConfig.containsKey(ID_REMOTE)) {
      return idToCompilerConfig;
    }
    throw new AppInitializationException(
        "The compile configuration must contain entries whose IDs are 'local' and 'remote'.\n  (%s)"
            .formatted(configFilePath.toAbsolutePath()));
  }

  /** シミュレータがフォーカスを持っているときにキーが押されたときの処理. */
  private void onKeyPressed(
      KeyboardKey key,
      RmiLocalBhRuntimeController localCtrl,
      RmiRemoteBhRuntimeController remoteCtrl,
      Runtime runtimeSettings) {
    KeyCodeConverter.toBhProgramEventName(key)
        .map(BhProgramEvent::new)
        .ifPresent(bhEvent -> {
          if (runtimeSettings.currentBhRuntimeType.get() == BhRuntimeType.LOCAL) {
            localCtrl.send(bhEvent);
          } else {
            remoteCtrl.send(bhEvent);
          }
        });
  }

  /** 終了処理を登録する. */
  private void setOnCloseHandler(
      Stage stage,
      RmiLocalBhRuntimeController localCtrl,
      RmiRemoteBhRuntimeController remoteCtrl,
      BhMessageService msgService,
      WindowStateManager windowStateManager,
      BhSimulator simulator,
      Runnable fnExportSettings,
      Supplier<Boolean> fnIsProgramRunning,
      Supplier<Boolean> fnIsProjectDirty,
      Supplier<Boolean> fnSave) {
    MutableBoolean killRemoteProcess = new MutableBoolean(false);
    stage.setOnCloseRequest(event -> onCloseRequest(
        event,
        killRemoteProcess,
        msgService,
        windowStateManager,
        fnExportSettings,
        fnIsProgramRunning,
        fnIsProjectDirty,
        fnSave));
    stage.showingProperty().addListener((observable, oldValue, newValue) -> terminate(
        localCtrl,
        remoteCtrl,
        simulator,
        msgService,
        killRemoteProcess.getValue(),
        oldValue,
        newValue));
  }

  /** BunnyHop を閉じる前の処理. */
  private void onCloseRequest(
      WindowEvent event,
      MutableBoolean terminate,
      MessageService msgService,
      WindowStateManager windowManager,
      Runnable fnExportSettings,
      Supplier<Boolean> fnIsProgramRunning,
      Supplier<Boolean> fnIsProjectDirty,
      Supplier<Boolean> fnSave) {
    switch (askIfSaveProject(msgService, fnIsProjectDirty)) {
      case YES -> fnSave.get();
      case CANCEL -> {
        event.consume();
        return;
      }
      default -> { /* Do nothing. */ }
    }

    switch (askIfStopProgram(msgService, fnIsProgramRunning)) {
      case YES -> terminate.setTrue();
      case CANCEL -> event.consume();
      default -> { /* Do nothing. */ }
    }

    windowManager.saveWindowStates();
    fnExportSettings.run();
  }

  /** オブジェクトをファイルに保存する. */
  private static void exportToJson(Object src, Path path) {
    Gson gson = new GsonBuilder()
        .setPrettyPrinting()
        .registerTypeAdapterFactory(new ReferenceTypeAdapterFactory())
        .create();
    try {
      Files.createDirectories(path.toAbsolutePath().getParent());
      try (var jw = gson.newJsonWriter(new FileWriter(path.toAbsolutePath().toString()))) {
        gson.toJson(src, src.getClass(), jw);
      }
    } catch (IOException e) { /* Do nothing.*/ }
  }

  /** オブジェクトの値をファイルから読み込む. */
  private static <T> T importFromJson(T defaultVal, Path path) {
    Gson gson = new GsonBuilder()
        .registerTypeAdapterFactory(new ReferenceTypeAdapterFactory())
        .create();
    try (var jr = gson.newJsonReader(new FileReader(path.toAbsolutePath().toString()))) {
      return gson.fromJson(jr, defaultVal.getClass());
    } catch (IOException e) { /* Do nothing.*/ }
    return defaultVal;
  }

  /** アプリケーションの設定をファイルに保存する. */
  private static void exportSettings(
      Path bhSettingFilePath,
      BhSettings settings,
      Path bhSimSettingFilePath,
      BhSimulator simulator) {
    exportToJson(settings, bhSettingFilePath);
    exportToJson(simulator.getCurrentSettings(), bhSimSettingFilePath);
  }

  /**
   * プロジェクトを保存するかどうかを訪ねる.
   * プロジェクトがダーティでないない場合は何も尋ねない.
   *
   * @return YES プロジェクトを保存する <br>
   *        NO プロジェクトを保存しない <br>
   *        CANCEL キャンセルを選択 <br>
   *        NONE_OF_THEM 何も尋ねなかった場合
   */
  public ExclusiveSelection askIfSaveProject(
      MessageService messageService, Supplier<Boolean> fnIsProjectDirty) {
    if (!fnIsProjectDirty.get()) {
      return ExclusiveSelection.NONE_OF_THEM;
    }
    Optional<ButtonType> selected = messageService.alert(
        Alert.AlertType.CONFIRMATION,
        TextDefs.Export.AskIfSave.title.get(),
        null,
        TextDefs.Export.AskIfSave.body.get(),
        ButtonType.YES, ButtonType.NO, ButtonType.CANCEL);
    
    return selected.map(btnType -> {
      if (btnType.equals(ButtonType.YES)) {
        return ExclusiveSelection.YES;
      } else if (btnType.equals(ButtonType.NO)) {
        return ExclusiveSelection.NO;
      } else {
        return ExclusiveSelection.CANCEL;
      }
    }).orElse(ExclusiveSelection.NONE_OF_THEM);
  }

  /** BunnyHop の終了処理. */
  private void terminate(
      RmiLocalBhRuntimeController localCtrl,
      RmiRemoteBhRuntimeController remoteCtrl,
      BhSimulator simulator,
      BhMessageService msgService,
      boolean killRemoteRuntime,
      Boolean oldVal,
      Boolean newVal) {
    if (oldVal == true && newVal == false) {
      localCtrl.end();
      remoteCtrl.end(killRemoteRuntime, BhConstants.BhRuntime.Timeout.REMOTE_END_ON_EXIT);
      msgService.close();
      simulator.halt();
      try {
        simFuture.get();
      } catch (InterruptedException | ExecutionException e) { /* do nothing. */ }
      System.exit(0);
    }
  }

  private boolean validateNodeViewStyles(
      BhNodeRepository repository, BhNodeViewStyleFactory factory) {
    boolean allExist = true;
    for (BhNode node : repository.getAll()) {
      if (!factory.canCreateStyleOf(node.getStyleId())) {
        allExist = false;
        LogManager.logger().error(
            "A node style (%s) is not found among *.json files.", node.getStyleId());
      }
    }
    return allExist;
  }

  /**
   * 現在実行中のプログラムを止めるかどうかを訪ねる.
   * プログラムを実行中でない場合は何も尋ねない.
   *
   * @return YES プログラムを止める <br>
   *         NO プログラムを止めない <br>
   *         CANCEL キャンセルを選択 <br>
   *         NONE_OF_THEM 何も尋ねなかった場合
   */
  private ExclusiveSelection askIfStopProgram(
      MessageService msgService, Supplier<Boolean> fnIsProgramRunning) {
    if (!fnIsProgramRunning.get()) {
      return ExclusiveSelection.NONE_OF_THEM;
    }
    Optional<ButtonType> selected = msgService.alert(
        AlertType.CONFIRMATION,
        TextDefs.BhRuntime.Remote.AskIfStop.title.get(),
        null,
        TextDefs.BhRuntime.Remote.AskIfStop.body.get(),
        ButtonType.YES, ButtonType.NO, ButtonType.CANCEL);

    return selected.map((btnType) -> {
      if (btnType.equals(ButtonType.YES)) {
        return ExclusiveSelection.YES;
      } else if (btnType.equals(ButtonType.NO)) {
        return ExclusiveSelection.NO;
      } else {
        return ExclusiveSelection.CANCEL;
      }
    }).orElse(ExclusiveSelection.NONE_OF_THEM);
  }
}

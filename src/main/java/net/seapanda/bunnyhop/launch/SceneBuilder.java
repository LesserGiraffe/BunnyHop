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

import static java.nio.file.FileVisitOption.FOLLOW_LINKS;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.stream.Stream;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.control.TreeItem;
import javafx.scene.image.Image;
import javafx.scene.layout.VBox;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.WindowEvent;
import net.seapanda.bunnyhop.bhruntime.launch.LocalBhProgramLauncher;
import net.seapanda.bunnyhop.bhruntime.launch.RemoteBhProgramLauncher;
import net.seapanda.bunnyhop.common.configuration.BhConstants;
import net.seapanda.bunnyhop.common.configuration.BhSettings;
import net.seapanda.bunnyhop.common.text.TextDefs;
import net.seapanda.bunnyhop.compile.SourceNodeCollector;
import net.seapanda.bunnyhop.debugger.control.BreakpointListController;
import net.seapanda.bunnyhop.debugger.control.DebugViewController;
import net.seapanda.bunnyhop.debugger.control.DebugWindowController;
import net.seapanda.bunnyhop.debugger.control.StepExecutionViewController;
import net.seapanda.bunnyhop.debugger.control.ThreadSelectorController;
import net.seapanda.bunnyhop.debugger.control.ThreadStateViewController;
import net.seapanda.bunnyhop.debugger.model.DebugUtil;
import net.seapanda.bunnyhop.debugger.model.Debugger;
import net.seapanda.bunnyhop.debugger.model.breakpoint.BreakpointCache;
import net.seapanda.bunnyhop.debugger.view.factory.DebugViewFactory;
import net.seapanda.bunnyhop.export.ProjectExporter;
import net.seapanda.bunnyhop.export.ProjectImporter;
import net.seapanda.bunnyhop.linter.control.ErrorNodeListController;
import net.seapanda.bunnyhop.linter.model.CompileErrorNodeCache;
import net.seapanda.bunnyhop.node.model.factory.BhNodeFactory;
import net.seapanda.bunnyhop.node.view.effect.VisualEffectManager;
import net.seapanda.bunnyhop.nodeselection.control.BhNodeCategoryListController;
import net.seapanda.bunnyhop.nodeselection.control.BhNodeSelectionViewManager;
import net.seapanda.bunnyhop.nodeselection.model.BhNodeCategory;
import net.seapanda.bunnyhop.nodeselection.view.BhNodeSelectionViewFactory;
import net.seapanda.bunnyhop.service.LogManager;
import net.seapanda.bunnyhop.service.accesscontrol.TransactionManager;
import net.seapanda.bunnyhop.service.message.BhMessageService;
import net.seapanda.bunnyhop.service.undo.UndoRedoAgent;
import net.seapanda.bunnyhop.service.undo.UserOperation;
import net.seapanda.bunnyhop.simulator.api.BhSimulator;
import net.seapanda.bunnyhop.ui.control.FoundationController;
import net.seapanda.bunnyhop.ui.control.MenuBarController;
import net.seapanda.bunnyhop.ui.control.MenuViewController;
import net.seapanda.bunnyhop.ui.control.MessageViewController;
import net.seapanda.bunnyhop.ui.control.NodeSearchViewController;
import net.seapanda.bunnyhop.ui.control.SearchBoxController;
import net.seapanda.bunnyhop.ui.control.SharedSearchBoxController;
import net.seapanda.bunnyhop.ui.service.window.WindowStateManager;
import net.seapanda.bunnyhop.ui.view.ViewConstructionException;
import net.seapanda.bunnyhop.utility.math.Vec2D;
import net.seapanda.bunnyhop.workspace.control.TrashCanController;
import net.seapanda.bunnyhop.workspace.control.WorkspaceSelectorController;
import net.seapanda.bunnyhop.workspace.control.WorkspaceSetController;
import net.seapanda.bunnyhop.workspace.model.CopyAndPaste;
import net.seapanda.bunnyhop.workspace.model.CutAndPaste;
import net.seapanda.bunnyhop.workspace.model.Workspace;
import net.seapanda.bunnyhop.workspace.model.WorkspaceSet;
import net.seapanda.bunnyhop.workspace.model.factory.WorkspaceFactory;
import net.seapanda.bunnyhop.workspace.view.WorkspaceSetViewCallBackRegistry;

/**
 * GUI 画面のロードと初期化を行う.
 *
 * @author K.Koike
 */
class SceneBuilder {

  final Scene scene;
  private final Scene debugScene;
  private final WorkspaceSetController wssCtrl;
  private final DebugWindowController debugWindowCtrl;

  private final AppManifest manifest;
  private final NodeManifest nodeManifest;
  private final Stage stage;
  private final WorkspaceSet wss;
  private final TreeItem<BhNodeCategory> nodeCategoryRoot;
  private final TransactionManager txnManager;
  private final BhNodeFactory nodeFactory;
  private final WorkspaceFactory wsFactory;
  private final DebugViewFactory debugViewFactory;
  private final BhNodeSelectionViewFactory nodeSelViewFactory;
  private final DebugUtil debugUtil;
  private final UndoRedoAgent undoRedoAgent;
  private final BhNodeSelectionViewManager nodeSelViewManager;
  private final LocalBhProgramLauncher localCtrl;
  private final RemoteBhProgramLauncher remoteCtrl;
  private final CopyAndPaste copyAndPaste;
  private final CutAndPaste cutAndPaste;
  private final BhMessageService msgService;
  private final BreakpointCache breakpointCache;
  private final CompileErrorNodeCache compileErrorNodeCache;
  private final Debugger debugger;
  private final SourceNodeCollector executableNodeCollector;
  private final SharedSearchBoxController sharedSearchBoxCtrl;
  private final TrashCanController trashCanCtrl;
  private final WindowStateManager windowStateManager;
  private final BhSimulator simulator;
  private final VisualEffectManager effectManager;
  private final WorkspaceSetViewCallBackRegistry wssViewCbRegistry;
  private final BhSettings settings;
  final MenuBarController menuBarCtrl;
  final MessageViewController msgViewCtrl;


  /** コンストラクタ. */
  SceneBuilder(
      AppManifest manifest,
      NodeManifest nodeManifest,
      Stage stage,
      WorkspaceSet wss,
      TreeItem<BhNodeCategory> nodeCategoryRoot,
      TransactionManager txnManager,
      BhNodeFactory nodeFactory,
      WorkspaceFactory wsFactory,
      DebugViewFactory debugViewFactory,
      BhNodeSelectionViewFactory nodeSelViewFactory,
      DebugUtil debugUtil,
      UndoRedoAgent undoRedoAgent,
      BhNodeSelectionViewManager nodeSelViewManager,
      LocalBhProgramLauncher localCtrl,
      RemoteBhProgramLauncher remoteCtrl,
      ProjectImporter importer,
      ProjectExporter exporter,
      CopyAndPaste copyAndPaste,
      CutAndPaste cutAndPaste,
      BhMessageService msgService,
      BreakpointCache breakpointCache,
      CompileErrorNodeCache compileErrorNodeCache,
      Debugger debugger,
      SourceNodeCollector executableNodeCollector,
      WorkspaceSetController wssCtrl,
      SharedSearchBoxController sharedSearchBoxCtrl,
      TrashCanController trashCanCtrl,
      WindowStateManager windowStateManager,
      BhSimulator simulator,
      VisualEffectManager visualEffectManager,
      WorkspaceSetViewCallBackRegistry wssViewCbRegistry,
      BhSettings settings)
      throws AppInitializationException {
    this.manifest = manifest;
    this.nodeManifest = nodeManifest;
    this.stage = stage;
    this.wss = wss;
    this.nodeCategoryRoot = nodeCategoryRoot;
    this.txnManager = txnManager;
    this.nodeFactory = nodeFactory;
    this.wsFactory = wsFactory;
    this.debugViewFactory = debugViewFactory;
    this.nodeSelViewFactory = nodeSelViewFactory;
    this.debugUtil = debugUtil;
    this.undoRedoAgent = undoRedoAgent;
    this.nodeSelViewManager = nodeSelViewManager;
    this.localCtrl = localCtrl;
    this.remoteCtrl = remoteCtrl;
    this.copyAndPaste = copyAndPaste;
    this.cutAndPaste = cutAndPaste;
    this.msgService = msgService;
    this.breakpointCache = breakpointCache;
    this.compileErrorNodeCache = compileErrorNodeCache;
    this.debugger = debugger;
    this.executableNodeCollector = executableNodeCollector;
    this.sharedSearchBoxCtrl = sharedSearchBoxCtrl;
    this.trashCanCtrl = trashCanCtrl;
    this.windowStateManager = windowStateManager;
    this.simulator = simulator;
    this.effectManager = visualEffectManager;
    this.wssViewCbRegistry = wssViewCbRegistry;
    this.settings = settings;
    this.wssCtrl = wssCtrl;
    this.debugWindowCtrl = new DebugWindowController(debugger);
    Path licenseDir = manifest.licenseDir;
    this.menuBarCtrl = new MenuBarController(
        wss, txnManager, undoRedoAgent, importer, exporter, msgService, licenseDir, settings);
    this.msgViewCtrl = new MessageViewController(settings.search.maxResultsInMainMessage);

    VBox root;
    try {
      FXMLLoader loader = new FXMLLoader(manifest.view.foundation.toUri().toURL());
      loader.setControllerFactory(this::createController);
      root = loader.load();
      scene = createMainScene(root);
    } catch (Exception e) {
      var msg = "Failed to load %s".formatted(manifest.view.foundation);
      throw new AppInitializationException(msg, e);
    }
    try {
      FXMLLoader loader = new FXMLLoader(manifest.view.debugWindow.toUri().toURL());
      loader.setControllerFactory(this::createController);
      root = loader.load();
      debugScene = new Scene(root);
      debugScene.getStylesheets().addAll(scene.getStylesheets());
    } catch (Exception e) {
      var msg = "Failed to load %s".formatted(manifest.view.debugWindow);
      throw new AppInitializationException(msg, e);
    }
  }

  /** 各種ビューのコントローラを作成する. */
  private Object createController(Class<?> type) {
    if (type == ThreadSelectorController.class) {
      return new ThreadSelectorController(debugger);
    }
    if (type == ThreadStateViewController.class) {
      return new ThreadStateViewController(debugger, debugUtil);
    }
    if (type == StepExecutionViewController.class) {
      return new StepExecutionViewController(debugger);
    }
    if (type == DebugWindowController.class) {
      return debugWindowCtrl;
    }
    if (type == WorkspaceSelectorController.class) {
      return new WorkspaceSelectorController(wss);
    }
    if (type == BreakpointListController.class) {
      return new BreakpointListController(
          wss, breakpointCache, effectManager, settings.search.maxResultsInBreakpointList);
    }
    if (type == ErrorNodeListController.class) {
      return new ErrorNodeListController(
          wss, compileErrorNodeCache, effectManager, settings.search.maxResultsInErrorNodeList);
    }
    if (type == DebugViewController.class) {
      return new DebugViewController(debugger, debugViewFactory);
    }
    if (type == NodeSearchViewController.class) {
      return new NodeSearchViewController(
          wssViewCbRegistry,
          effectManager,
          settings.search.maxItemsInNodeSearchResult,
          settings.search.maxCharsInNodeSearchResultItem);
    }
    if (type == BhNodeCategoryListController.class) {
      return new BhNodeCategoryListController(
          nodeCategoryRoot,
          nodeSelViewManager,
          nodeSelViewFactory,
          nodeFactory,
          settings.ui.currentNodeSelectionViewZoomLevel);
    }
    if (type == SearchBoxController.class) {
      return new SearchBoxController();
    }
    if (type == SharedSearchBoxController.class) {
      return sharedSearchBoxCtrl;
    }
    if (type == TrashCanController.class) {
      return trashCanCtrl;
    }
    if (type == MessageViewController.class) {
      return msgViewCtrl;
    }
    if (type == MenuBarController.class) {
      return menuBarCtrl;
    }
    if (type == MenuViewController.class) {
      return new MenuViewController(
          wssCtrl,
          txnManager,
          wsFactory,
          undoRedoAgent,
          nodeSelViewManager,
          localCtrl,
          remoteCtrl,
          copyAndPaste,
          cutAndPaste,
          msgService,
          debugWindowCtrl,
          simulator.getWindow(),
          simulator.getConfiguration(),
          executableNodeCollector,
          settings);
    }
    if (type == WorkspaceSetController.class) {
      return wssCtrl;
    }
    if (type == FoundationController.class) {
      return new FoundationController(stage, localCtrl, remoteCtrl, settings);
    }
    return null;
  }

  /** ウィンドウを作成する. */
  void createWindows(Stage stage, Stage debugStage, WorkspaceFactory wsFactory)
      throws ViewConstructionException {
    stage.getIcons().add(new Image(manifest.view.appIcon.toUri().toString()));
    stage.setScene(scene);
    stage.setTitle(BhConstants.APP_NAME);
    debugStage.setScene(debugScene);
    debugStage.initStyle(StageStyle.UTILITY);
    debugStage.setOnCloseRequest(WindowEvent::consume);
    msgService.setAppStages(stage, debugStage);
    createInitialWorkspace(wsFactory);
    windowStateManager.restoreWindowStates();
    stage.show();
    debugStage.show();
    debugWindowCtrl.setVisibility(settings.debug.debugWindowVisible.get());
  }

  /** 初期ワークスペースを作成する. */
  private void createInitialWorkspace(WorkspaceFactory wsFactory) throws ViewConstructionException {
    var wsName = TextDefs.Workspace.initialWsName.get();
    Workspace ws = wsFactory.create(wsName);
    Vec2D wsSize =
        new Vec2D(BhConstants.Ui.DEFAULT_WORKSPACE_WIDTH, BhConstants.Ui.DEFAULT_WORKSPACE_HEIGHT);
    wsFactory.constructMvc(ws, wsSize);
    wssCtrl.getWorkspaceSet().addWorkspace(ws, new UserOperation());
  }

  private Scene createMainScene(VBox root) {
    Rectangle2D primaryScreenBounds = Screen.getPrimary().getVisualBounds();
    double width = primaryScreenBounds.getWidth() * BhConstants.Ui.DEFAULT_APP_WIDTH_RATE;
    double height = primaryScreenBounds.getHeight() * BhConstants.Ui.DEFAULT_APP_HEIGHT_RATE;
    var scene =  new Scene(root, width, height);
    scene.getStylesheets().addAll(collectCssPaths());
    return scene;
  }

  /** css ファイルのパスをリストにして返す. */
  private Collection<String> collectCssPaths() {
    return Stream.of(manifest.view.cssDir, nodeManifest.view.cssDir)
        .flatMap(dir -> collectCssPaths(dir).stream())
        .toList();
  }

  /** {@code dir} 以下の全ての css ファイルのパスをリストとして返す. */
  private static List<String> collectCssPaths(Path dir) {
    try (Stream<Path> paths = Files.walk(dir, FOLLOW_LINKS)) {
      return paths.filter(
          filePath -> filePath.toString()
            .toLowerCase()
            .endsWith(".css"))
          .map(file -> file.toUri().toString())
          .toList();
    } catch (IOException e) {
      LogManager.logger().error("Directory not found.  (%s)", dir);
    }
    return List.of();
  }
}

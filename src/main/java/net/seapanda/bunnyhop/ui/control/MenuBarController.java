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

package net.seapanda.bunnyhop.ui.control;

import static net.seapanda.bunnyhop.common.configuration.BhConstants.APP_NAME;

import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Optional;
import javafx.beans.property.StringProperty;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CustomMenuItem;
import javafx.scene.control.Labeled;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuItem;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import net.seapanda.bunnyhop.common.configuration.BhConstants;
import net.seapanda.bunnyhop.common.configuration.BhSettings;
import net.seapanda.bunnyhop.common.text.TextDefs;
import net.seapanda.bunnyhop.compiler.api.BhCompilerInfo;
import net.seapanda.bunnyhop.export.ProjectExporter;
import net.seapanda.bunnyhop.export.ProjectImporter;
import net.seapanda.bunnyhop.runtime.api.BhRuntimeInfo;
import net.seapanda.bunnyhop.service.accesscontrol.ExclusiveTask;
import net.seapanda.bunnyhop.service.accesscontrol.TransactionContext;
import net.seapanda.bunnyhop.service.accesscontrol.TransactionManager;
import net.seapanda.bunnyhop.service.message.MessageService;
import net.seapanda.bunnyhop.service.undo.UndoRedoAgent;
import net.seapanda.bunnyhop.simulator.api.BhSimulatorInfo;
import net.seapanda.bunnyhop.utility.Utility;
import net.seapanda.bunnyhop.workspace.model.WorkspaceSet;

/**
 * メニューバーのコントローラクラス.
 *
 * @author K.Koike
 */
public class MenuBarController {

  @FXML private MenuBar menuBar;
  @FXML private MenuItem load;
  @FXML private MenuItem save;
  @FXML private MenuItem saveAs;
  @FXML private MenuItem versionInfo;
  @FXML private MenuItem license;
  @FXML private MenuItem freeMemory;
  @FXML private MenuItem showNotifView;
  @FXML private MenuItem focusSimulator;
  @FXML private MenuItem trackNodeInCurrentWs;
  @FXML private MenuItem trackNodeInInactiveWs;
  @FXML private MenuItem textChangeUndoEnabled;

  private final WorkspaceSet wss;
  private final TransactionManager txnManager;
  private final UndoRedoAgent undoRedoAgent;
  private final ProjectImporter importer;
  private final ProjectExporter exporter;
  private final MessageService msgService;
  private final Path licenseDir;
  private final BhSettings settings;
  /** 現在保存対象になっているファイル. */
  private File currentSaveFile;

  /** 初期化する. */
  public MenuBarController(
      WorkspaceSet wss,
      TransactionManager txnManager,
      UndoRedoAgent undoRedoAgent,
      ProjectImporter importer,
      ProjectExporter exporter,
      MessageService msgService,
      Path licenseDir,
      BhSettings settings) {
    this.wss = wss;
    this.txnManager = txnManager;
    this.undoRedoAgent = undoRedoAgent;
    this.importer = importer;
    this.exporter = exporter;
    this.msgService = msgService;
    this.licenseDir = licenseDir;
    this.settings = settings;
  }

  /** このコントローラを初期化する. */
  @FXML
  public void initialize() {
    setEventHandlers();
    menuBar.setMaxWidth(100000);
  }

  /** イベントハンドラを設定する. */
  private void setEventHandlers() {
    saveAs.setOnAction(action -> saveAs(wss)); // セーブ(新規保存)
    save.setOnAction(action -> save(wss)); // 上書きセーブ
    load.setOnAction(action -> load(wss));
    freeMemory.setOnAction(action -> freeMemory());
    versionInfo.setOnAction(action -> showBunnyVersion());
    license.setOnAction(action -> openLicenseFolder());

    BhSettings.Ui ui = settings.ui;
    showNotifView.setOnAction(action -> ui.notificationViewShowed.negate());
    ui.notificationViewShowed
        .addOnValueChanged(event -> setMenuChecked(showNotifView, event.newVal()));
    setMenuChecked(showNotifView, ui.notificationViewShowed.get());

    focusSimulator.setOnAction(action ->
        setMenuChecked(focusSimulator, settings.simulator.focusOnStartBhProgram.negate()));
    setMenuChecked(focusSimulator, settings.simulator.focusOnStartBhProgram.get());

    trackNodeInCurrentWs.setOnAction(action ->
        setMenuChecked(trackNodeInCurrentWs, ui.trackNodeInCurrentWorkspace.negate()));
    setMenuChecked(trackNodeInCurrentWs, ui.trackNodeInCurrentWorkspace.get());

    trackNodeInInactiveWs.setOnAction(action ->
        setMenuChecked(trackNodeInInactiveWs, ui.trackNodeInInactiveWorkspace.negate()));
    setMenuChecked(trackNodeInInactiveWs, ui.trackNodeInInactiveWorkspace.get());

    textChangeUndoEnabled.setOnAction(action ->
        setMenuChecked(textChangeUndoEnabled, settings.undo.textChangeUndoEnabled.negate()));
    setMenuChecked(textChangeUndoEnabled, settings.undo.textChangeUndoEnabled.get());
  }

  /**
   * 新規保存セーブを行う.
   *
   * @param wss 保存時に操作するワークスペースセット
   * @return 保存した場合true
   */
  private boolean saveAs(WorkspaceSet wss) {
    txnManager.begin();
    try {
      if (wss.getWorkspaces().isEmpty()) {
        msgService.alert(
            Alert.AlertType.INFORMATION,
            TextDefs.Export.InformNoWsToSave.title.get(),
            null,
            TextDefs.Export.InformNoWsToSave.body.get());
        return false;
      }
      Optional<File> fileToSave = getFileToSave();
      boolean success = fileToSave.map(file -> exporter.export(file, wss)).orElse(false);
      if (success) {
        currentSaveFile = fileToSave.get();
        setWindowTitle("%s  (%s)".formatted(APP_NAME, currentSaveFile.toPath()));
      }
      return success;
    } finally {
      txnManager.end();
    }
  }

  /**
   * 保存先のファイルを取得する.
   *
   * @return 保存先のファイル
   */
  private Optional<File> getFileToSave() {
    FileChooser fileChooser = new FileChooser();
    fileChooser.setTitle(TextDefs.Export.FileChooser.title.get());
    fileChooser.setInitialDirectory(getInitDir());
    fileChooser.getExtensionFilters().addAll(
      new FileChooser.ExtensionFilter("BunnyHop Files", "*.bnh"),
      new FileChooser.ExtensionFilter("All Files", "*.*"));
    File selectedFile = fileChooser.showSaveDialog(menuBar.getScene().getWindow());
    return Optional.ofNullable(selectedFile);
  }

  /** 引数の値をウィンドウのタイトルにする. */
  private void setWindowTitle(String title) {
    ((Stage) menuBar.getScene().getWindow()).setTitle(title);
  }

  /**
   * 上書きセーブを行う.
   *
   * @param wss 保存時に操作するワークスペースセット
   * @return 保存した場合true
   */
  public boolean save(WorkspaceSet wss) {
    txnManager.begin();
    try {
      if (wss.getWorkspaces().isEmpty()) {
        msgService.alert(
            Alert.AlertType.INFORMATION,
            TextDefs.Export.InformNoWsToSave.title.get(),
            null,
            TextDefs.Export.InformNoWsToSave.body.get());
        return false;
      }

      boolean fileExists = false;
      if (currentSaveFile != null) {
        fileExists = currentSaveFile.exists();
      }
      if (fileExists) {
        return exporter.export(currentSaveFile, wss);
      } else {
        return saveAs(wss);  //保存対象のファイルが無い場合, 名前をつけて保存
      }
    } finally {
      txnManager.end();
    }
  }

  /** ロードボタン押下時の処理. */
  private void load(WorkspaceSet wss) {
    TransactionContext context = txnManager.begin();
    if (context.isAnyTaskLocked(ExclusiveTask.NODE_TREE_MODIFICATION)) {
      return;
    }
    try {
      File selectedFile = selectSaveFile();
      if (selectedFile == null) {
        return;
      }
      Optional<Boolean> clearWs = askIfClearOldWs();
      if (clearWs.isEmpty()) {
        return;
      }
      boolean success = importer.imports(selectedFile, wss, clearWs.get(), context.userOpe());
      if (success) {
        currentSaveFile = selectedFile;
        setWindowTitle("%s  (%s)".formatted(APP_NAME, currentSaveFile.toPath()));
      }
    } finally {
      txnManager.end();
    }
  }

  /**
   * ファイル選択ダイアログを開いて, セーブファイルを選択させる.
   *
   * @return 選択されたセーブファイル.  選択がキャンセルされた場合 null.
   */
  private File selectSaveFile() {
    FileChooser fileChooser = new FileChooser();
    fileChooser.setTitle(TextDefs.Import.FileChooser.title.get());
    fileChooser.setInitialDirectory(getInitDir());
    fileChooser.getExtensionFilters().addAll(
      new FileChooser.ExtensionFilter("BunnyHop Files", "*.bnh"),
      new FileChooser.ExtensionFilter("All Files", "*.*"));
    return fileChooser.showOpenDialog(menuBar.getScene().getWindow());
  }

  /**
   * ファイル保存時の初期ディレクトリを返す.
   *
   * @return ファイル保存時の初期ディレクトリ
   */
  private File getInitDir() {
    if (currentSaveFile != null) {
      File parent = currentSaveFile.getParentFile();
      if (parent != null) {
        if (parent.exists()) {
          return parent;
        }
      }
    }
    return new File(Utility.execPath);
  }

  /**
   * ロード方法を確認する.
   *
   * @return true 既存のワークスペースをすべて削除 <br>
   *         false 既存のワークスペースにロードしたワークスペースを追加 <br>
   *         empty どちらも選択されなかった場合
   */
  private Optional<Boolean> askIfClearOldWs() {
    String title = TextDefs.Import.AskIfClearOldWs.title.get();
    String body = TextDefs.Import.AskIfClearOldWs.body.get(
        ButtonType.YES.getText(), ButtonType.NO.getText());
    Optional<ButtonType> buttonType = msgService.alert(
        AlertType.CONFIRMATION,
        title,
        null,
        body,
        ButtonType.YES, ButtonType.NO, ButtonType.CANCEL);

    return buttonType.flatMap(type -> {
      if (type.equals(ButtonType.NO)) {
        return Optional.of(true);
      } else if (type.equals(ButtonType.YES)) {
        return Optional.of(false);
      }
      return Optional.empty();
    });
  }

  /** アプリケーションが使用しているメモリを開放する. */
  private void freeMemory() {
    txnManager.begin();
    try {
      undoRedoAgent.deleteCommands();
      msgService.info(TextDefs.MenubarOps.freeMemory.get());
      System.gc();
    } finally {
      txnManager.end();
    }
  }

  /** BunnyHop のバージョン情報を表示する. */
  private void showBunnyVersion() {
    msgService.alert(
        Alert.AlertType.INFORMATION,
        TextDefs.MenubarOps.Version.title.get(),
        null, String.format(
        """
        %s: %s
        %s: %s
        %s: %s
        %s: %s
        %s: %s
        """,
        TextDefs.MenubarOps.Version.system.get(),
        BhConstants.SYS_VERSION,
        APP_NAME,
        BhConstants.APP_VERSION,
        TextDefs.MenubarOps.Version.compiler.get(),
        BhCompilerInfo.getVersion(),
        TextDefs.MenubarOps.Version.runtime.get(),
        BhRuntimeInfo.getVersion(),
        TextDefs.MenubarOps.Version.simulator.get(),
        BhSimulatorInfo.getVersion()));
  }

  private void openLicenseFolder() {
    try {
      Desktop.getDesktop().open(licenseDir.toFile());
    } catch (IOException e) {
      /* Do nothing. */
    }
  }

  /**
   * メニュー項目にチェックマークを追加または削除する.
   *
   * @param menu 対象のメニュー項目
   * @param checked true の場合チェックマークを表示する.
   */
  private static void setMenuChecked(MenuItem menu, boolean checked) {
    StringProperty textProperty = menu.textProperty();
    if (menu instanceof CustomMenuItem customMenu) {
      if (customMenu.getContent() instanceof Labeled textInputCtrl) {
        textProperty = textInputCtrl.textProperty();
      }
    }
    String text = textProperty.get();
    if (checked) {
      textProperty.set(text + " ✓");
    } else if (text.endsWith(" ✓")) {
      textProperty.set(text.substring(0, text.length() - 2));
    }
  }

  /**
   * ユーザメニュー操作のイベントを起こす.
   *
   * @param op 基本操作を表す列挙子
   */
  public void fireEvent(MenuBarItem op) {
    switch (op) {
      case SAVE -> save(wss);
      case SAVE_AS -> saveAs(wss);
      case FREE_MEMORY -> freeMemory();
      default -> throw new AssertionError("Invalid menu bar operation " + op);
    }
  }

  /** メニューバーの操作. */
  public enum MenuBarItem {
    SAVE,
    SAVE_AS,
    FREE_MEMORY
  }
}

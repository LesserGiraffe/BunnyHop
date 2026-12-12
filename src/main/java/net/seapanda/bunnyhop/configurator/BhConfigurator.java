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

package net.seapanda.bunnyhop.configurator;

import static net.seapanda.bunnyhop.utility.Utility.execPath;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javafx.application.Application;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import net.seapanda.bunnyhop.common.configuration.BhSettings;
import net.seapanda.bunnyhop.launch.AppManifest;
import net.seapanda.bunnyhop.service.message.BhMessageService;
import net.seapanda.bunnyhop.simulator.api.BhSimulatorSettings;
import net.seapanda.bunnyhop.utility.serialization.ReferenceTypeAdapterFactory;

/**
 * BunnyHop の設定を行うための GUI アプリケーションのエントリポイントとなるクラス.
 *
 * @author K.Koike
 */
public class BhConfigurator extends Application {

  @FXML
  private ComboBox<Language> languageComboBox;
  @FXML
  private Button resetWindowStatesButton;

  private BhSettings bhSettings;
  private BhSimulatorSettings bhSimSettings;

  public static void main(String[] args) {
    launch(args);
  }

  @Override
  public void start(Stage stage) {
    var messageService = new BhMessageService();
    try {
      AppManifest manifest = AppManifest.create(Path.of(execPath, "Manifest.json"));
      bhSettings = importSettings(new BhSettings(), manifest.settings.app);
      bhSimSettings = importSettings(new BhSimulatorSettings(), manifest.settings.simulator);
      loadView(stage, manifest.view.configurator, manifest.view.configuratorCss);
      stage.setOnCloseRequest(event -> {
        exportSettings(bhSettings, manifest.settings.app);
        exportSettings(bhSimSettings, manifest.settings.simulator);
      });
      stage.show();
    } catch (Exception e) {
      messageService.alert(
          Alert.AlertType.ERROR,
          "Failed to start BhConfigurator",
          null,
          e.toString(),
          ButtonType.OK);
      System.exit(-1);
    } finally {
      messageService.close();
    }
  }

  private void loadView(Stage stage, Path viewFile, Path cssFile) throws IOException {
    FXMLLoader loader = new FXMLLoader(viewFile.toUri().toURL());
    loader.setController(this);
    VBox root = loader.load();
    var scene = new Scene(root);
    stage.setScene(scene);
    stage.setTitle("BhConfigurator");
    applyStyle(scene, cssFile);
  }

  /** アプリケーションの設定をファイルに保存する. */
  private static void exportSettings(Object src, Path path) {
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

  /** アプリケーションの設定をファイルから読み込む. */
  private static <T> T importSettings(T defaultVal, Path path) {
    Gson gson = new GsonBuilder()
        .registerTypeAdapterFactory(new ReferenceTypeAdapterFactory())
        .create();
    try (var jr = gson.newJsonReader(new FileReader(path.toAbsolutePath().toString()))) {
      return gson.fromJson(jr, defaultVal.getClass());
    } catch (IOException e) { /* Do nothing.*/ }
    return defaultVal;
  }

  /** {@code scene} に css を適用する. */
  private void applyStyle(Scene scene, Path cssFile) {
    scene.getStylesheets().addAll(cssFile.toUri().toString());
  }

  @FXML
  private void initialize() {
    Language language = Language.fromValue(bhSettings.locale.get());
    if (language != null) {
      languageComboBox.setValue(language);
    }
    languageComboBox.valueProperty().addListener((obs, oldVal, newVal) -> {
      bhSettings.locale.set(newVal.getValue());
      bhSimSettings.locale.set(newVal.getValue());
    });
    resetWindowStatesButton.setOnAction(action -> {
      var settings = new BhSettings();
      bhSettings.mainWindow.width.set(settings.mainWindow.width.get());
      bhSettings.mainWindow.height.set(settings.mainWindow.height.get());
      bhSettings.mainWindow.posX.set(settings.mainWindow.posX.get());
      bhSettings.mainWindow.posY.set(settings.mainWindow.posY.get());
      bhSettings.mainWindow.maximized.set(settings.mainWindow.maximized.get());
      bhSettings.debugWindow.width.set(settings.debugWindow.width.get());
      bhSettings.debugWindow.height.set(settings.debugWindow.height.get());
      bhSettings.debugWindow.posX.set(settings.debugWindow.posX.get());
      bhSettings.debugWindow.posY.set(settings.debugWindow.posY.get());
      bhSettings.debugWindow.maximized.set(settings.debugWindow.maximized.get());
      bhSettings.ui.nodeSelectionSplitPos.set(settings.ui.nodeSelectionSplitPos.get());
      bhSettings.ui.notificationSplitPos.set(settings.ui.notificationSplitPos.get());

      var simWindow = new BhSimulatorSettings.Window();
      bhSimSettings.window.width.set(simWindow.width.get());
      bhSimSettings.window.height.set(simWindow.height.get());
      bhSimSettings.window.posX.set(simWindow.posX.get());
      bhSimSettings.window.posY.set(simWindow.posY.get());
      bhSimSettings.window.maximized.set(simWindow.maximized.get());
    });
  }
}
